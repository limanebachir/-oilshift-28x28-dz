#!/usr/bin/env python3
"""
Fetches genuine Oil & Gas, Drilling, Offshore, Onshore, and Rig Electrical
& Maintenance jobs from Jooble API, optional Adzuna API, and public RSS feeds.

Filters out jobs older than 7 days and generic listing pages, strictly keeps
Gulf / GCC / Middle East roles with match_score >= 80, and sorts newest jobs first.
"""

from __future__ import annotations

import hashlib
import html
import json
import os
import re
import sys
import tempfile
import xml.etree.ElementTree as ET
from datetime import datetime, timedelta, timezone
from email.utils import parsedate_to_datetime
from pathlib import Path
from typing import Any
from urllib.parse import quote_plus, urlparse

import requests
from requests.adapters import HTTPAdapter

OUTPUT_PATH = Path(__file__).resolve().parent.parent / "data" / "jobs.json"
RSS_TIMEOUT = (5, 8)
API_TIMEOUT = (5, 12)
MAX_JOBS = 60
MAX_JOB_AGE_DAYS = 7
MIN_MATCH_SCORE = 80
CANDIDATE_NAME = "Limane Bachir"

GULF_KEYWORDS = [
    "uae", "dubai", "abu dhabi", "sharjah",
    "saudi", "ksa", "riyadh", "jeddah", "dammam", "khobar",
    "qatar", "doha", "kuwait", "oman", "muscat",
    "bahrain", "manama", "gcc", "middle east", "arabian gulf", "gulf",
]

GULF_KEYWORD_PATTERN = re.compile(
    r"\b(?:" + "|".join(re.escape(k) for k in GULF_KEYWORDS) + r")\b",
    re.I,
)

GULF_LOCATION_LABELS = (
    ("abu dhabi", "Abu Dhabi, UAE"),
    ("dubai", "Dubai, UAE"),
    ("sharjah", "Sharjah, UAE"),
    ("uae", "UAE"),
    ("united arab emirates", "UAE"),
    ("riyadh", "Riyadh, Saudi Arabia"),
    ("jeddah", "Jeddah, Saudi Arabia"),
    ("dammam", "Dammam, Saudi Arabia"),
    ("khobar", "Al Khobar, Saudi Arabia"),
    ("saudi", "Saudi Arabia"),
    ("ksa", "Saudi Arabia"),
    ("doha", "Doha, Qatar"),
    ("qatar", "Qatar"),
    ("kuwait", "Kuwait"),
    ("muscat", "Muscat, Oman"),
    ("oman", "Oman"),
    ("manama", "Manama, Bahrain"),
    ("bahrain", "Bahrain"),
    ("arabian gulf", "Arabian Gulf"),
    ("gcc", "GCC"),
    ("middle east", "Middle East"),
    ("gulf", "Gulf"),
)

HEADERS = {
    "User-Agent": "OilShift28x28-JobFetcher/2.2 (+https://github.com/limanebachir/-oilshift-28x28-dz)",
    "Accept": "application/json, application/xml, text/xml, */*",
}

_session: requests.Session | None = None


def get_session() -> requests.Session:
    global _session
    if _session is None:
        s = requests.Session()
        adapter = HTTPAdapter(max_retries=0)
        s.mount("http://", adapter)
        s.mount("https://", adapter)
        _session = s
    return _session


def clean_text(raw: str | None) -> str:
    if not raw:
        return ""
    text = html.unescape(raw)
    text = re.sub(r"<[^>]+>", " ", text)
    text = re.sub(r"\s+", " ", text).strip()
    return text


def parse_job_datetime(raw: str | None) -> datetime | None:
    if not raw:
        return None
    text = raw.strip()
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
    return None


def is_within_max_age(published_at: str | None, max_days: int = MAX_JOB_AGE_DAYS) -> bool:
    dt = parse_job_datetime(published_at)
    if dt is None:
        return False
    cutoff = datetime.now(timezone.utc) - timedelta(days=max_days)
    return dt >= cutoff


ELECTRICAL_PRIORITY_TERMS = (
    "chief electrician", "electrical supervisor", "rig electrician",
    "senior electrical", "electrical engineer", "electrician",
    "electrical technician", "e&i", "electrical & instrumentation",
    "electrical and instrumentation", "instrumentation", "instrument technician",
    "scr", "vfd", "ross hill", "plc", "scada", "switchgear",
    "power generation", "high voltage", "hv", "commissioning electrical",
    "electricien", "électricien", "electrique", "électrique",
    "instrumentiste", "automatisme",
)

