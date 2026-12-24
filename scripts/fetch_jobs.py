import hashlib
import json
import os
import re
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET
from datetime import datetime, timezone
from email.utils import parsedate_to_datetime
from pathlib import Path

# ==========================================================
# 1. الإعدادات والمفاتيح (تُقرأ تلقائياً من GitHub Secrets)
# ==========================================================
JOOBLE_API_KEY = os.getenv("JOOBLE_API_KEY", "").strip()
OUTPUT_PATH = Path("data/jobs.json")
MIN_MATCH_SCORE = 95
MAX_JOBS = 60

# كلمات دول ومدن الخليج (إنجليزي + عربي)
GULF_KEYWORDS = [
    "uae", "united arab emirates", "dubai", "abu dhabi", "sharjah",
    "saudi", "saudi arabia", "ksa", "riyadh", "jeddah", "dammam", "khobar", "dhahran",
    "qatar", "doha", "kuwait", "oman", "muscat", "bahrain", "manama",
    "gcc", "middle east", "arabian gulf", "gulf",
    "الإمارات", "ابوظبي", "أبوظبي", "دبي", "الشارقة",
    "السعودية", "الرياض", "جدة", "الدمام", "الخبر",
    "قطر", "الدوحة", "الكويت", "عمان", "مسقط", "البحرين",
    "الخليج", "مجلس التعاون", "الشرق الأوسط"
]

# كلمات التخصص (كهرباء + حفر + بترول — إنجليزي + عربي)
ROLE_KEYWORDS = [
    "electrical supervisor", "chief electrician", "rig electrician",
    "electrical engineer", "e&i", "instrumentation", "plc", "scada",
    "vfd", "scr", "atex", "maintenance supervisor", "drilling", "oil and gas",
    "oil & gas", "offshore", "onshore", "power generation", "electrical",
    "مشرف كهرباء", "مشرف صيانة كهربائي", "كهربائي منصات", "كهربائي",
    "كهرباء", "مشرف صيانة", "منصات الحفر", "الحفر البري", "الحفر الأرضي", "حفر"
]

# قائمة سوداء لمنع الأخبار المالية ومقالات البورصة
BLACKLIST_KEYWORDS = [
    "stock", "lse:", "nyse:", "nasdaq:", "earnings", "dividend", "forecast",
    "cuts 202", "shares", "kalkine", "reuters", "bloomberg", "cnbc",
    "marketwatch", "yahoo finance", "seekingalpha", "investing.com",
    "press release", "market size", "stock price", "quarterly results"
]

