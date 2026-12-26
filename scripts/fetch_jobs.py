import hashlib
import html
import json
import os
import re
import socket
import urllib.error
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET
from datetime import datetime, timedelta, timezone
from email.utils import parsedate_to_datetime

OUTPUT_PATH = "data/jobs.json"
MIN_MATCH_SCORE = 90
MAX_JOBS = 80
MAX_RSS_AGE_DAYS = 14
HTTP_TIMEOUT_SECONDS = 8
CIRCUIT_BREAKER_THRESHOLD = 2

JOOBLE_API_KEY = os.environ.get("JOOBLE_API_KEY", "").strip()
ADZUNA_APP_ID = os.environ.get("ADZUNA_APP_ID", "").strip()
ADZUNA_APP_KEY = os.environ.get("ADZUNA_APP_KEY", "").strip()

DEFAULT_HEADERS = {
    "User-Agent": (
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 "
        "(KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
    ),
    "Accept": "application/rss+xml, application/xml, text/xml, text/html, application/json;q=0.9, */*;q=0.8",
    "Accept-Language": "en-US,en;q=0.9,ar;q=0.8",
}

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

JOB_BOARD_COMPANIES = {
    "",
    "google",
    "google news rss",
    "linkedin",
    "jooble",
    "adzuna",
    "rigzone",
    "oilcareers",
    "gulftalent",
    "naukrigulf",
    "careerjet",
    "bayt",
    "tanqeeb",
    "energyjobline",
    "indeed",
    "glassdoor",
    "web",
    "worldwide",
    "unknown",
}

TARGET_ROLE_KEYWORDS = [
    "Chief Electrician",
    "Rig Electrician",
    "Electrical Supervisor",
    "E&I Supervisor",
]

# Google News RSS queries covering Algeria, Gulf (Qatar, Oman, UAE, Saudi, Kuwait, Bahrain), and Worldwide
RSS_QUERIES = [
    # --- Gulf (LinkedIn Jobs & Posts) ---
    'site:linkedin.com/jobs ("Electrical Supervisor" OR "Chief Electrician" OR "Rig Electrician") ("Qatar" OR "Oman" OR "UAE" OR "Saudi Arabia" OR "Kuwait" OR "Bahrain")',
    'site:linkedin.com/jobs ("E&I Supervisor" OR "Electrical Engineer" OR "PLC" OR "ATEX" OR "SCR" OR "VFD") ("Oil" OR "Gas" OR "Drilling" OR "Rig") ("Qatar" OR "Oman" OR "UAE" OR "Saudi" OR "Kuwait" OR "Bahrain")',
    'site:linkedin.com/posts ("Electrical Supervisor" OR "Chief Electrician" OR "Rig Electrician") ("Qatar" OR "Oman" OR "UAE" OR "Abu Dhabi" OR "Dubai" OR "Saudi" OR "Kuwait" OR "Bahrain" OR "GCC") ("hiring" OR "vacancy" OR "urgent" OR "cv" OR "apply")',
    'site:linkedin.com/posts ("Electrical" OR "Electrician" OR "E&I") ("Aramco" OR "ADNOC" OR "KOC" OR "KNPC" OR "KGOC" OR "QatarEnergy" OR "PDO" OR "OQ" OR "Bapco" OR "ADES" OR "Nabors" OR "Arabian Drilling" OR "ADNOC Drilling") ("hiring" OR "vacancy" OR "job" OR "cv")',
    'site:linkedin.com/posts ("مشرف كهرباء" OR "مشرف صيانة كهربائي" OR "كهربائي منصات" OR "الحفر البري") ("قطر" OR "عمان" OR "الإمارات" OR "السعودية" OR "الكويت" OR "البحرين" OR "الخليج")',
    # --- Algeria (Oil & Gas / Drilling Electrical) ---
    'site:linkedin.com/jobs ("Electrical Supervisor" OR "Chief Electrician" OR "Rig Electrician" OR "E&I Supervisor") ("Algeria" OR "Hassi Messaoud" OR "Sonatrach" OR "In Amenas" OR "Algiers")',
    'site:linkedin.com/posts ("Electrical" OR "Electrician" OR "E&I" OR "Superviseur Electrique" OR "كهربائي") ("Algeria" OR "Algérie" OR "Hassi Messaoud" OR "Sonatrach" OR "الجزائر" OR "حاسي مسعود") ("hiring" OR "recrutement" OR "job" OR "cv" OR "توظيف")',
    '("Chief Electrician" OR "Rig Electrician" OR "Electrical Supervisor") ("Algeria" OR "Hassi Messaoud" OR "Sonatrach" OR "ENTP" OR "ENAFOR") ("Oil" OR "Gas" OR "Drilling" OR "Rig")',
    # --- Worldwide / Rotational (28/28, Offshore, Onshore) ---
    'site:linkedin.com/jobs ("Chief Electrician" OR "Rig Electrician" OR "Electrical Supervisor") ("28/28" OR "Offshore" OR "Onshore" OR "Rotation" OR "Jackup" OR "Drillship")',
    '("Chief Electrician" OR "Rig Electrician" OR "Electrical Supervisor") ("SLB" OR "Schlumberger" OR "Halliburton" OR "Baker Hughes" OR "Weatherford" OR "KCA Deutag" OR "Nabors" OR "Transocean" OR "Valaris" OR "Seadrill")',
    # --- Specialized Boards via Google News RSS (freshness backup) ---
    'site:rigzone.com ("Chief Electrician" OR "Rig Electrician" OR "Electrical Supervisor" OR "E&I Supervisor") ("Qatar" OR "Oman" OR "UAE" OR "Saudi" OR "Middle East" OR "Algeria" OR "Offshore" OR "Onshore")',
    'site:oilcareers.com OR site:oilandgasjobsearch.com ("Chief Electrician" OR "Rig Electrician" OR "Electrical Supervisor" OR "E&I") ("Qatar" OR "Oman" OR "UAE" OR "Saudi" OR "Algeria" OR "Offshore" OR "Drilling")',
    'site:gulftalent.com ("Chief Electrician" OR "Rig Electrician" OR "Electrical Supervisor" OR "E&I Supervisor") ("Qatar" OR "Oman" OR "UAE" OR "Saudi" OR "Kuwait" OR "Bahrain")',
    'site:naukrigulf.com ("Chief Electrician" OR "Rig Electrician" OR "Electrical Supervisor" OR "E&I") ("Oil" OR "Gas" OR "Drilling" OR "Rig")',
    'site:bayt.com OR site:tanqeeb.com ("Chief Electrician" OR "Rig Electrician" OR "Electrical Supervisor" OR "مشرف كهرباء") ("Oil" OR "Gas" OR "Drilling" OR "بترول" OR "نفط" OR "حفر")',
    'site:energyjobline.com ("Chief Electrician" OR "Rig Electrician" OR "Electrical Supervisor" OR "E&I") ("Middle East" OR "Algeria" OR "Qatar" OR "Oman" OR "UAE" OR "Saudi" OR "Offshore")',
    '(site:careers.aramco.com OR site:jobs.slb.com OR site:jobs.halliburton.com OR site:careers.bakerhughes.com OR site:careers.qatarenergy.qa OR site:careers.oq.com) ("Electrical" OR "Electrician" OR "E&I")',
]