EXCLUDED_GENERIC_PATTERNS = [
    re.compile(r"\bopen roles\b", re.I),
    re.compile(r"^search\s+oil\s*&\s*gas\s+jobs", re.I),
    re.compile(r"\bjobs?\s+in\s+[a-z\s,]+\(\d[\d,]*\+", re.I),
    re.compile(r"\bskill\s+list\b", re.I),
    re.compile(r"^offshore\s+jobs\s+in\b", re.I),
    re.compile(r"\b\d{1,3},\d{3}\+?\s*(open\s+)?(roles|jobs)\b", re.I),
]

REQUIRED_TITLE_TERMS = (
    "electrician", "electrical", "driller", "drilling", "rig", "rigs",
    "oil", "gas", "oilfield", "offshore", "onshore", "petrol", "petroleum",
    "petrochemical", "turbine", "compressor", "instrumentation", "scada",
    "plc", "hse", "ehs", "mechanic", "mechanical", "technician",
    "toolpusher", "wireline", "slickline", "workover", "atex", "iecex",
    "subsea", "pipeline", "refinery", "wellhead", "maintenance",
    "top drive", "scr", "vfd", "electricien", "électricien", "electrique",
    "électrique", "forage", "foreur", "petrole", "pétrole", "gaz",
    "automatisme", "instrumentiste",
)

EXCLUDED_TITLE_TERMS = (
    "software", "developer", "frontend", "backend", "full stack", "fullstack",
    "devops", "cloud engineer", "intern", "internship", "graduate program",
    "apprentice", "product manager", "sales", "marketing", "account executive",
    "copywriter", "social media", "graphic designer", "data scientist",
    "data engineer", "machine learning", "cybersecurity", "helpdesk",
    "accountant", "bookkeeper", "auditor", "payroll", "lawyer", "attorney",
    "recruiter", "nurse", "doctor", "teacher", "retail", "chef", "waiter",
    "cashier", "ios", "android", "react", "python", "java", "qa engineer",
)

EXCLUDED_NEWS_DOMAINS = (
    "boereport.com", "oilprice.com", "reuters.com", "bloomberg.com",
    "cnbc.com", "forbes.com", "finance.yahoo.com", "marketwatch.com",
    "investing.com", "businesswire.com", "prnewswire.com", "upstreamonline.com",
    "energyvoice.com", "worldoil.com", "offshore-mag.com", "ogj.com",
)


def is_valid_job(title: str, url: str, published_at: str | None) -> bool:
    t = title.strip()
    tl = t.lower()
    if len(t) < 5:
        return False
    if any(p.search(t) for p in EXCLUDED_GENERIC_PATTERNS):
        return False
    if any(bad in tl for bad in EXCLUDED_TITLE_TERMS):
        return False
    if not any(req in tl for req in REQUIRED_TITLE_TERMS):
        return False
    host = (urlparse(url).netloc or "").lower()
    if any(d in host for d in EXCLUDED_NEWS_DOMAINS):
        return False
    if not is_within_max_age(published_at, MAX_JOB_AGE_DAYS):
        return False
    return True


def is_gulf_job(
    title: str = "",
    location: str = "",
    region: str = "",
    description: str = "",
) -> bool:
    combined = f"{title} {location} {region} {description}"
    return bool(GULF_KEYWORD_PATTERN.search(combined))


def detect_gulf_location(text: str) -> str:
    tl = text.lower()
    for term, label in GULF_LOCATION_LABELS:
        if re.search(r"\b" + re.escape(term) + r"\b", tl):
            return label
    return ""


def detect_region(text: str) -> str:
    if GULF_KEYWORD_PATTERN.search(text):
        return "Gulf"
    return "Worldwide"


def detect_rotation(text: str) -> str:
    tl = text.lower()
    if "28/28" in tl or "28x28" in tl:
        return "28/28 Rotation"
    if "rotational" in tl or "rotation" in tl or "expat" in tl:
        return "Rotational"
    if "offshore" in tl:
        return "Offshore Shift"
    return "Full-Time"


