import hashlib
import json
import os
import re
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET
from datetime import datetime, timedelta, timezone
from email.utils import parsedate_to_datetime

OUTPUT_PATH = "data/jobs.json"
MIN_MATCH_SCORE = 95
MAX_JOBS = 60
MAX_RSS_AGE_DAYS = 14
JOOBLE_API_KEY = os.environ.get("JOOBLE_API_KEY", "").strip()

BLACKLIST_KEYWORDS = [
    "sales",
    "account manager",
    "marketing",
    "intern",
    "trainee",
    "marketwatch",
    "yahoo finance",
    "seekingalpha",
    "seeking alpha",
    "press release",
    "market size",
    "stock price",
    "forecast",
    "reportlinker",
    "cision",
    "globenewswire",
    "prnewswire",
    "bloomberg",
    "reuters",
]

EMAIL_REGEX = re.compile(r"[a-zA-Z0-9._%+\-]+@[a-zA-Z0-9.\-]+\.[a-zA-Z]{2,}")
IGNORED_EMAIL_DOMAINS = (
    "example.com",
    "sentry.io",
    "wixpress.com",
    "google.com",
    "gstatic.com",
)

RSS_QUERIES = [
    'site:linkedin.com/jobs ("Electrical Supervisor" OR "Chief Electrician" OR "Rig Electrician") ("Saudi Arabia" OR "UAE" OR "Kuwait" OR "Qatar" OR "Oman" OR "Bahrain")',
    'site:linkedin.com/jobs ("E&I Supervisor" OR "Electrical Engineer" OR "PLC" OR "ATEX" OR "SCR" OR "VFD") ("Oil" OR "Gas" OR "Drilling" OR "Rig") ("Saudi" OR "UAE" OR "Kuwait" OR "Qatar" OR "Oman" OR "Bahrain")',
    'site:linkedin.com/posts ("Electrical Supervisor" OR "Chief Electrician" OR "Rig Electrician") ("Kuwait" OR "UAE" OR "Abu Dhabi" OR "Dubai" OR "Saudi" OR "Qatar" OR "Oman" OR "Bahrain" OR "GCC") ("hiring" OR "vacancy" OR "urgent" OR "cv" OR "apply")',
    'site:linkedin.com/posts ("Electrical" OR "Electrician" OR "E&I") ("Worley" OR "Wood" OR "McDermott" OR "Halian" OR "Petrofac" OR "NPCC") ("hiring" OR "vacancy" OR "job" OR "cv")',
    'site:linkedin.com/posts ("Electrical" OR "Electrician" OR "E&I") ("Aramco" OR "ADNOC" OR "KOC" OR "KNPC" OR "KGOC" OR "QatarEnergy" OR "PDO" OR "OQ" OR "Bapco" OR "Tatweer") ("hiring" OR "vacancy" OR "job" OR "cv")',
    'site:linkedin.com/posts ("Electrical" OR "Electrician" OR "E&I") ("ADES" OR "Nabors" OR "Arabian Drilling" OR "ADNOC Drilling" OR "Kuwait Drilling" OR "SLB" OR "Schlumberger" OR "Halliburton" OR "Baker Hughes" OR "Weatherford" OR "KCA Deutag" OR "MB Petroleum") ("hiring" OR "vacancy" OR "job" OR "cv")',
    'site:linkedin.com/posts ("مشرف كهرباء" OR "مشرف صيانة كهربائي" OR "كهربائي منصات" OR "الحفر الأرضي" OR "الحفر البري") ("الكويت" OR "السعودية" OR "الإمارات" OR "قطر" OR "عمان" OR "البحرين")',
    'site:linkedin.com/posts ("توظيف" OR "مطلوب") ("كهربائي" OR "صيانة كهربائية" OR "E&I") ("حفر" OR "بترول" OR "نفط" OR "أرامكو" OR "أدنوك") ("الخليج" OR "الكويت" OR "السعودية" OR "الإمارات" OR "قطر" OR "عمان" OR "البحرين")',
    'site:rigzone.com ("Electrical Supervisor" OR "Chief Electrician" OR "Rig Electrician") ("Middle East" OR "UAE" OR "Saudi" OR "Qatar" OR "Kuwait" OR "Oman" OR "Bahrain")',
    'site:rigzone.com ("Electrical" OR "E&I" OR "Instrumentation" OR "PLC" OR "ATEX") ("Middle East" OR "UAE" OR "Abu Dhabi" OR "Saudi" OR "Qatar" OR "Kuwait" OR "Oman" OR "Bahrain")',
    'site:rigzone.com/jobs ("Electrical" OR "Electrician") ("Onshore" OR "Offshore" OR "Drilling" OR "Rig")',
    'site:bayt.com ("Electrical Supervisor" OR "Chief Electrician" OR "Rig Electrician" OR "E&I" OR "مشرف كهرباء") ("UAE" OR "Saudi" OR "Kuwait" OR "Qatar" OR "Oman" OR "Bahrain")',
    'site:tanqeeb.com ("Electrical" OR "Electrician" OR "E&I" OR "كهربائي" OR "كهرباء") ("Oil" OR "Gas" OR "Drilling" OR "بترول" OR "نفط" OR "حفر")',
    'site:gulftalent.com ("Electrical Supervisor" OR "Chief Electrician" OR "Rig Electrician" OR "E&I") ("Saudi" OR "UAE" OR "Kuwait" OR "Qatar" OR "Oman" OR "Bahrain")',
    'site:naukrigulf.com ("Electrical" OR "E&I" OR "Drilling" OR "Rig") ("Oil" OR "Gas")',
    'site:energyjobline.com ("Electrical" OR "E&I") ("Middle East" OR "UAE" OR "Saudi" OR "Kuwait" OR "Qatar" OR "Oman" OR "Bahrain")',
    '(site:careers.aramco.com OR site:careers.adnoc.ae OR site:careers.pdo.co.om OR site:careers.kockw.com OR site:jobs.slb.com OR site:jobs.halliburton.com OR site:careers.bakerhughes.com OR site:careers.qatarenergy.qa OR site:careers.oq.com) ("Electrical" OR "Electrician" OR "E&I")',
]