# Direct public RSS / search endpoints for specialized Oil & Gas boards
RIGZONE_RSS_URLS = [
    "https://www.rigzone.com/news/rss/rigzone_jobs.aspx",
    "https://www.rigzone.com/jobs/rss/",
]
RIGZONE_SEARCH_URLS = [
    "https://www.rigzone.com/oil/jobs/search/?sk=Chief+Electrician",
    "https://www.rigzone.com/oil/jobs/search/?sk=Rig+Electrician",
    "https://www.rigzone.com/oil/jobs/search/?sk=Electrical+Supervisor",
]

OILCAREERS_RSS_URLS = [
    "https://www.oilcareers.com/rss/jobs.xml",
    "https://www.oilandgasjobsearch.com/rss/jobs.xml",
]
OILCAREERS_SEARCH_URLS = [
    "https://www.oilcareers.com/search?q=Chief+Electrician",
    "https://www.oilcareers.com/search?q=Rig+Electrician",
    "https://www.oilcareers.com/search?q=Electrical+Supervisor",
    "https://www.oilandgasjobsearch.com/jobs?query=Electrical+Supervisor",
]

GULFTALENT_SEARCH_URLS = [
    "https://www.gulftalent.com/jobs/search?pos_ref=Chief+Electrician",
    "https://www.gulftalent.com/jobs/search?pos_ref=Rig+Electrician",
    "https://www.gulftalent.com/jobs/search?pos_ref=Electrical+Supervisor",
]

NAUKRIGULF_SEARCH_URLS = [
    "https://www.naukrigulf.com/chief-electrician-jobs",
    "https://www.naukrigulf.com/rig-electrician-jobs",
    "https://www.naukrigulf.com/electrical-supervisor-oil-gas-jobs",
]

JOOBLE_LOCATIONS = ["Algeria", "Qatar", "Oman", "UAE", "Saudi Arabia", "Kuwait", "Bahrain", ""]
ADZUNA_COUNTRIES = ["gb", "us", "sg", "nl", "au"]
ADZUNA_QUERIES = [
    "Chief Electrician offshore rig",
    "Rig Electrician drilling",
    "Electrical Supervisor oil gas",
]

BIDI_CHARS_RE = re.compile(r"[\u200e\u200f\u202a-\u202e\u2066-\u2069]")
TRACKING_QUERY_PARAMS = {
    "utm_source",
    "utm_medium",
    "utm_campaign",
    "utm_term",
    "utm_content",
    "fbclid",
    "gclid",
    "ref",
    "source",
    "oc",
}