def extract_tags(text: str) -> list[str]:
    tl = text.lower()
    tags: list[str] = []
    checks = [
        ("Electrical", ("electrician", "electrical", "electricien", "électricien", "electrique")),
        ("SCR/VFD", ("scr", "vfd", "ross hill")),
        ("PLC/SCADA", ("plc", "scada", "instrument", "automatisme")),
        ("ATEX/HV", ("atex", "iecex", "high voltage", "hv")),
        ("Drilling", ("drilling", "driller", "rig", "forage")),
        ("Offshore", ("offshore", "jack-up", "fpso", "subsea")),
        ("Wireline", ("wireline", "slickline")),
        ("HSE", ("hse", "ehs", "safety")),
        ("Mechanical", ("mechanic", "mechanical", "turbine")),
        ("Oil & Gas", ("oil & gas", "oil and gas", "oilfield", "petrol")),
    ]
    for label, terms in checks:
        if any(term in tl for term in terms):
            tags.append(label)
    return tags[:4]


def compute_score(title: str, company: str, location: str, rotation: str) -> int:
    tl = f"{title} {company} {location}".lower()
    score = 60
    if any(term in tl for term in ELECTRICAL_PRIORITY_TERMS):
        score += 25
    if any(term in tl for term in ("supervisor", "chief", "principal", "lead", "senior")):
        score += 6
    if any(term in tl for term in ("rig", "drilling", "offshore", "onshore", "oilfield")):
        score += 5
    if "28/28" in rotation.lower() or "rotational" in rotation.lower():
        score += 3
    if any(op in tl for op in ("enafor", "sonatrach", "slb", "halliburton", "nabors", "ades", "adnoc", "aramco", "rigzone", "baker hughes", "weatherford")):
        score += 2
    return min(score, 98)


def build_job_record(
    *,
    title: str,
    company: str,
    location: str,
    source: str,
    apply_url: str,
    summary: str,
    published_at: str,
) -> dict[str, Any]:
    title_c = clean_text(title)
    company_c = clean_text(company) or "Oil & Gas Operator"
    location_c = clean_text(location)
    summary_c = clean_text(summary) or f"{title_c} — {company_c}"
    region = detect_region(f"{title_c} {company_c} {location_c} {summary_c}")
    if not location_c:
        location_c = detect_gulf_location(f"{title_c} {company_c} {summary_c}") or "Middle East"
    rotation = detect_rotation(f"{title_c} {summary_c}")
    tags = extract_tags(f"{title_c} {summary_c}")
    match_score = compute_score(title_c, company_c, location_c, rotation)
    job_id = "live_" + hashlib.sha1(f"{title_c}|{company_c}|{apply_url}".encode("utf-8")).hexdigest()[:12]
    tags_str = ", ".join(tags) if tags else "Oil & Gas Field Operations"

    return {
        "id": job_id,
        "title": title_c,
        "company": company_c,
        "location": location_c,
        "region": region,
        "rotation": rotation,
        "source": source,
        "match_score": match_score,
        "salary_range": "Competitive",
        "tags": tags,
        "summary": summary_c[:280],
        "description": summary_c[:500],
        "tailored_bullets": [
            f"Direct experience aligned with the {title_c} role at {company_c} covering {tags_str}.",
            "19+ years of onshore drilling rig electrical maintenance, Ross Hill/NOV SCR & VFD, CAT 3512 generators, and PLC troubleshooting.",
            "Certified Ism-ATEX Level 2 (INERIS), HV/LV Electrical Habilitation, and HSE/PTW/LOTO procedures.",
            f"Proven rotational shift execution and clear handover reporting ({rotation}).",
        ],
        "cover_letter": (
            f"Dear Hiring Team at {company_c},\n\n"
            f"I am applying for the {title_c} position ({location_c} | {rotation}). "
            f"With 19+ years of field experience on onshore drilling rigs—currently serving as Electrical Supervisor—my background directly aligns with your requirements in {tags_str}.\n\n"
            "My expertise includes troubleshooting Ross Hill and NOV SCR/VFD drilling drives, Caterpillar 3512 diesel generators, Kato alternators, Allen-Bradley PLCs, and Woodward governors under strict PTW, LOTO, and Ism-ATEX Level 2 standards.\n\n"
            f"I would welcome the opportunity to discuss how I can contribute to {company_c}. Thank you for your consideration.\n\n"
            f"Best regards,\n{CANDIDATE_NAME}"
        ),
        "apply_url": apply_url,
        "published_at": published_at,
    }