JOOBLE_LOCATIONS = ["UAE", "Saudi Arabia", "Qatar", "Kuwait", "Oman", "Bahrain"]
JOOBLE_KEYWORDS = [
    "Electrical Supervisor",
    "Chief Electrician",
    "Rig Electrician",
    "E&I Supervisor",
]


def is_blacklisted(text: str, url: str = "") -> bool:
    combined = f"{text} {url}".lower()
    return any(b in combined for b in BLACKLIST_KEYWORDS)


def extract_apply_email(text: str) -> str:
    if not text:
        return ""
    for match in EMAIL_REGEX.findall(text):
        email = match.strip().strip(".,;:()[]{}").lower()
        domain = email.split("@")[-1]
        if any(domain.endswith(ignored) for ignored in IGNORED_EMAIL_DOMAINS):
            continue
        return email
    return ""


def detect_apply_channel(url: str, apply_email: str) -> str:
    if apply_email:
        return "email"
    if "linkedin.com" in (url or "").lower():
        return "linkedin"
    return "web"


def detect_gulf_location(text: str) -> str:
    low = text.lower()
    mapping = [
        (["kuwait", "الكويت"], "Kuwait"),
        (
            [
                "uae",
                "dubai",
                "abu dhabi",
                "sharjah",
                "الإمارات",
                "أبوظبي",
                "دبي",
            ],
            "UAE",
        ),
        (
            [
                "saudi",
                "ksa",
                "riyadh",
                "jeddah",
                "dammam",
                "khobar",
                "السعودية",
                "الرياض",
                "الدمام",
            ],
            "Saudi Arabia",
        ),
        (["qatar", "doha", "قطر", "الدوحة"], "Qatar"),
        (["oman", "muscat", "عمان", "مسقط"], "Oman"),
        (["bahrain", "manama", "البحرين", "المنامة"], "Bahrain"),
    ]
    for keys, label in mapping:
        if any(k in low for k in keys):
            return label
    if any(k in low for k in ["gcc", "middle east", "gulf", "الخليج"]):
        return "Middle East / GCC"
    return ""


def compute_match_score(title: str, description: str) -> int:
    text = f"{title} {description}".lower()
    exact_roles = [
        "electrical supervisor",
        "chief electrician",
        "rig electrician",
        "e&i supervisor",
        "electrical maintenance supervisor",
        "مشرف صيانة كهربائي",
        "مشرف كهرباء",
        "كهربائي منصات",
        "رئيس كهربائي",
    ]
    rig_oil_keywords = [
        "drilling",
        "rig",
        "onshore",
        "offshore",
        "oil",
        "gas",
        "scr",
        "vfd",
        "plc",
        "scada",
        "atex",
        "e&i",
        "adnoc",
        "aramco",
        "koc",
        "knpc",
        "kgoc",
        "qatarenergy",
        "pdo",
        "oq",
        "ades",
        "nabors",
        "kuwait drilling",
        "arabian drilling",
        "slb",
        "schlumberger",
        "halliburton",
        "baker hughes",
        "weatherford",
        "worley",
        "wood",
        "mcdermott",
        "halian",
        "حفر",
        "منصات",
        "الحفر البري",
        "الحفر الأرضي",
        "نفط",
        "بترول",
        "أرامكو",
        "أدنوك",
    ]
    if not any(r in text for r in exact_roles):
        return 60
    hits = sum(1 for k in rig_oil_keywords if k in text)
    if hits >= 2:
        score = 96
    elif hits == 1:
        score = 95
    else:
        score = 90
    return min(score + min(hits, 2), 98)