class HostCircuitBreaker:
    """Skips remaining requests to any host after N consecutive timeout/network/block errors."""

    def __init__(self, threshold: int = CIRCUIT_BREAKER_THRESHOLD) -> None:
        self.threshold = threshold
        self._failures: dict[str, int] = {}
        self._opened: set[str] = set()

    @staticmethod
    def _host_of(url: str) -> str:
        return (urllib.parse.urlparse(url).netloc or "unknown").lower()

    def is_open(self, url: str) -> bool:
        return self._host_of(url) in self._opened

    def record_success(self, url: str) -> None:
        host = self._host_of(url)
        self._failures[host] = 0

    def record_failure(self, url: str, reason: str, trip_immediately: bool = False) -> None:
        host = self._host_of(url)
        if host in self._opened:
            return
        count = self.threshold if trip_immediately else self._failures.get(host, 0) + 1
        self._failures[host] = count
        if count >= self.threshold:
            self._opened.add(host)
            print(f"[CIRCUIT BREAKER] Skipping remaining requests to {host} ({reason})")


def safe_fetch(
    url: str,
    breaker: HostCircuitBreaker,
    timeout: int = HTTP_TIMEOUT_SECONDS,
    data: bytes | None = None,
    headers: dict[str, str] | None = None,
    method: str = "GET",
) -> bytes | None:
    """Fetches a URL with strict timeout and per-host circuit breaking (no retries)."""
    if breaker.is_open(url):
        return None
    req_headers = dict(DEFAULT_HEADERS)
    if headers:
        req_headers.update(headers)
    try:
        req = urllib.request.Request(url, data=data, headers=req_headers, method=method)
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            body = resp.read()
        breaker.record_success(url)
        return body
    except urllib.error.HTTPError as e:
        code = getattr(e, "code", 0)
        if code in (403, 429):
            breaker.record_failure(url, f"HTTP {code} blocked", trip_immediately=True)
        elif code >= 500:
            breaker.record_failure(url, f"HTTP {code}")
        else:
            print(f"[HTTP WARN] {urllib.parse.urlparse(url).netloc} -> HTTP {code}")
        return None
    except (urllib.error.URLError, TimeoutError, socket.timeout, OSError) as e:
        breaker.record_failure(url, str(e)[:80])
        return None
    except Exception as e:
        breaker.record_failure(url, str(e)[:80])
        return None


def strip_html(raw: str) -> str:
    unescaped = html.unescape(raw or "")
    cleaned = re.sub(r"<[^>]+>", " ", unescaped)
    cleaned = BIDI_CHARS_RE.sub("", cleaned)
    cleaned = cleaned.replace("\xa0", " ").replace("&nbsp;", " ")
    return re.sub(r"\s+", " ", cleaned).strip()


def normalize_text(raw: str) -> str:
    cleaned = strip_html(raw).lower()
    return re.sub(r"\W+", "", cleaned)


def normalize_url(raw_url: str) -> str:
    text = (raw_url or "").strip()
    if not text:
        return ""
    try:
        parsed = urllib.parse.urlparse(text)
        host = parsed.netloc.lower()
        if host.startswith("www."):
            host = host[4:]
        path = parsed.path.rstrip("/")
        filtered_qs = [
            (k, v)
            for k, v in urllib.parse.parse_qsl(parsed.query, keep_blank_values=False)
            if k.lower() not in TRACKING_QUERY_PARAMS
        ]
        filtered_qs.sort()
        query = urllib.parse.urlencode(filtered_qs)
        return f"{host}{path}?{query}" if query else f"{host}{path}"
    except Exception:
        return text.lower().rstrip("/")


def is_blacklisted(text: str, url: str = "") -> bool:
    combined = f"{text} {url}".lower()
    return any(b in combined for b in BLACKLIST_KEYWORDS)


def detect_location_and_region(text: str, fallback_location: str = "", fallback_region: str = "Worldwide") -> tuple[str, str]:
    low = strip_html(text).lower()

    algeria_keys = [
        "algeria",
        "algérie",
        "algerie",
        "hassi messaoud",
        "hassi r'mel",
        "hassi rmel",
        "in amenas",
        "in salah",
        "ouargla",
        "skikda",
        "arzew",
        "oran",
        "algiers",
        "alger",
        "sonatrach",
        "entp",
        "enafor",
        "الجزائر",
        "حاسي مسعود",
        "حاسي الرمل",
        "ورقلة",
        "سكيكدة",
        "سوناطراك",
    ]
    if any(k in low for k in algeria_keys):
        if "hassi messaoud" in low or "حاسي مسعود" in low:
            return "Hassi Messaoud, Algeria", "Algeria"
        return "Algeria", "Algeria"

    gulf_mapping = [
        (["qatar", "doha", "ras laffan", "mesaieed", "قطر", "الدوحة"], "Qatar"),
        (["oman", "muscat", "salalah", "fahud", "nimr", "عمان", "مسقط"], "Oman"),
        (
            ["uae", "united arab emirates", "dubai", "abu dhabi", "sharjah", "ruwais", "الإمارات", "أبوظبي", "دبي"],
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
                "jubail",
                "dhahran",
                "السعودية",
                "الرياض",
                "الدمام",
            ],
            "Saudi Arabia",
        ),
        (["kuwait", "ahmadi", "الكويت"], "Kuwait"),
        (["bahrain", "manama", "البحرين", "المنامة"], "Bahrain"),
    ]
    for keys, label in gulf_mapping:
        if any(k in low for k in keys):
            return label, "Gulf"

    if any(k in low for k in ["gcc", "middle east", "arabian gulf", "gulf", "الخليج", "الشرق الأوسط"]):
        return "Middle East / GCC", "Gulf"

    if fallback_location:
        return fallback_location, fallback_region
    return "Worldwide", "Worldwide"