def fetch_jooble() -> list[dict[str, Any]]:
    api_key = os.environ.get("JOOBLE_API_KEY", "").strip()
    if not api_key:
        print("[Jooble] JOOBLE_API_KEY not set; skipping.")
        return []

    url = f"https://jooble.org/api/{api_key}"
    queries = [
        ("Electrical Supervisor drilling rig", "United Arab Emirates"),
        ("Chief Electrician oil gas", "Saudi Arabia"),
        ("Rig Electrician offshore", "Qatar"),
        ("Oil Gas Electrician", "Kuwait"),
        ("Drilling Rig Electrician", "Oman"),
        ("Electrical Engineer oil gas", "Bahrain"),
        ("Electrical Supervisor oil gas", "Middle East"),
        ("Chief Electrician 28/28", "UAE"),
    ]
    results: list[dict[str, Any]] = []
    session = get_session()

    for keywords, location in queries:
        try:
            resp = session.post(
                url,
                json={"keywords": keywords, "location": location, "page": 1},
                headers=HEADERS,
                timeout=API_TIMEOUT,
            )
            if resp.status_code != 200:
                print(f"[Jooble] HTTP {resp.status_code} for '{keywords}' ({location})")
                continue
            data = resp.json()
            for item in data.get("jobs", []):
                title = item.get("title", "")
                link = item.get("link", "")
                updated = item.get("updated") or datetime.now(timezone.utc).isoformat()
                snippet = item.get("snippet", "")
                item_loc = clean_text(item.get("location") or "")
                if not is_valid_job(title, link, updated):
                    continue
                if not is_gulf_job(title, item_loc, "", clean_text(snippet)):
                    continue
                results.append(
                    build_job_record(
                        title=title,
                        company=item.get("company") or "Jooble Listing",
                        location=item_loc or detect_gulf_location(f"{title} {snippet}") or location,
                        source="JoobleAPI",
                        apply_url=link,
                        summary=snippet,
                        published_at=updated,
                    )
                )
        except Exception as exc:
            print(f"[Jooble] Error for '{keywords}': {exc}")

    print(f"[Jooble] Collected {len(results)} valid jobs.")
    return results


def fetch_adzuna() -> list[dict[str, Any]]:
    app_id = os.environ.get("ADZUNA_APP_ID", "").strip()
    app_key = os.environ.get("ADZUNA_APP_KEY", "").strip()
    if not app_id or not app_key:
        return []

    results: list[dict[str, Any]] = []
    session = get_session()
    for country in ("gb", "us"):
        try:
            resp = session.get(
                f"https://api.adzuna.com/v1/api/jobs/{country}/search/1",
                params={
                    "app_id": app_id,
                    "app_key": app_key,
                    "what": "oil gas electrician UAE Saudi Qatar Kuwait Oman Bahrain Middle East",
                    "results_per_page": 20,
                    "max_days_old": MAX_JOB_AGE_DAYS,
                },
                headers=HEADERS,
                timeout=API_TIMEOUT,
            )
            if resp.status_code != 200:
                continue
            for item in resp.json().get("results", []):
                title = item.get("title", "")
                link = item.get("redirect_url", "")
                created = item.get("created", "")
                item_loc = clean_text((item.get("location") or {}).get("display_name", ""))
                desc = clean_text(item.get("description", ""))
                if not is_valid_job(title, link, created):
                    continue
                if not is_gulf_job(title, item_loc, "", desc):
                    continue
                results.append(
                    build_job_record(
                        title=title,
                        company=(item.get("company") or {}).get("display_name", "Adzuna Listing"),
                        location=item_loc or detect_gulf_location(f"{title} {desc}"),
                        source="AdzunaAPI",
                        apply_url=link,
                        summary=desc,
                        published_at=created,
                    )
                )
        except Exception as exc:
            print(f"[Adzuna] Error ({country}): {exc}")

    print(f"[Adzuna] Collected {len(results)} valid jobs.")
    return results