# استعلامات Google News RSS الموجهة لمواقع التوظيف ومنشورات LinkedIn (عربي + إنجليزي)
RSS_QUERIES = [
    # --- 1. LinkedIn Jobs (تغطية كل دول الخليج) ---
    'site:linkedin.com/jobs ("Electrical Supervisor" OR "Chief Electrician" OR "Rig Electrician") ("Saudi Arabia" OR "UAE" OR "Kuwait" OR "Qatar" OR "Oman" OR "Bahrain")',
    'site:linkedin.com/jobs ("E&I Supervisor" OR "Electrical Engineer" OR "PLC" OR "ATEX" OR "SCR" OR "VFD") ("Oil" OR "Gas" OR "Drilling" OR "Rig") ("Saudi" OR "UAE" OR "Kuwait" OR "Qatar" OR "Oman" OR "Bahrain")',

    # --- 2. LinkedIn Posts - English (مسؤولو التوظيف في كل دول الخليج) ---
    'site:linkedin.com/posts ("Electrical Supervisor" OR "Chief Electrician" OR "Rig Electrician") ("Kuwait" OR "UAE" OR "Abu Dhabi" OR "Dubai" OR "Saudi" OR "Qatar" OR "Oman" OR "Bahrain" OR "GCC") ("hiring" OR "vacancy" OR "urgent" OR "cv" OR "apply")',

    # --- 3. LinkedIn Posts - الشركات الوطنية وشركات الحفر الكبرى ---
    'site:linkedin.com/posts ("Electrical" OR "Electrician" OR "E&I") ("Aramco" OR "ADNOC" OR "KOC" OR "KNPC" OR "QatarEnergy" OR "PDO" OR "OQ" OR "Bapco" OR "Tatweer") ("hiring" OR "vacancy" OR "job" OR "cv")',
    'site:linkedin.com/posts ("Electrical" OR "Electrician" OR "E&I") ("ADES" OR "Nabors" OR "Arabian Drilling" OR "ADNOC Drilling" OR "Kuwait Drilling" OR "SLB" OR "Schlumberger" OR "Halliburton" OR "Baker Hughes" OR "Weatherford" OR "KCA Deutag" OR "MB Petroleum") ("hiring" OR "vacancy" OR "job" OR "cv")',

    # --- 4. LinkedIn Posts - Arabic (المنشورات العربية لكل الخليج) ---
    'site:linkedin.com/posts ("مشرف كهرباء" OR "مشرف صيانة كهربائي" OR "كهربائي منصات" OR "الحفر الأرضي" OR "الحفر البري") ("الكويت" OR "السعودية" OR "الإمارات" OR "قطر" OR "عمان" OR "البحرين")',
    'site:linkedin.com/posts ("توظيف" OR "مطلوب") ("كهربائي" OR "صيانة كهربائية" OR "E&I") ("حفر" OR "بترول" OR "نفط" OR "أرامكو" OR "أدنوك") ("الخليج" OR "الكويت" OR "السعودية" OR "الإمارات" OR "قطر" OR "عمان" OR "البحرين")',

    # --- 5. Rigzone (موسّع لكل دول الخليج والحفر) ---
    'site:rigzone.com ("Electrical Supervisor" OR "Chief Electrician" OR "Rig Electrician") ("Middle East" OR "UAE" OR "Saudi" OR "Qatar" OR "Kuwait" OR "Oman" OR "Bahrain")',
    'site:rigzone.com ("Electrical" OR "E&I" OR "Instrumentation" OR "PLC" OR "ATEX") ("Middle East" OR "UAE" OR "Abu Dhabi" OR "Saudi" OR "Qatar" OR "Kuwait" OR "Oman" OR "Bahrain")',
    'site:rigzone.com/jobs ("Electrical" OR "Electrician") ("Onshore" OR "Offshore" OR "Drilling" OR "Rig")',

    # --- 6. مواقع التوظيف الخليجية وصفحات الشركات المباشرة ---
    'site:gulftalent.com ("Electrical Supervisor" OR "Chief Electrician" OR "Rig Electrician" OR "E&I") ("Saudi" OR "UAE" OR "Kuwait" OR "Qatar" OR "Oman" OR "Bahrain")',
    'site:naukrigulf.com ("Electrical" OR "E&I" OR "Drilling" OR "Rig") ("Oil" OR "Gas")',
    'site:energyjobline.com ("Electrical" OR "E&I") ("Middle East" OR "UAE" OR "Saudi" OR "Kuwait" OR "Qatar" OR "Oman" OR "Bahrain")',
    '(site:careers.aramco.com OR site:jobs.slb.com OR site:jobs.halliburton.com OR site:careers.bakerhughes.com) ("Electrical" OR "Electrician" OR "E&I")',
]

    # LinkedIn Jobs
    'site:linkedin.com/jobs ("Electrical" OR "Electrician" OR "E&I" OR "PLC") ("UAE" OR "Saudi Arabia" OR "Qatar" OR "Kuwait" OR "Oman" OR "Bahrain")',
    # LinkedIn Posts (English)
    'site:linkedin.com/posts ("Electrical Supervisor" OR "Chief Electrician" OR "Rig Electrician") ("Kuwait" OR "UAE" OR "Saudi" OR "Qatar" OR "Oman" OR "GCC") ("hiring" OR "vacancy" OR "job")',
    # LinkedIn Posts (Arabic)
    'site:linkedin.com/posts ("مشرف كهرباء" OR "مشرف صيانة كهربائي" OR "كهربائي منصات" OR "الحفر الأرضي" OR "الحفر البري") ("الكويت" OR "السعودية" OR "الإمارات" OR "قطر" OR "عمان")',
    # Specialized Oil & Gas + Gulf Job Boards
    'site:rigzone.com ("Electrical" OR "Electrician" OR "E&I") ("Middle East" OR "UAE" OR "Saudi" OR "Qatar" OR "Kuwait" OR "Oman")',
    'site:gulftalent.com ("Electrical Supervisor" OR "Chief Electrician" OR "Rig Electrician" OR "E&I")',
    'site:naukrigulf.com ("Electrical" OR "E&I" OR "Drilling") ("Oil" OR "Gas")',
    'site:energyjobline.com ("Electrical" OR "E&I") ("Middle East" OR "UAE" OR "Saudi" OR "Qatar")',
]

# دول ومسميات البحث في Jooble API
JOOBLE_LOCATIONS = ["UAE", "Saudi Arabia", "Qatar", "Kuwait", "Oman", "Bahrain"]
JOOBLE_KEYWORDS = ["Electrical Supervisor", "Chief Electrician", "Rig Electrician", "E&I Supervisor"]