def compute_match_score(title: str, description: str) -> int:
    text = strip_html(f"{title} {description}").lower()
    exact_roles = [
        "electrical supervisor",
        "chief electrician",
        "rig electrician",
        "e&i supervisor",
        "electrical maintenance supervisor",
        "senior electrician",
        "lead electrician",
        "offshore electrician",
        "drilling electrician",
        "superviseur electrique",
        "superviseur électrique",
        "chef electricien",
        "chef électricien",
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
        "jackup",
        "drillship",
        "fpso",
        "oil",
        "gas",
        "petroleum",
        "scr",
        "vfd",
        "plc",
        "scada",
        "atex",
        "e&i",
        "28/28",
        "rotation",
        "rotational",
        "adnoc",
        "aramco",
        "koc",
        "knpc",
        "kgoc",
        "qatarenergy",
        "pdo",
        "oq",
        "bapco",
        "sonatrach",
        "entp",
        "enafor",
        "ades",
        "nabors",
        "kuwait drilling",
        "arabian drilling",
        "slb",
        "schlumberger",
        "halliburton",
        "baker hughes",
        "weatherford",
        "kca deutag",
        "transocean",
        "valaris",
        "seadrill",
        "worley",
        "wood",
        "mcdermott",
        "petrofac",
        "halian",
        "حفر",
        "منصات",
        "الحفر البري",
        "الحفر الأرضي",
        "نفط",
        "بترول",
        "أرامكو",
        "أدنوك",
        "سوناطراك",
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


def extract_tags(text: str) -> list[str]:
    low = strip_html(text).lower()
    tags = []
    for label, kw in [
        ("Electrical", ["electrical", "electrician", "electrique", "كهرباء", "كهربائي"]),
        ("Drilling", ["drilling", "rig", "jackup", "drillship", "حفر", "منصات"]),
        ("Offshore", ["offshore", "fpso", "marine"]),
        ("Oil & Gas", ["oil", "gas", "petroleum", "نفط", "بترول"]),
        ("E&I", ["e&i", "instrumentation"]),
        ("SCR/VFD", ["scr", "vfd"]),
        ("ATEX", ["atex"]),
        ("PLC", ["plc", "scada"]),
        ("28/28", ["28/28", "rotation", "rotational"]),
    ]:
        if any(k in low for k in kw):
            tags.append(label)
    return tags or ["Electrical"]


def detect_source(url: str, fallback: str = "Web") -> str:
    low = (url or "").lower()
    for token, label in [
        ("linkedin.com", "LinkedIn"),
        ("rigzone.com", "Rigzone"),
        ("oilcareers.com", "OilCareers"),
        ("oilandgasjobsearch.com", "OilCareers"),
        ("gulftalent.com", "GulfTalent"),
        ("naukrigulf.com", "NaukriGulf"),
        ("bayt.com", "Bayt"),
        ("tanqeeb.com", "Tanqeeb"),
        ("energyjobline.com", "EnergyJobline"),
    ]:
        if token in low:
            return label
    return fallback


def extract_company_from_title(title: str, fallback: str) -> str:
    clean = strip_html(title)
    patterns = [
        r"\bat\s+([A-Z][A-Za-z0-9&.,'() -]{2,45}?)(?:\s*[-|–—]|\s+in\s+|$)",
        r"(?:في|شركة)\s+([A-Za-z0-9&.,'() -]{2,45}?)(?:\s*[-|–—]|\s+بالتوظيف|$)",
    ]
    for pat in patterns:
        m = re.search(pat, clean)
        if m:
            candidate = m.group(1).strip(" -|–—.,")
            if candidate and candidate.lower() not in JOB_BOARD_COMPANIES:
                return candidate
    return fallback


def parse_pub_date(raw: str) -> datetime | None:
    text = strip_html(raw)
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
        pass
    # Relative dates like "2 days ago", "5 hours ago", "Today", "Yesterday", "1 week ago"
    low = text.lower()
    now = datetime.now(timezone.utc)
    if "just now" in low or "today" in low:
        return now
    if "yesterday" in low:
        return now - timedelta(days=1)
    m = re.search(r"(\d+)\s*(hour|hr|day|week|month|minute|min)", low)
    if m:
        amount = int(m.group(1))
        unit = m.group(2)
        if unit.startswith("min"):
            return now - timedelta(minutes=amount)
        if unit.startswith("h"):
            return now - timedelta(hours=amount)
        if unit.startswith("d"):
            return now - timedelta(days=amount)
        if unit.startswith("w"):
            return now - timedelta(weeks=amount)
        if unit.startswith("m"):
            return now - timedelta(days=amount * 30)
    # Explicit formats like "25 Dec 2026" or "2026-12-25"
    for fmt in ("%d %b %Y", "%d %B %Y", "%b %d, %Y", "%B %d, %Y", "%Y-%m-%d"):
        try:
            dt = datetime.strptime(text[:20].strip(), fmt)
            return dt.replace(tzinfo=timezone.utc)
        except Exception:
            continue
    return None


def make_job_record(
    title: str,
    company: str,
    location: str,
    region: str,
    url: str,
    description: str,
    source: str,
    score: int,
    published_at: str = "",
) -> dict:
    clean_title = strip_html(title)[:180]
    clean_company = strip_html(company)[:80] or source
    clean_desc = strip_html(description)[:600]
    norm_url = normalize_url(url)
    job_id = "live_" + hashlib.md5(f"{clean_title}|{norm_url}".encode("utf-8")).hexdigest()[:10]
    record = {
        "id": job_id,
        "title": clean_title,
        "company": clean_company,
        "location": location or "Worldwide",
        "region": region or "Worldwide",
        "rotation": "28/28" if "28/28" in f"{clean_title} {clean_desc}" else "Full-Time",
        "source": source,
        "match_score": score,
        "salary_range": "Competitive",
        "tags": extract_tags(f"{clean_title} {clean_desc}"),
        "summary": clean_desc[:240],
        "description": clean_desc,
        "url": url,
        "tailored_bullets": [
            f"Direct experience aligned with {clean_title}",
            "19+ years of onshore drilling rig electrical maintenance & supervision",
            "Certified Ism-ATEX Level 2 (INERIS), SCR/VFD & High/Low Voltage Habilitation",
        ],
    }
    if published_at:
        record["published_at"] = published_at
    return record


def parse_rss_items(
    xml_data: bytes,
    default_source: str,
    cutoff: datetime,
    require_pub_date: bool = True,
) -> tuple[list[dict], int]:
    results: list[dict] = []
    skipped_old = 0
    try:
        root = ET.fromstring(xml_data)
    except Exception:
        return results, skipped_old

    # Handle both RSS (<item>) and Atom (<entry>) feeds
    items = root.findall(".//item")
    is_atom = False
    if not items:
        items = [el for el in root.iter() if el.tag.endswith("}entry") or el.tag == "entry"]
        is_atom = True

    for item in items:
        if is_atom:
            title = ""
            link = ""
            desc = ""
            pub_date_raw = ""
            for child in item:
                tag = child.tag.split("}", 1)[-1]
                if tag == "title":
                    title = child.text or ""
                elif tag == "link":
                    link = child.attrib.get("href") or (child.text or "")
                elif tag in ("summary", "content"):
                    desc = child.text or desc
                elif tag in ("published", "updated"):
                    pub_date_raw = child.text or pub_date_raw
        else:
            title = (item.findtext("title") or "").strip()
            link = (item.findtext("link") or "").strip()
            desc = (item.findtext("description") or "").strip()
            pub_date_raw = (item.findtext("pubDate") or item.findtext("date") or "").strip()

        pub_dt = parse_pub_date(pub_date_raw)
        if pub_dt is None:
            if require_pub_date:
                skipped_old += 1
                continue
        elif pub_dt < cutoff:
            skipped_old += 1
            continue

        clean_title = strip_html(title)
        clean_desc = strip_html(desc)
        if not clean_title or is_blacklisted(f"{clean_title} {clean_desc}", link):
            continue
        score = compute_match_score(clean_title, clean_desc)
        if score < MIN_MATCH_SCORE:
            continue
        loc, region = detect_location_and_region(f"{clean_title} {clean_desc}")
        src = detect_source(f"{link} {clean_title}", default_source)
        company = extract_company_from_title(clean_title, src)
        published_iso = pub_dt.strftime("%Y-%m-%dT%H:%M:%SZ") if pub_dt else ""
        results.append(
            make_job_record(
                clean_title, company, loc, region, link.strip(), clean_desc, src, score, published_at=published_iso
            )
        )
    return results, skipped_old


def parse_html_job_links(
    raw_html: bytes,
    base_url: str,
    source_name: str,
    link_pattern: str,
    cutoff: datetime,
) -> tuple[list[dict], int]:
    """Generic safe HTML extractor for public job search pages (no external deps)."""
    results: list[dict] = []
    skipped_old = 0
    text = raw_html.decode("utf-8", errors="ignore")
    matches = list(re.finditer(link_pattern, text, re.IGNORECASE | re.DOTALL))
    seen_local = set()

    for idx, m in enumerate(matches):
        href = html.unescape(m.group("url")).strip()
        raw_title = m.group("title")
        if not href or not raw_title:
            continue
        full_url = urllib.parse.urljoin(base_url, href)
        if full_url in seen_local:
            continue
        seen_local.add(full_url)

        # Scope snippet to this job link's card so dates/locations don't bleed across cards
        next_start = matches[idx + 1].start() if idx + 1 < len(matches) else len(text)
        end = min(len(text), m.end() + 450, next_start)
        snippet = strip_html(text[m.start():end])

        # Try to extract a relative or explicit date from surrounding card text
        date_match = re.search(
            r"(\b(?:today|yesterday|just now)\b|\b\d+\s*(?:hour|hr|day|week|month)s?\s+ago\b|\b\d{1,2}\s+(?:jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\s+\d{4}\b)",
            snippet,
            re.IGNORECASE,
        )
        pub_dt = parse_pub_date(date_match.group(1)) if date_match else None
        if pub_dt is not None and pub_dt < cutoff:
            skipped_old += 1
            continue

        clean_title = strip_html(raw_title)
        if not clean_title or len(clean_title) < 6 or is_blacklisted(f"{clean_title} {snippet}", full_url):
            continue
        score = compute_match_score(clean_title, snippet)
        if score < MIN_MATCH_SCORE:
            continue

        loc, region = detect_location_and_region(f"{clean_title} {snippet}")
        company = extract_company_from_title(clean_title, source_name)
        published_iso = pub_dt.strftime("%Y-%m-%dT%H:%M:%SZ") if pub_dt else ""
        results.append(
            make_job_record(
                clean_title, company, loc, region, full_url, snippet, source_name, score, published_at=published_iso
            )
        )
    return results, skipped_old


def fetch_google_rss_jobs(breaker: HostCircuitBreaker, cutoff: datetime) -> tuple[list[dict], int]:
    results: list[dict] = []
    skipped_old = 0
    for query in RSS_QUERIES:
        fresh_query = f"{query} when:7d"
        encoded = urllib.parse.quote(fresh_query)
        rss_url = f"https://news.google.com/rss/search?q={encoded}&hl=en-US&gl=US&ceid=US:en&tbs=qdr:w"
        if breaker.is_open(rss_url):
            break
        xml_data = safe_fetch(rss_url, breaker)
        if not xml_data:
            continue
        items, old_count = parse_rss_items(xml_data, "Google News RSS", cutoff, require_pub_date=True)
        results.extend(items)
        skipped_old += old_count
    return results, skipped_old


def fetch_rigzone_jobs(breaker: HostCircuitBreaker, cutoff: datetime) -> tuple[list[dict], int]:
    results: list[dict] = []
    skipped_old = 0
    for rss_url in RIGZONE_RSS_URLS:
        data = safe_fetch(rss_url, breaker)
        if not data:
            continue
        items, old_count = parse_rss_items(data, "Rigzone", cutoff, require_pub_date=True)
        results.extend(items)
        skipped_old += old_count

    pattern = r'<a[^>]+href=["\'](?P<url>/(?:oil/)?jobs/postings/[^"\']+)["\'][^>]*>(?P<title>.*?)</a>'
    for page_url in RIGZONE_SEARCH_URLS:
        if breaker.is_open(page_url):
            break
        data = safe_fetch(page_url, breaker)
        if not data:
            continue
        items, old_count = parse_html_job_links(data, "https://www.rigzone.com", "Rigzone", pattern, cutoff)
        results.extend(items)
        skipped_old += old_count
    return results, skipped_old


def fetch_oilcareers_jobs(breaker: HostCircuitBreaker, cutoff: datetime) -> tuple[list[dict], int]:
    results: list[dict] = []
    skipped_old = 0
    for rss_url in OILCAREERS_RSS_URLS:
        data = safe_fetch(rss_url, breaker)
        if not data:
            continue
        items, old_count = parse_rss_items(data, "OilCareers", cutoff, require_pub_date=True)
        results.extend(items)
        skipped_old += old_count

    pattern = r'<a[^>]+href=["\'](?P<url>[^"\']*(?:/job/|/jobs/[^/"\'?]+-\d+)[^"\']*)["\'][^>]*>(?P<title>.*?)</a>'
    for page_url in OILCAREERS_SEARCH_URLS:
        if breaker.is_open(page_url):
            continue
        data = safe_fetch(page_url, breaker)
        if not data:
            continue
        origin = f"{urllib.parse.urlparse(page_url).scheme}://{urllib.parse.urlparse(page_url).netloc}"
        items, old_count = parse_html_job_links(data, origin, "OilCareers", pattern, cutoff)
        results.extend(items)
        skipped_old += old_count
    return results, skipped_old


def fetch_gulftalent_jobs(breaker: HostCircuitBreaker, cutoff: datetime) -> tuple[list[dict], int]:
    results: list[dict] = []
    skipped_old = 0
    pattern = r'<a[^>]+href=["\'](?P<url>/(?:uae|saudi-arabia|qatar|oman|kuwait|bahrain)/jobs/[^"\']+-\d+)["\'][^>]*>(?P<title>.*?)</a>'
    for page_url in GULFTALENT_SEARCH_URLS:
        if breaker.is_open(page_url):
            break
        data = safe_fetch(page_url, breaker)
        if not data:
            continue
        items, old_count = parse_html_job_links(data, "https://www.gulftalent.com", "GulfTalent", pattern, cutoff)
        results.extend(items)
        skipped_old += old_count
    return results, skipped_old


def fetch_naukrigulf_jobs(breaker: HostCircuitBreaker, cutoff: datetime) -> tuple[list[dict], int]:
    results: list[dict] = []
    skipped_old = 0
    pattern = r'<a[^>]+href=["\'](?P<url>https?://(?:www\.)?naukrigulf\.com/[^"\']*job-listings-[^"\']+)["\'][^>]*>(?P<title>.*?)</a>'
    for page_url in NAUKRIGULF_SEARCH_URLS:
        if breaker.is_open(page_url):
            break
        data = safe_fetch(page_url, breaker)
        if not data:
            continue
        items, old_count = parse_html_job_links(data, "https://www.naukrigulf.com", "NaukriGulf", pattern, cutoff)
        results.extend(items)
        skipped_old += old_count
    return results, skipped_old


def fetch_jooble_jobs(breaker: HostCircuitBreaker, cutoff: datetime) -> tuple[list[dict], int]:
    if not JOOBLE_API_KEY:
        print("[Jooble] Skipped (JOOBLE_API_KEY not set)")
        return [], 0
    results: list[dict] = []
    skipped_old = 0
    api_url = f"https://jooble.org/api/{JOOBLE_API_KEY}"
    for loc in JOOBLE_LOCATIONS:
        for kw in TARGET_ROLE_KEYWORDS:
            if breaker.is_open(api_url):
                return results, skipped_old
            payload = json.dumps({"keywords": kw, "location": loc}).encode("utf-8")
            raw = safe_fetch(
                api_url,
                breaker,
                data=payload,
                headers={"Content-Type": "application/json"},
                method="POST",
            )
            if not raw:
                continue
            try:
                data = json.loads(raw.decode("utf-8"))
            except Exception:
                continue
            for j in data.get("jobs", []):
                title = strip_html(j.get("title", ""))
                snippet = strip_html(j.get("snippet", ""))
                link = (j.get("link") or "").strip()
                company = strip_html(j.get("company", "")) or "Jooble"
                raw_location = strip_html(j.get("location", "")) or loc or "Worldwide"
                updated_raw = j.get("updated", "")
                pub_dt = parse_pub_date(updated_raw)
                if pub_dt is not None and pub_dt < cutoff:
                    skipped_old += 1
                    continue
                if not title or is_blacklisted(f"{title} {snippet}", link):
                    continue
                score = compute_match_score(title, snippet)
                if score < MIN_MATCH_SCORE:
                    continue
                detected_loc, region = detect_location_and_region(
                    f"{raw_location} {title} {snippet}", fallback_location=raw_location
                )
                published_iso = pub_dt.strftime("%Y-%m-%dT%H:%M:%SZ") if pub_dt else ""
                results.append(
                    make_job_record(
                        title, company, detected_loc, region, link, snippet, "Jooble", score, published_at=published_iso
                    )
                )
    return results, skipped_old


def fetch_adzuna_jobs(breaker: HostCircuitBreaker, cutoff: datetime) -> tuple[list[dict], int]:
    if not ADZUNA_APP_ID or not ADZUNA_APP_KEY:
        print("[Adzuna] Skipped (ADZUNA_APP_ID / ADZUNA_APP_KEY not set)")
        return [], 0
    results: list[dict] = []
    skipped_old = 0
    for country in ADZUNA_COUNTRIES:
        for query in ADZUNA_QUERIES:
            params = urllib.parse.urlencode(
                {
                    "app_id": ADZUNA_APP_ID,
                    "app_key": ADZUNA_APP_KEY,
                    "what": query,
                    "max_days_old": MAX_RSS_AGE_DAYS,
                    "results_per_page": 20,
                    "content-type": "application/json",
                }
            )
            url = f"https://api.adzuna.com/v1/api/jobs/{country}/search/1?{params}"
            if breaker.is_open(url):
                return results, skipped_old
            raw = safe_fetch(url, breaker)
            if not raw:
                continue
            try:
                data = json.loads(raw.decode("utf-8"))
            except Exception:
                continue
            for j in data.get("results", []):
                title = strip_html(j.get("title", ""))
                desc = strip_html(j.get("description", ""))
                link = (j.get("redirect_url") or "").strip()
                company = strip_html((j.get("company") or {}).get("display_name", "")) or "Adzuna"
                raw_location = strip_html((j.get("location") or {}).get("display_name", ""))
                created_raw = j.get("created", "")
                pub_dt = parse_pub_date(created_raw)
                if pub_dt is not None and pub_dt < cutoff:
                    skipped_old += 1
                    continue
                if not title or is_blacklisted(f"{title} {desc}", link):
                    continue
                score = compute_match_score(title, desc)
                if score < MIN_MATCH_SCORE:
                    continue
                loc, region = detect_location_and_region(
                    f"{raw_location} {title} {desc}", fallback_location=raw_location or country.upper()
                )
                published_iso = pub_dt.strftime("%Y-%m-%dT%H:%M:%SZ") if pub_dt else ""
                results.append(
                    make_job_record(
                        title, company, loc, region, link, desc, "Adzuna", score, published_at=published_iso
                    )
                )
    return results, skipped_old


def _is_better_job(candidate: dict, existing: dict) -> bool:
    cand_real_company = candidate.get("company", "").strip().lower() not in JOB_BOARD_COMPANIES
    exist_real_company = existing.get("company", "").strip().lower() not in JOB_BOARD_COMPANIES
    cand_key = (candidate.get("match_score", 0), 1 if cand_real_company else 0, candidate.get("published_at", ""))
    exist_key = (existing.get("match_score", 0), 1 if exist_real_company else 0, existing.get("published_at", ""))
    return cand_key > exist_key


def deduplicate_jobs(jobs: list[dict]) -> tuple[list[dict], int]:
    """Deduplicates by normalized URL and by normalized (title, company) pair."""
    url_to_idx: dict[str, int] = {}
    title_company_to_idx: dict[tuple[str, str], int] = {}
    unique_jobs: list[dict] = []
    removed = 0

    for job in jobs:
        norm_url = normalize_url(job.get("url", ""))
        norm_title = normalize_text(job.get("title", ""))[:80]
        raw_company = job.get("company", "").strip().lower()
        norm_company = "" if raw_company in JOB_BOARD_COMPANIES else normalize_text(raw_company)[:50]
        tc_key = (norm_title, norm_company)

        existing_idx = None
        if norm_url and norm_url in url_to_idx:
            existing_idx = url_to_idx[norm_url]
        elif tc_key in title_company_to_idx:
            existing_idx = title_company_to_idx[tc_key]

        if existing_idx is not None:
            removed += 1
            if _is_better_job(job, unique_jobs[existing_idx]):
                unique_jobs[existing_idx] = job
                if norm_url:
                    url_to_idx[norm_url] = existing_idx
                title_company_to_idx[tc_key] = existing_idx
        else:
            idx = len(unique_jobs)
            unique_jobs.append(job)
            if norm_url:
                url_to_idx[norm_url] = idx
            title_company_to_idx[tc_key] = idx

    return unique_jobs, removed


def main() -> None:
    os.makedirs(os.path.dirname(OUTPUT_PATH), exist_ok=True)

    old_first_seen: dict[str, str] = {}
    if os.path.exists(OUTPUT_PATH):
        try:
            with open(OUTPUT_PATH, "r", encoding="utf-8") as f:
                old_data = json.load(f)
                for j in old_data.get("jobs", []):
                    if j.get("id") and j.get("first_seen"):
                        old_first_seen[j["id"]] = j["first_seen"]
        except Exception:
            pass

    now = datetime.now(timezone.utc)
    now_date = now.strftime("%Y-%m-%d")
    cutoff = now - timedelta(days=MAX_RSS_AGE_DAYS)
    breaker = HostCircuitBreaker(threshold=CIRCUIT_BREAKER_THRESHOLD)

    combined: list[dict] = []
    total_skipped_old = 0
    sources = [
        ("Google News RSS", fetch_google_rss_jobs),
        ("Rigzone", fetch_rigzone_jobs),
        ("OilCareers", fetch_oilcareers_jobs),
        ("GulfTalent", fetch_gulftalent_jobs),
        ("NaukriGulf", fetch_naukrigulf_jobs),
        ("Jooble", fetch_jooble_jobs),
        ("Adzuna", fetch_adzuna_jobs),
    ]
    for label, fetcher in sources:
        items, skipped_old = fetcher(breaker, cutoff)
        total_skipped_old += skipped_old
        print(f"[{label}] Kept {len(items)} fresh items (skipped {skipped_old} missing/older than {MAX_RSS_AGE_DAYS}d)")
        combined.extend(items)

    final_jobs, dupes_removed = deduplicate_jobs(combined)
    for job in final_jobs:
        job["first_seen"] = old_first_seen.get(job["id"]) or now_date

    final_jobs.sort(
        key=lambda x: (x.get("first_seen", ""), x.get("published_at", ""), x.get("match_score", 0)),
        reverse=True,
    )
    final_jobs = final_jobs[:MAX_JOBS]

    output = {
        "updated_at": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
        "source": "github-actions",
        "count": len(final_jobs),
        "jobs": final_jobs,
    }
    with open(OUTPUT_PATH, "w", encoding="utf-8") as f:
        json.dump(output, f, ensure_ascii=False, indent=2)

    print(
        f"Saved {len(final_jobs)} unique jobs to {OUTPUT_PATH} "
        f"(skipped_old={total_skipped_old}, duplicates_removed={dupes_removed})"
    )


if __name__ == "__main__":
    main()