def fetch_google_rss() -> list[dict[str, Any]]:
    queries = [
        (
            "OilGasJobsRSS",
            '("rig electrician" OR "chief electrician" OR "electrical supervisor" OR "E&I") (drilling OR oil OR gas OR offshore) (UAE OR "Abu Dhabi" OR Dubai OR "Saudi Arabia" OR KSA OR Qatar OR Kuwait OR Oman OR Bahrain OR GCC OR "Middle East") when:7d',
        ),
        (
            "OilGasJobsRSS",
            '(SCR OR VFD OR PLC OR instrumentation OR ATEX) (drilling OR rig OR oilfield) (UAE OR Saudi OR Aramco OR ADNOC OR Qatar OR Kuwait OR Oman OR Bahrain OR "Middle East") when:7d',
        ),
        (
            "OilGasJobsRSS",
            '(ADNOC OR Aramco OR "Arabian Drilling" OR ADES OR SLB OR Halliburton OR Nabors) (electrician OR electrical OR drilling OR mechanic OR HSE) (UAE OR Saudi OR Qatar OR Kuwait OR Oman OR Bahrain OR Gulf OR "Middle East") when:7d',
        ),
        (
            "LinkedInJobsRSS",
            'site:linkedin.com/jobs ("rig electrician" OR "chief electrician" OR "electrical supervisor" OR "driller" OR "rig mechanic" OR "HSE") (oil OR gas OR drilling) (UAE OR "Saudi Arabia" OR Qatar OR Kuwait OR Oman OR Bahrain OR "Middle East") when:7d',
        ),
    ]
    results: list[dict[str, Any]] = []
    session = get_session()

    for source_label, q in queries:
        rss_url = f"https://news.google.com/rss/search?q={quote_plus(q)}&hl=en-US&gl=AE&ceid=AE:en"
        try:
            resp = session.get(rss_url, headers=HEADERS, timeout=RSS_TIMEOUT)
            if resp.status_code != 200:
                continue
            root = ET.fromstring(resp.content)
            for item in root.findall(".//item"):
                raw_title = (item.findtext("title") or "").strip()
                link = (item.findtext("link") or "").strip()
                pub_date = (item.findtext("pubDate") or "").strip()
                raw_desc = clean_text(item.findtext("description"))
                company = (item.findtext("source") or "").strip() or "Oil & Gas Operator"

                if " - " in raw_title and raw_title.endswith(company):
                    raw_title = raw_title[: -(len(company) + 3)].strip()

                if not is_valid_job(raw_title, link, pub_date):
                    continue

                detected_loc = detect_gulf_location(f"{raw_title} {company} {raw_desc}")
                if not is_gulf_job(raw_title, detected_loc, "", raw_desc):
                    continue

                summary = raw_desc if raw_desc else f"{raw_title} {company}"
                results.append(
                    build_job_record(
                        title=raw_title,
                        company=company,
                        location=detected_loc,
                        source=source_label,
                        apply_url=link,
                        summary=summary,
                        published_at=pub_date,
                    )
                )
        except Exception as exc:
            print(f"[RSS] Error ({source_label}): {exc}")

    print(f"[RSS] Collected {len(results)} valid Gulf jobs.")
    return results


def deduplicate_and_rank(jobs: list[dict[str, Any]]) -> list[dict[str, Any]]:
    seen_ids: set[str] = set()
    unique: list[dict[str, Any]] = []
    for job in jobs:
        if job.get("match_score", 0) < MIN_MATCH_SCORE:
            continue
        if not is_gulf_job(
            job.get("title", ""),
            job.get("location", ""),
            job.get("region", ""),
            job.get("description", "") or job.get("summary", ""),
        ):
            continue
        key = job["title"].lower().strip() + "|" + job["company"].lower().strip()
        if job["id"] in seen_ids or key in seen_ids:
            continue
        seen_ids.add(job["id"])
        seen_ids.add(key)
        unique.append(job)

    unique.sort(
        key=lambda j: (
            (parse_job_datetime(j.get("published_at")) or datetime(2000, 1, 1, tzinfo=timezone.utc)).timestamp(),
            j.get("match_score", 0),
        ),
        reverse=True,
    )
    return unique[:MAX_JOBS]


def save_atomic(payload: dict[str, Any], path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    fd, tmp_name = tempfile.mkstemp(prefix="jobs_", suffix=".json", dir=str(path.parent))
    try:
        with os.fdopen(fd, "w", encoding="utf-8") as f:
            json.dump(payload, f, ensure_ascii=False, indent=2)
        os.replace(tmp_name, path)
    except Exception:
        if os.path.exists(tmp_name):
            os.unlink(tmp_name)
        raise


def main() -> int:
    all_jobs: list[dict[str, Any]] = []
    all_jobs.extend(fetch_jooble())
    all_jobs.extend(fetch_adzuna())
    all_jobs.extend(fetch_google_rss())

    ranked = deduplicate_and_rank(all_jobs)
    payload = {
        "updated_at": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "source": "github-actions",
        "count": len(ranked),
        "jobs": ranked,
    }
    save_atomic(payload, OUTPUT_PATH)
    print(f"Saved {len(ranked)} fresh jobs to {OUTPUT_PATH}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
