import hashlib
import json
import os
import re
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET
from datetime import datetime, timezone

OUTPUT_PATH = "data/jobs.json"
MIN_MATCH_SCORE = 95
MAX_JOBS = 60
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
    '(site:careers.aramco.com OR site:jobs.slb.com OR site:jobs.halliburton.com OR site:careers.bakerhughes.com OR site:careers.qatarenergy.qa OR site:careers.oq.com) ("Electrical" OR "Electrician" OR "E&I")',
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
        "aram
def make_job_record(
    title: str,
    company: str,
    location: str,
    url: str,
    description: str,
    source: str,
    score: int,
) -> dict:
    clean_title = strip_html(title)[:180]
    clean_desc = strip_html(description)[:600]
    job_id = "live_" + hashlib.md5(f"{clean_title}|{url}".encode("utf-8")).hexdigest()[:10]
    return {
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
        "tailored_bullets": [
            f"Direct experience aligned with {clean_title}",
            "19+ years of onshore drilling rig electrical maintenance & supervision",
            "Certified Ism-ATEX Level 2 (INERIS), SCR/VFD & High/Low Voltage Habilitation",
        ],
    }


def fetch_rss_jobs() -> list:
    results = []
    headers = {"User-Agent": "Mozilla/5.0"}
    for