def strip_html(raw: str) -> str:
    return re.sub(r"<[^>]+>", " ", raw or "").replace("&nbsp;", " ").strip()


def extract_tags(text: str) -> list:
    low = text.lower()
    tags = []
    for label, kw in [
        ("Electrical", ["electrical", "electrician", "كهرباء", "كهربائي"]),
        ("Drilling", ["drilling", "rig", "حفر", "منصات"]),
        ("Oil & Gas", ["oil", "gas", "نفط", "بترول"]),
        ("E&I", ["e&i", "instrumentation"]),
        ("SCR/VFD", ["scr", "vfd"]),
        ("ATEX", ["atex"]),
        ("PLC", ["plc", "scada"]),
    ]:
        if any(k in low for k in kw):
            tags.append(label)
    return tags or ["Electrical"]


def detect_source(url: str, fallback: str = "Web") -> str:
    low = url.lower()
    if "linkedin.com" in low:
        return "LinkedIn"
    if "rigzone.com" in low:
        return "Rigzone"
    if "bayt.com" in low:
        return "Bayt"
    if "tanqeeb.com" in low:
        return "Tanqeeb"
    if "gulftalent.com" in low:
        return "GulfTalent"
    if "naukrigulf.com" in low:
        return "NaukriGulf"
    if "energyjobline.com" in low:
        return "EnergyJobline"
    if "aramco.com" in low:
        return "Saudi Aramco"
    if "adnoc.ae" in low:
        return "ADNOC"
    if "qatarenergy.qa" in low:
        return "QatarEnergy"
    if "pdo.co.om" in low:
        return "PDO"
    if "kockw.com" in low:
        return "KOC"
    return fallback


def parse_pub_date(raw: str) -> datetime | None:
    text = (raw or "").strip()
    if not text:
        return None
    try:
        dt = parsedate_to_datetime(text)
        return (dt.replace(tzinfo=timezone.utc) if dt.tzinfo is None else dt).astimezone(timezone.utc)
    except Exception:
        pass
    try:
        dt = datetime.fromisoformat(text.replace("Z", "+00:00"))
        return (dt.replace(tzinfo=timezone.utc) if dt.tzinfo is None else dt).astimezone(timezone.utc)
    except Exception:
        return None


def make_job_record(
    title: str,
    company: str,
    location: str,
    url: str,
    description: str,
    source: str,
    score: int,
    published_at: str = "",
) -> dict:
    clean_title = strip_html(title)[:180]
    clean_desc = strip_html(description)[:600]
    apply_email = extract_apply_email(f"{title} {clean_desc}")
    apply_channel = detect_apply_channel(url, apply_email)
    job_id = "live_" + hashlib.md5(f"{clean_title}|{url}".encode("utf-8")).hexdigest()[:10]
    record = {
        "id": job_id,
        "title": clean_title,
        "company": company or source,
        "location": location or "Middle East / GCC",
        "region": "Gulf",
        "rotation": "Full-Time",
        "source": source,
        "match_score": score,
        "salary_range": "Competitive",
        "tags": extract_tags(f"{clean_title} {clean_desc}"),
        "summary": clean_desc[:240],
        "description": clean_desc,
        "url": url,
        "apply_email": apply_email,
        "apply_channel": apply_channel,
        "tailored_bullets": [
            f"Direct experience aligned with {clean_title}",
            "19+ years of onshore drilling rig electrical maintenance & supervision",
            "Certified Ism-ATEX Level 2 (INERIS), SCR/VFD & High/Low Voltage Habilitation",
        ],
    }
    if published_at:
        record["published_at"] = published_at
    return record