def is_blacklisted(text: str, url: str = "") -> bool:
    combined = f"{text} {url}".lower()
    return any(b in combined for b in BLACKLIST_KEYWORDS)


def detect_gulf_location(text: str) -> str:
    low = text.lower()
    mapping = [
        (["kuwait", "الكويت"], "Kuwait"),
        (["uae", "dubai", "abu dhabi", "sharjah", "الإمارات", "ابوظبي", "أبوظبي", "دبي", "الشارقة"], "UAE"),
        (["saudi", "ksa", "riyadh", "jeddah", "dammam", "khobar", "dhahran", "السعودية", "الرياض", "جدة", "الدمام", "الخبر"], "Saudi Arabia"),
        (["qatar", "doha", "قطر", "الدوحة"], "Qatar"),
        (["oman", "muscat", "عمان", "مسقط"], "Oman"),
        (["bahrain", "manama", "البحرين"], "Bahrain"),
    ]
    for keys, label in mapping:
        if any(k in low for k in keys):
            return label
    if any(k in low for k in ["gcc", "middle east", "arabian gulf", "gulf", "الخليج", "مجلس التعاون", "الشرق الأوسط"]):
        return "Middle East / GCC"
    return ""


def compute_match_score(title: str, description: str) -> int:
    text = f"{title} {description}".lower()
    score = 55

    # نقاط قوية لمسميات الإشراف الكهربائي والحفر
    high_value = [
        "electrical supervisor", "chief electrician", "rig electrician",
        "مشرف صيانة كهربائي", "مشرف كهرباء", "كهربائي منصات"
    ]
    mid_value = [
        "e&i", "atex", "scr", "vfd", "plc", "scada", "drilling",
        "onshore", "offshore", "oil", "gas", "الحفر البري", "الحفر الأرضي", "منصات الحفر"
    ]
    basic_value = ["electrical", "electrician", "maintenance", "كهربائي", "كهرباء", "صيانة"]

    if any(k in text for k in high_value):
        score += 25
    elif any(k in text for k in basic_value):
        score += 15

    mid_hits = sum(1 for k in mid_value if k in text)
    score += min(mid_hits * 5, 18)

    return min(score, 98)


def extract_tags(text: str) -> list:
    low = text.lower()
    tags = []
    if any(k in low for k in ["electrical", "electrician", "كهرباء", "كهربائي"]):
        tags.append("Electrical")
    if any(k in low for k in ["plc", "scada", "vfd", "scr", "e&i", "instrumentation"]):
        tags.append("PLC/E&I")
    if any(k in low for k in ["drilling", "rig", "حفر", "منصات"]):
        tags.append("Drilling Rig")
    if "atex" in low:
        tags.append("ATEX")
    return tags or ["Oil & Gas"]


def build_job_object(title: str, company: str, location: str, source: str, url: str, summary: str, published_iso: str) -> dict:
    clean_id = "live_" + hashlib.md5(f"{title}|{url}".encode("utf-8")).hexdigest()[:10]
    score = compute_match_score(title, summary)
    return {
        "id": clean_id,
        "title": title.strip()[:160],
        "company": company.strip()[:80] or source,
        "location": location,
        "region": "Gulf",
        "rotation": "28/28" if any(k in summary.lower() for k in ["28/28", "rotation", "rotational", "منصات"]) else "Full-Time",
        "source": source,
        "match_score": score,
        "salary_range": "Competitive",
        "tags": extract_tags(f"{title} {summary}"),
        "summary": summary.strip()[:350],
        "description": summary.strip()[:800],
        "tailored_bullets": [
            f"Direct experience aligned with {title.strip()[:80]}.",
            "19+ years of onshore drilling rig electrical maintenance (ENAFOR, 1500HP/2000HP SCR/VFD).",
            "Certified Ism-ATEX Level 2 (INERIS), HV/LV Habilitation, and strong PLC/E&I troubleshooting.",
            "Proven rotational shift execution (28x28) and leadership as Electrical Supervisor."
        ],
        "cover_letter": (
            f"Dear Hiring Team at {company.strip() or 'your organization'},\n\n"
            f"I am writing to express my strong interest in the {title.strip()} position in {location}. "
            "With nearly 20 years of continuous onshore drilling rig experience at ENAFOR "
            "(up to Electrical Supervisor on 1500HP/2000HP SCR/VFD rigs) and Ism-ATEX Level 2 certification, "
            "I am confident I can add immediate value to your operations.\n\nBest regards,\nBachir Limane"
        ),
        "apply_url": url,
        "published_at": published_iso
    }


def parse_pubdate(raw_date: str) -> str:
    if not raw_date:
        return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    try:
        dt = parsedate_to_datetime(raw_date)
        return dt.astimezone(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    except Exception:
        return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def fetch_rss_jobs() -> list:
    results = []
    headers = {"User-Agent": "Mozilla/5.0"}

    for query in RSS_QUERIES:
        encoded = urllib.parse.quote(query)
        rss_url = f"https://news.google.com/rss/search?q={encoded}&hl=en&gl=US&ceid=US:en"
        try:
            req = urllib.request.Request(rss_url, headers=headers)
            with urllib.request.urlopen(req, timeout=15) as resp:
                xml_data = resp.read()
            root = ET.fromstring(xml_data)
            for item in root.findall("./channel/item"):
                title = (item.findtext("title") or "").strip()
                link = (item.findtext("link") or "").strip()
                pub_date = parse_pubdate(item.findtext("pubDate") or "")
                source_el = item.find("source")
                source_name = source_el.text.strip() if source_el is not None and source_el.text else "JobBoardRSS"
                raw_desc = re.sub(r"<[^>]+>", " ", (item.findtext("description") or "")).strip()

                combined = f"{title} {raw_desc} {source_name}"
                if is_blacklisted(combined, link):
                    continue

                gulf_loc = detect_gulf_location(combined)
                if not gulf_loc:
                    continue

                if not any(k in combined.lower() for k in ROLE_KEYWORDS):
                    continue

                job = build_job_object(
                    title=title,
                    company=source_name,
                    location=gulf_loc,
                    source="LinkedInPost" if "linkedin.com/posts" in query else source_name,
                    url=link,
                    summary=raw_desc or title,
                    published_iso=pub_date
                )
                if job["match_score"] >= MIN_MATCH_SCORE:
                    results.append(job)
        except Exception as exc:
            print(f"[RSS WARN] Query failed: {exc}")
    return results


def fetch_jooble_jobs() -> list:
    if not JOOBLE_API_KEY:
        print("[JOOBLE] No JOOBLE_API_KEY found in environment. Skipping.")
        return []

    results = []
    api_url = f"https://jooble.org/api/{JOOBLE_API_KEY}"
    for loc in JOOBLE_LOCATIONS:
        for kw in JOOBLE_KEYWORDS:
            payload = json.dumps({"keywords": kw, "location": loc}).encode("utf-8")
            req = urllib.request.Request(
                api_url,
                data=payload,
                headers={"Content-Type": "application/json", "User-Agent": "Mozilla/5.0"}
            )
            try:
                with urllib.request.urlopen(req, timeout=15) as resp:
                    data = json.loads(resp.read().decode("utf-8"))
                for item in data.get("jobs", []):
                    title = item.get("title", "")
                    snippet = re.sub(r"<[^>]+>", " ", item.get("snippet", "")).strip()
                    company = item.get("company", "") or "Jooble"
                    link = item.get("link", "")
                    job_loc = item.get("location", "") or loc
                    updated = item.get("updated", "")
                    pub_iso = updated[:19] + "Z" if len(updated) >= 19 else datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")

                    if is_blacklisted(f"{title} {snippet} {company}", link):
                        continue

                    gulf_loc = detect_gulf_location(f"{job_loc} {title} {snippet}") or loc
                    job = build_job_object(
                        title=title,
                        company=company,
                        location=gulf_loc,
                        source="JoobleAPI",
                        url=link,
                        summary=snippet or title,
                        published_iso=pub_iso
                    )
                    if job["match_score"] >= MIN_MATCH_SCORE:
                        results.append(job)
            except Exception as exc:
                print(f"[JOOBLE WARN] {kw} in {loc} failed: {exc}")
    return results


def main():
    all_jobs = []
    all_jobs.extend(fetch_jooble_jobs())
    all_jobs.extend(fetch_rss_jobs())

    # إزالة التكرار حسب الرابط أو العنوان
    seen = set()
    unique_jobs = []
    for job in all_jobs:
        dedupe_key = job["title"].lower().strip()
        if dedupe_key not in seen:
            seen.add(dedupe_key)
            unique_jobs.append(job)

    # ترتيب من الأحدث إلى الأقدم
    unique_jobs.sort(key=lambda x: x.get("published_at", ""), reverse=True)
    final_jobs = unique_jobs[:MAX_JOBS]

    output = {
        "updated_at": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "source": "github-actions",
        "count": len(final_jobs),
        "jobs": final_jobs
    }

    OUTPUT_PATH.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT_PATH.write_text(json.dumps(output, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"[OK] Saved {len(final_jobs)} Gulf jobs to {OUTPUT_PATH}")


if __name__ == "__main__":
    main()