def fetch_rss_jobs() -> list:
    results = []
    headers = {"User-Agent": "Mozilla/5.0"}
    cutoff = datetime.now(timezone.utc) - timedelta(days=MAX_RSS_AGE_DAYS)
    skipped_old = 0
    for query in RSS_QUERIES:
        fresh_query = f"{query} when:7d"
        encoded = urllib.parse.quote(fresh_query)
        rss_url = f"https://news.google.com/rss/search?q={encoded}&hl=en-US&gl=US&ceid=US:en&tbs=qdr:w"
        try:
            req = urllib.request.Request(rss_url, headers=headers)
            with urllib.request.urlopen(req, timeout=20) as resp:
                xml_data = resp.read()
            root = ET.fromstring(xml_data)
            for item in root.findall(".//item"):
                title = (item.findtext("title") or "").strip()
                link = (item.findtext("link") or "").strip()
                desc = (item.findtext("description") or "").strip()
                pub_date_raw = (item.findtext("pubDate") or "").strip()
                pub_dt = parse_pub_date(pub_date_raw)
                if pub_dt is None or pub_dt < cutoff:
                    skipped_old += 1
                    continue
                if not title or is_blacklisted(f"{title} {desc}", link):
                    continue
                score = compute_match_score(title, desc)
                if score < MIN_MATCH_SCORE:
                    continue
                loc = detect_gulf_location(f"{title} {desc}")
                if not loc:
                    loc = "Middle East / GCC"
                src = detect_source(link, "Google News RSS")
                published_iso = pub_dt.strftime("%Y-%m-%dT%H:%M:%SZ")
                results.append(
                    make_job_record(title, src, loc, link, desc, src, score, published_at=published_iso)
                )
        except Exception as e:
            print(f"[RSS WARN] {query[:50]}... -> {e}")
    print(f"[RSS] Kept {len(results)} fresh items (skipped {skipped_old} missing/older than {MAX_RSS_AGE_DAYS}d)")
    return results


def fetch_jooble_jobs() -> list:
    if not JOOBLE_API_KEY:
        return []
    results = []
    api_url = f"https://jooble.org/api/{JOOBLE_API_KEY}"
    for loc in JOOBLE_LOCATIONS:
        for kw in JOOBLE_KEYWORDS:
            payload = json.dumps({"keywords": kw, "location": loc}).encode("utf-8")
            try:
                req = urllib.request.Request(
                    api_url,
                    data=payload,
                    headers={"Content-Type": "application/json"},
                    method="POST",
                )
                with urllib.request.urlopen(req, timeout=20) as resp:
                    data = json.loads(resp.read().decode("utf-8"))
                for j in data.get("jobs", []):
                    title = j.get("title", "")
                    snippet = j.get("snippet", "")
                    link = j.get("link", "")
                    company = j.get("company", "Jooble")
                    location = j.get("location", loc)
                    if is_blacklisted(f"{title} {snippet}", link):
                        continue
                    score = compute_match_score(title, snippet)
                    if score < MIN_MATCH_SCORE:
                        continue
                    results.append(
                        make_job_record(
                            title, company, location, link, snippet, "Jooble", score
                        )
                    )
            except Exception as e:
                print(f"[JOOBLE WARN] {kw} / {loc} -> {e}")
    return results


def main() -> None:
    os.makedirs(os.path.dirname(OUTPUT_PATH), exist_ok=True)

    old_first_seen = {}
    if os.path.exists(OUTPUT_PATH):
        try:
            with open(OUTPUT_PATH, "r", encoding="utf-8") as f:
                old_data = json.load(f)
                for j in old_data.get("jobs", []):
                    old_first_seen[j.get("id")] = j.get("first_seen")
        except Exception:
            pass

    now_date = datetime.now(timezone.utc).strftime("%Y-%m-%d")
    combined = fetch_rss_jobs() + fetch_jooble_jobs()

    deduped = {}
    for job in combined:
        key = re.sub(r"\W+", "", job["title"].lower())[:60]
        if key not in deduped or job["match_score"] > deduped[key]["match_score"]:
            deduped[key] = job

    final_jobs = list(deduped.values())
    for job in final_jobs:
        job["first_seen"] = old_first_seen.get(job["id"]) or now_date

    final_jobs.sort(
        key=lambda x: (x.get("first_seen", ""), x.get("match_score", 0)),
        reverse=True,
    )
    final_jobs = final_jobs[:MAX_JOBS]

    output = {
        "updated_at": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "source": "github-actions",
        "count": len(final_jobs),
        "jobs": final_jobs,
    }
    with open(OUTPUT_PATH, "w", encoding="utf-8") as f:
        json.dump(output, f, ensure_ascii=False, indent=2)
    print(f"Saved {len(final_jobs)} jobs to {OUTPUT_PATH}")


if __name__ == "__main__":
    main()
