#!/usr/bin/env python3
"""
Fetches genuine Oil & Gas, Drilling, Offshore, Onshore, Petrochemical, and
Field/Rig Electrical & Maintenance jobs from real Oil & Gas public feeds and
job search RSS sources.

Strictly rejects software, IT, robotics, marketing, sales, internship, and
non-field roles. Computes tags and match_score honestly strictly from the
actual job title and description — never inventing Offshore, HSE, or PLC/SCADA
tags unless those exact terms appear in the job text.

Output schema matches app/src/main/java/com/example/model/CareerModels.kt.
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
from datetime import datetime, timezone
from pathlib import Path
from typing import Any
from urllib.parse import quote_plus, urlparse

import requests

try:
    from requests.adapters import HTTPAdapter
except Exception:  # pragma: no cover - allows minimal stubbing in offline tests
    HTTPAdapter = None  # type: ignore[assignment]

OUTPUT_PATH = Path(__file__).resolve().parent.parent / "data" / "jobs.json"
RSS_TIMEOUT: tuple[int, int] = (5, 6)  # (connect_timeout, read_timeout) seconds
API_TIMEOUT: tuple[int, int] = (5, 10)
CIRCUIT_BREAKER_THRESHOLD = 2
USER_AGENT = "OilShift28x28-JobFetcher/2.0 (+https://github.com/limanebachir/-oilshift-28x28-dz)"
MAX_JOBS = 60

_host_failures: dict[str, int] = {}
_tripped_hosts: set[str] = set()
_http_session: Any | None = None


def reset_circuit_breaker() -> None:
    _host_failures.clear()
    _tripped_hosts.clear()


def _get_session() -> Any:
    """Returns a requests.Session with max_retries=0 so timed-out hosts never hang."""
    global _http_session
    if _http_session is not None:
        return _http_session
    if hasattr(requests, "Session"):
        session = requests.Session()
        if HTTPAdapter is not None:
            adapter = HTTPAdapter(max_retries=0)
            session.mount("http://", adapter)
            session.mount("https://", adapter)
        _http_session = session
        return session
    return requests


def _http_get(url: str, *, params: dict[str, Any] | None = None, timeout: Any = RSS_TIMEOUT) -> Any:
    client = _get_session()
    return client.get(url, params=params, headers=HEADERS, timeout=timeout) if params is not None else client.get(url, headers=HEADERS, timeout=timeout)


def _http_post(url: str, *, json_body: dict[str, Any], timeout: Any = API_TIMEOUT) -> Any:
    client = _get_session()
    return client.post(url, json=json_body, headers=HEADERS, timeout=timeout)


def _is_timeout_or_connection_error(exc: Exception) -> bool:
    if isinstance(exc, (TimeoutError, ConnectionError)):
        return True
    exc_mod = getattr(requests, "exceptions", None)
    if exc_mod is not None:
        timeout_cls = getattr(exc_mod, "Timeout", None)
        conn_cls = getattr(exc_mod, "ConnectionError", None)
        types_to_check = tuple(t for t in (timeout_cls, conn_cls) if isinstance(t, type))
        if types_to_check and isinstance(exc, types_to_check):
            return True
    return False

# Every accepted job MUST match at least one of these terms inside the JOB TITLE itself.
REQUIRED_TITLE_TERMS = (
    "electrician", "electrical", "driller", "drilling", "rig", "rigs",
    "oil", "gas", "oilfield", "offshore", "onshore", "petrol", "petroleum",
    "petrochemical", "turbine", "compressor", "instrumentation", "scada",
    "plc", "hse", "ehs", "mechanic", "mechanical", "technician",
    "toolpusher", "roustabout", "roughneck", "derrickman", "mud engineer",
    "subsea", "pipeline", "refinery", "wellhead", "wireline", "slickline",
    "workover", "atex", "iecex", "iwcf", "h2s", "bosiet", "lng", "fpso",
    "jack-up", "jackup", "crane operator", "welder", "pipefitter", "ndt",
    "top drive", "scr", "vfd", "camp boss", "rig medic", "maintenance",
    "production operator", "process engineer", "reservoir engineer",
    # French equivalents for Algerian job boards (Optioncarriere.dz)
    "electricien", "électricien", "electrique", "électrique",
    "mecanicien", "mécanicien", "forage", "foreur", "petrole", "pétrole",
    "pétrolier", "gaz", "automatisme", "instrumentiste", "soudeur",
    "superviseur hse", "ingénieur hse", "ingenieur hse",
)

# Core Oil & Gas / Drilling domain keywords (used for honest scoring & context checks).
CORE_OIL_GAS_TERMS = (
    "oil", "gas", "oilfield", "oil & gas", "oil and gas", "drilling", "driller",
    "rig", "rigs", "offshore", "onshore", "petrol", "petroleum", "petrochemical",
    "wellhead", "subsea", "pipeline", "refinery", "lng", "fpso", "jack-up",
    "jackup", "wireline", "slickline", "workover", "completions", "reservoir",
    "hydrocarbon", "toolpusher", "roustabout", "roughneck", "derrickman",
    "mud engineer", "well control", "top drive", "drawworks", "mud pump",
    "atex", "iecex", "h2s", "iwcf", "bosiet", "foet", "huet", "scr", "vfd",
    "ross hill", "upstream", "midstream", "downstream",
    "forage", "foreur", "petrole", "pétrole", "pétrolier", "gaz", "hydrocarbures",
)

MAJOR_OPERATORS = (
    "enafor", "entp", "ensp", "engcb", "sonatrach", "adnoc", "aramco",
    "saudi aramco", "arabian drilling", "ades", "slb", "schlumberger",
    "halliburton", "nabors", "kca deutag", "baker hughes", "weatherford",
    "transocean", "valaris", "saipem", "technip", "totalenergies",
    "chevron", "exxonmobil", "shell", "eni", "bp", "petrofac", "wood group",
    "aker solutions", "subsea 7", "mcdermott", "noble drilling", "seadrill",
)

SPECIALIZED_ROLE_TERMS = (
    "electrician", "electrical", "mechanic", "mechanical", "turbine",
    "compressor", "instrumentation", "scada", "plc", "hse", "ehs",
    "atex", "technician", "maintenance", "welder", "pipefitter", "ndt",
    "crane operator", "production operator", "process engineer",
)

# Strictly rejected if ANY of these appear in the JOB TITLE.
EXCLUDED_TITLE_TERMS = (
    "software", "developer", "frontend", "front-end", "front end",
    "backend", "back-end", "back end", "full stack", "fullstack", "full-stack",
    "release engineer", "devops", "sre", "site reliability",
    "developer platform", "platform engineer", "cloud engineer",
    "intern", "internship", "intrernship", "graduate program", "apprentice",
    "quantum", "cryogenic", "robotics", "robotic", "perception",
    "product manager", "product owner", "scrum master", "agile coach",
    "sales", "marketing", "go-to-market", "gtm", "account executive",
    "business development", "chief of staff", "copywriter", "content writer",
    "social media", "graphic designer", "ui designer", "ux designer",
    "web designer", "data scientist", "data engineer", "machine learning",
    "ai engineer", "cybersecurity", "blockchain", "web3", "cryptocurrency",
    "helpdesk", "it support", "customer success", "customer support",
    "accountant", "bookkeeper", "auditor", "payroll", "tax", "finance manager",
    "legal", "attorney", "lawyer", "recruiter", "talent acquisition",
    "nurse", "doctor", "physician", "dentist", "pharmacist",
    "teacher", "tutor", "professor", "real estate", "retail", "chef",
    "waiter", "cashier", "ios", "android", "react", "vue", "angular",
    "python", "java", "golang", "rust", "typescript", "javascript", "qa engineer",
)


# Non-job news outlets & wire services (checked against company, RSS source, and URL).
EXCLUDED_NEWS_SOURCES = (
    "boe report", "boereport", "oilprice", "oil price", "reuters", "bloomberg",
    "cnbc", "forbes", "yahoo finance", "marketwatch", "seeking alpha",
    "motley fool", "investing.com", "business wire", "pr newswire",
    "globenewswire", "accesswire", "upstream online", "energy voice",
    "world oil", "offshore magazine", "offshore engineer", "oil & gas journal",
    "oil and gas journal", "hart energy", "natural gas intelligence",
    "s&p global", "rigzone news", "energynow", "financial times", "wsj",
    "wall street journal", "bnn bloomberg", "associated press", "benzinga",
    "tipranks", "tradingview", "zacks", "streetinsider", "nasdaq", "barron's",
    "barrons", "economist", "bbc news", "cnn", "cbc news", "msn",
)

EXCLUDED_NEWS_DOMAINS = (
    "boereport.com", "oilprice.com", "reuters.com", "bloomberg.com",
    "cnbc.com", "forbes.com", "finance.yahoo.com", "marketwatch.com",
    "seekingalpha.com", "fool.com", "investing.com", "businesswire.com",
    "prnewswire.com", "globenewswire.com", "accesswire.com",
    "upstreamonline.com", "energyvoice.com", "worldoil.com",
    "offshore-mag.com", "offshore-engineer.com", "ogj.com", "hartenergy.com",
    "naturalgasintel.com", "rigzone.com/news", "energynow.com", "wsj.com",
    "ft.com", "benzinga.com", "tipranks.com", "tradingview.com", "zacks.com",
    "bbc.com", "cnn.com", "cbc.ca",
)

# Strictly rejected news/press-release headline phrases inside the JOB TITLE.
EXCLUDED_NEWS_TITLE_TERMS = (
    "names new", "name new", "named new", "announces", "announced", "announcement",
    "appoints", "appointed", "appointment", "reports", "reported", "reporting",
    "earnings", "revenue", "profit", "profits", "dividend", "stock", "stocks",
    "share price", "shares", "oil price", "gas price", "prices", "price",
    "crude", "brent", "wti", "forecast", "outlook", "merger", "acquisition",
    "acquires", "acquired", "contract award", "awarded contract",
    "secures contract", "wins contract", "drilling results", "rig count",
    "q1", "q2", "q3", "q4", "guidance", "eps", "ipo", "opec", "tariff",
    "sanctions", "press release", "breaking", "podcast", "webinar",
    "conference", "summit", "opinion", "editorial", "retires", "resigns",
    "steps down", "layoff", "layoffs", "laid off", "explosion", "lawsuit",
    "settlement", "boe report", "market update", "weekly report",
)


def _compile_terms(terms: tuple[str, ...]) -> list[re.Pattern[str]]:
    patterns: list[re.Pattern[str]] = []
    for term in terms:
        escaped = re.escape(term).replace(r"\ ", r"[\s-]+")
        patterns.append(re.compile(rf"(?<![a-z0-9]){escaped}(?![a-z0-9])", re.I))
    return patterns


REQUIRED_TITLE_PATTERNS = _compile_terms(REQUIRED_TITLE_TERMS)
CORE_OIL_GAS_PATTERNS = _compile_terms(CORE_OIL_GAS_TERMS)
OPERATOR_PATTERNS = _compile_terms(MAJOR_OPERATORS)
SPECIALIZED_ROLE_PATTERNS = _compile_terms(SPECIALIZED_ROLE_TERMS)
EXCLUDED_TITLE_PATTERNS = _compile_terms(EXCLUDED_TITLE_TERMS)
EXCLUDED_NEWS_TITLE_PATTERNS = _compile_terms(EXCLUDED_NEWS_TITLE_TERMS)

# Honest tag extraction: STRICTLY exact domain terms — NO generic "platform",
# "automation", "safety", or "field" words that falsely trigger on software jobs!
TAG_PATTERNS: list[tuple[str, re.Pattern[str]]] = [
    ("SCR / VFD", re.compile(r"(?<![a-z0-9])(scr|vfd|variable[\s-]+frequency[\s-]+drive|ross[\s-]+hill)(?![a-z0-9])", re.I)),
    ("ATEX", re.compile(r"(?<![a-z0-9])(atex|iecex)(?![a-z0-9])", re.I)),
    ("H2S", re.compile(r"(?<![a-z0-9])(h2s|hydrogen[\s-]+sulfide)(?![a-z0-9])", re.I)),
    ("IWCF", re.compile(r"(?<![a-z0-9])(iwcf|well[\s-]+control)(?![a-z0-9])", re.I)),
    ("BOSIET", re.compile(r"(?<![a-z0-9])(bosiet|huet|foet)(?![a-z0-9])", re.I)),
    ("NEBOSH", re.compile(r"(?<![a-z0-9])nebosh(?![a-z0-9])", re.I)),
    ("PLC / SCADA", re.compile(r"(?<![a-z0-9])(plc|scada|dcs)(?![a-z0-9])", re.I)),
    ("Offshore", re.compile(r"(?<![a-z0-9])(offshore|jack[\s-]*up|semi[\s-]*submersible|fpso|subsea)(?![a-z0-9])", re.I)),
    ("Onshore", re.compile(r"(?<![a-z0-9])(onshore|land[\s-]+rig)(?![a-z0-9])", re.I)),
    ("HSE", re.compile(r"(?<![a-z0-9])(hse|ehs)(?![a-z0-9])", re.I)),
    ("Drilling", re.compile(r"(?<![a-z0-9])(drilling|driller|toolpusher|roughneck|roustabout|derrickman|workover|wellhead)(?![a-z0-9])", re.I)),
    ("Wireline", re.compile(r"(?<![a-z0-9])(wireline|slickline)(?![a-z0-9])", re.I)),
    ("Electrical", re.compile(r"(?<![a-z0-9])(electrician|electrical|switchgear|high[\s-]+voltage)(?![a-z0-9])", re.I)),
    ("Mechanical", re.compile(r"(?<![a-z0-9])(mechanic|mechanical|diesel|hydraulic|hydraulics|compressor|turbine)(?![a-z0-9])", re.I)),
    ("Maintenance", re.compile(r"(?<![a-z0-9])(maintenance|commissioning)(?![a-z0-9])", re.I)),
    ("Oil & Gas", re.compile(r"(?<![a-z0-9])(oil[\s-]*(?:&|and)[\s-]*gas|oilfield|petroleum|petrochemical|refinery|pipeline|lng)(?![a-z0-9])", re.I)),
]

HEADERS = {
    "User-Agent": USER_AGENT,
    "Accept": "application/json, application/xml, text/xml, application/rss+xml;q=0.9, */*;q=0.8",
}


def utc_now_iso() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def strip_html(raw: str | None) -> str:
    if not raw:
        return ""
    # Unescape first so double-encoded HTML tags (&lt;div&gt;) are stripped cleanly.
    text = html.unescape(raw)
    text = re.sub(r"<(script|style)[^>]*>.*?</\1>", " ", text, flags=re.S | re.I)
    text = re.sub(r"<br\s*/?>", " ", text, flags=re.I)
    text = re.sub(r"<[^>]+>", " ", text)
    text = html.unescape(text)
    text = re.sub(r"\s+", " ", text).strip()
    return text


def shorten(text: str, limit: int = 230) -> str:
    if len(text) <= limit:
        return text
    cut = text[:limit].rsplit(" ", 1)[0]
    return cut.rstrip(" ,.;:-") + "…"


def make_job_id(source: str, company: str, title: str, url: str) -> str:
    key = f"{source}|{company}|{title}|{url}".lower().strip()
    digest = hashlib.sha1(key.encode("utf-8")).hexdigest()[:12]
    return f"live_{digest}"


def extract_honest_tags(text: str) -> list[str]:
    tags: list[str] = []
    for label, pattern in TAG_PATTERNS:
        if pattern.search(text):
            tags.append(label)
        if len(tags) >= 5:
            break
    return tags


def detect_rotation(text: str) -> str:
    match = re.search(r"(?<![a-z0-9])(\d{2}\s*[/x×]\s*\d{2})(?![a-z0-9])", text, flags=re.I)
    if match:
        return re.sub(r"\s+", "", match.group(1)).replace("x", "/").replace("×", "/")
    if re.search(r"\b(rotational|rotation|hitch)\b", text, re.I):
        return "Rotational"
    if re.search(r"\boffshore\b", text, re.I):
        return "Offshore Shift"
    return "Full-Time"


def detect_region(location: str, description: str) -> str:
    blob = f"{location} {description}".lower()
    if any(k in blob for k in ("algeria", "algérie", "hassi messaoud", "hassi r'mel", "ouargla", "in amenas", "adrar", "sonatrach", "enafor", "entp", "ensp", "engcb")):
        return "Algeria"
    if any(k in blob for k in ("uae", "abu dhabi", "dubai", "saudi", "ksa", "dammam", "dhahran", "riyadh", "qatar", "doha", "oman", "muscat", "kuwait", "bahrain", "middle east", "gulf")):
        return "Gulf"
    return "Worldwide"


def is_news_article(
    title: str,
    company: str,
    apply_url: str,
    raw_source_text: str = "",
) -> bool:
    """Returns True if the entry looks like a news headline, press release, or financial article."""
    url_lower = (apply_url or "").lower()
    if any(domain in url_lower for domain in EXCLUDED_NEWS_DOMAINS):
        return True

    source_blob = f"{company} {raw_source_text}".lower()
    if any(outlet in source_blob for outlet in EXCLUDED_NEWS_SOURCES):
        return True

    if any(p.search(title) for p in EXCLUDED_NEWS_TITLE_PATTERNS):
        return True

    return False


def evaluate_job(
    title: str,
    company: str,
    description: str,
    trusted_oil_gas_source: bool = False,
    apply_url: str = "",
    raw_source_text: str = "",
) -> tuple[bool, int, list[str]]:
    """
    Strictly validates that:
      0. The entry is NOT a news article, press release, or financial headline.
      1. The job title does NOT contain any excluded software/IT/non-field terms.
      2. The job title ITSELF contains a real Oil & Gas / Drilling / Electrical /
         Maintenance role keyword.
      3. For general/web RSS results (not dedicated O&G job feeds), the job must
         also show Oil & Gas domain context in title, company, or description.
    Computes tags and match_score honestly from actual matches only.
    """
    # 0. Hard news / press-release rejection
    if is_news_article(title=title, company=company, apply_url=apply_url, raw_source_text=raw_source_text):
        return False, 0, []

    # 1. Hard title-level exclusion check
    if any(p.search(title) for p in EXCLUDED_TITLE_PATTERNS):
        return False, 0, []

    # 2. Hard title-level inclusion check
    if not any(p.search(title) for p in REQUIRED_TITLE_PATTERNS):
        return False, 0, []

    header = f"{title} {company}".strip()
    full_text = f"{header} {description}".strip()

    has_core_in_title = any(p.search(title) for p in CORE_OIL_GAS_PATTERNS)
    has_core_anywhere = any(p.search(full_text) for p in CORE_OIL_GAS_PATTERNS)
    has_operator = any(p.search(header) for p in OPERATOR_PATTERNS)
    has_specialized_role = any(p.search(title) for p in SPECIALIZED_ROLE_PATTERNS)

    # 3. Require genuine Oil & Gas context for non-dedicated feeds
    if not trusted_oil_gas_source and not (has_core_anywhere or has_operator):
        return False, 0, []

    tags = extract_honest_tags(full_text)

    # Honest match score (55..94) based strictly on real keyword matches
    score = 55
    if has_core_in_title:
        score += 12
    elif has_core_anywhere:
        score += 6
    if has_operator:
        score += 8
    if has_specialized_role:
        score += 8
    score += min(len(tags) * 3, 12)
    score = max(55, min(score, 94))

    return True, score, tags


def build_tailored_bullets(title: str, company: str, tags: list[str], rotation: str) -> list[str]:
    focus_phrase = (
        f"covering {', '.join(tags[:4])}"
        if tags
        else "supporting safe field operations and technical execution"
    )
    return [
        f"Direct experience aligned with the {title} role at {company} {focus_phrase}.",
        "Proven commitment to workplace safety, Permit-to-Work (PTW), and LOTO procedures.",
        f"Dependable shift execution, diagnostics, and clear handover reporting ({rotation}).",
        "Strong collaboration with multinational operations, engineering, and maintenance crews.",
    ]


def build_cover_letter(title: str, company: str, location: str, rotation: str, tags: list[str]) -> str:
    skills_line = (
        f"My hands-on experience aligns with your requirements in {', '.join(tags[:4])}."
        if tags
        else "My hands-on field background aligns well with the operational demands of this role."
    )
    return (
        f"Dear Hiring Team at {company},\n\n"
        f"I am applying for the {title} position ({location} | {rotation}). "
        f"{skills_line}\n\n"
        "Throughout my career, I have prioritized safe execution, reliable troubleshooting, "
        "and clear shift handovers to support operational continuity and crew safety.\n\n"
        f"I would welcome the opportunity to discuss how my background can contribute to {company}. "
        "Thank you for your consideration.\n\n"
        "Best regards,\nOilShift Candidate"
    )


def normalize_job(
    *,
    title: str,
    company: str,
    location: str,
    description: str,
    source: str,
    apply_url: str,
    salary_range: str = "",
    published_at: str = "",
    trusted_oil_gas_source: bool = False,
    raw_source_text: str = "",
) -> dict[str, Any] | None:
    clean_title = strip_html(title)
    clean_company = strip_html(company) or "Oil & Gas Operator"
    clean_location = strip_html(location) or "Worldwide"
    clean_desc = strip_html(description)
    clean_url = (apply_url or "").strip()

    if not clean_title or not clean_url.startswith(("http://", "https://")):
        return None

    accepted, score, tags = evaluate_job(
        title=clean_title,
        company=clean_company,
        description=clean_desc,
        trusted_oil_gas_source=trusted_oil_gas_source,
        apply_url=clean_url,
        raw_source_text=raw_source_text,
    )
    if not accepted:
        return None

    combined = f"{clean_title} {clean_company} {clean_location} {clean_desc}"
    rotation = detect_rotation(combined)
    region = detect_region(clean_location, clean_desc)
    summary = (
        shorten(clean_desc, 230)
        if clean_desc
        else f"{clean_title} role at {clean_company} ({clean_location})."
    )
    salary = strip_html(salary_range) or "Competitive"

    return {
        "id": make_job_id(source, clean_company, clean_title, clean_url),
        "title": clean_title,
        "company": clean_company,
        "location": clean_location,
        "region": region,
        "rotation": rotation,
        "source": source,
        "match_score": score,
        "salary_range": salary,
        "tags": tags,
        "summary": summary,
        "description": shorten(clean_desc, 600),
        "tailored_bullets": build_tailored_bullets(clean_title, clean_company, tags, rotation),
        "cover_letter": build_cover_letter(clean_title, clean_company, clean_location, rotation, tags),
        "apply_url": clean_url,
        "published_at": published_at or utc_now_iso(),
    }


def _split_title_company(raw_title: str, fallback_company: str) -> tuple[str, str]:
    title = raw_title.strip()
    company = fallback_company
    if " - " in title:
        left, right = title.rsplit(" - ", 1)
        if left.strip() and right.strip():
            title, company = left.strip(), right.strip()
    elif " at " in title:
        left, right = title.rsplit(" at ", 1)
        if left.strip() and right.strip():
            title, company = left.strip(), right.strip()
    elif " | " in title:
        left, right = title.split(" | ", 1)
        if left.strip() and right.strip():
            title, company = left.strip(), right.strip()
    return title, company


def fetch_rss_feed(
    feed_name: str,
    feed_url: str,
    *,
    default_location: str = "Worldwide",
    trusted_oil_gas_source: bool = False,
    timeout: Any = RSS_TIMEOUT,
) -> list[dict[str, Any]]:
    host = urlparse(feed_url).netloc.lower()
    if host and host in _tripped_hosts:
        return []

    results: list[dict[str, Any]] = []
    try:
        resp = _http_get(feed_url, timeout=timeout)
        resp.raise_for_status()
        root = ET.fromstring(resp.content)
        if host:
            _host_failures[host] = 0
        for item in root.findall(".//item"):
            raw_title = (item.findtext("title") or "").strip()
            link = (item.findtext("link") or "").strip()
            desc = (item.findtext("description") or "").strip()
            pub_date = (item.findtext("pubDate") or "").strip()
            source_elem = item.find("source")
            source_text = source_elem.text.strip() if (source_elem is not None and source_elem.text) else ""

            title, company = _split_title_company(raw_title, source_text or feed_name)
            job = normalize_job(
                title=title,
                company=company,
                location=default_location,
                description=desc,
                source=feed_name,
                apply_url=link,
                published_at=pub_date,
                trusted_oil_gas_source=trusted_oil_gas_source,
                raw_source_text=source_text,
            )
            if job:
                results.append(job)
    except Exception as exc:
        if host and _is_timeout_or_connection_error(exc):
            failures = _host_failures.get(host, 0) + 1
            _host_failures[host] = failures
            if failures >= CIRCUIT_BREAKER_THRESHOLD:
                _tripped_hosts.add(host)
                print(
                    f"[warn] Host '{host}' failed {failures} times in a row (timeout/connection) — skipping remaining feeds for this host.",
                    file=sys.stderr,
                )
                return results
        print(f"[warn] RSS feed '{feed_name}' ({feed_url}) failed: {exc}", file=sys.stderr)
    return results


def fetch_careerjet_oil_gas() -> list[dict[str, Any]]:
    """Careerjet public RSS search endpoints covering all major Oil & Gas / Drilling trades."""
    queries: list[tuple[str, str, str]] = [
        ("rig electrician", "", "Worldwide"),
        ("chief electrician offshore", "", "Worldwide"),
        ("oil gas electrical engineer", "", "Worldwide"),
        ("oil gas PLC SCADA instrumentation", "", "Worldwide"),
        ("oil gas driller toolpusher", "", "Worldwide"),
        ("drilling rig mechanic", "", "Worldwide"),
        ("oil gas hydraulic diesel mechanic", "", "Worldwide"),
        ("offshore HSE officer", "", "Worldwide"),
        ("production operator oil gas", "", "Worldwide"),
        ("wellhead technician oil gas", "", "Worldwide"),
        ("wireline slickline operator", "", "Worldwide"),
        ("mud engineer drilling", "", "Worldwide"),
        ("oil gas crane operator", "", "Worldwide"),
        ("ADNOC drilling", "UAE", "Abu Dhabi, UAE"),
        ("arabian drilling", "Saudi Arabia", "Saudi Arabia"),
        ("oil gas drilling", "Qatar", "Qatar"),
        ("oil gas drilling", "Oman", "Oman"),
        ("oil gas sonatrach enafor", "Algeria", "Algeria"),
    ]
    results: list[dict[str, Any]] = []
    for query, loc, label in queries:
        url = f"https://www.careerjet.com/rss?s={quote_plus(query)}&l={quote_plus(loc)}"
        results.extend(
            fetch_rss_feed(
                feed_name="Careerjet",
                feed_url=url,
                default_location=label,
                trusted_oil_gas_source=False,
            )
        )
    return results


def fetch_google_oil_gas_jobs_rss() -> list[dict[str, Any]]:
    """Google RSS search targeting reputable Oil & Gas job boards across all rig trades (anti-news filtered)."""
    queries: list[tuple[str, str, str]] = [
        # Existing reputable job board sources
        ('site:rigzone.com/oil/jobs (electrician OR electrical OR driller OR mechanic OR HSE OR offshore)', "Worldwide", "OilGasJobsRSS"),
        ('site:energyjobline.com/job (drilling OR rig OR offshore OR electrician OR mechanic OR HSE OR production)', "Worldwide", "OilGasJobsRSS"),
        ('site:oilandgasjobsearch.com/jobs (electrician OR driller OR mechanic OR offshore OR subsea OR HSE)', "Worldwide", "OilGasJobsRSS"),
        ('site:careers.slb.com (drilling OR electrician OR mechanic OR field OR wireline OR HSE)', "Worldwide", "OilGasJobsRSS"),
        ('site:jobs.halliburton.com (drilling OR wellhead OR wireline OR mechanic OR electrician OR HSE)', "Worldwide", "OilGasJobsRSS"),
        # LinkedIn Jobs trade-specific queries (all rig disciplines)
        ('site:linkedin.com/jobs ("Rig Electrician" OR "Chief Electrician" OR "Electrical Supervisor" OR "E&I" OR "SCR" OR "Instrumentation") ("Oil" OR "Gas" OR "Drilling" OR "Offshore")', "Worldwide", "LinkedInJobsRSS"),
        ('site:linkedin.com/jobs ("Driller" OR "Toolpusher" OR "Assistant Driller" OR "Roustabout" OR "Roughneck" OR "Mud Engineer") ("Oil" OR "Gas" OR "Drilling" OR "Offshore")', "Worldwide", "LinkedInJobsRSS"),
        ('site:linkedin.com/jobs ("Rig Mechanic" OR "Chief Mechanic" OR "Mechanical Supervisor" OR "Turbine" OR "Compressor") ("Oil" OR "Gas" OR "Drilling" OR "Offshore")', "Worldwide", "LinkedInJobsRSS"),
        ('site:linkedin.com/jobs ("HSE" OR "Safety Officer" OR "Safety Supervisor") ("Oil" OR "Gas" OR "Drilling" OR "Offshore" OR "Rig")', "Worldwide", "LinkedInJobsRSS"),
        # Algeria & MENA focus
        ('("Oil" OR "Gas" OR "Drilling" OR "ENAFOR" OR "Sonatrach" OR "SLB" OR "Halliburton" OR "ADNOC" OR "Aramco") ("Hassi Messaoud" OR "Algeria" OR "MENA" OR "Middle East") ("Electrician" OR "Mechanic" OR "Driller" OR "HSE" OR "Engineer" OR "Technician")', "Algeria / MENA", "OilGasJobsRSS"),
    ]
    results: list[dict[str, Any]] = []
    for query, default_loc, feed_label in queries:
        url = f"https://news.google.com/rss/search?q={quote_plus(query)}&hl=en&gl=US&ceid=US:en"
        results.extend(
            fetch_rss_feed(
                feed_name=feed_label,
                feed_url=url,
                default_location=default_loc,
                trusted_oil_gas_source=False,
            )
        )
    return results


def fetch_optioncarriere_algeria() -> list[dict[str, Any]]:
    """
    Optioncarriere Algeria (optioncarriere.dz) RSS search for Oil & Gas, Drilling,
    Electrical, Mechanical, and HSE roles in Algeria. Uses a short timeout and safe
    per-query error handling so blocked or slow responses never break the fetcher.
    """
    queries: list[tuple[str, str, str]] = [
        ("oil gas drilling", "Algeria", "Algeria"),
        ("forage petrole", "Hassi Messaoud", "Hassi Messaoud, Algeria"),
        ("electricien forage", "Algeria", "Algeria"),
        ("mecanicien petrole", "Algeria", "Algeria"),
        ("HSE petrole", "Algeria", "Algeria"),
    ]
    results: list[dict[str, Any]] = []
    for query, loc, label in queries:
        url = f"https://www.optioncarriere.dz/rss?s={quote_plus(query)}&l={quote_plus(loc)}"
        results.extend(
            fetch_rss_feed(
                feed_name="Optioncarriere DZ",
                feed_url=url,
                default_location=label,
                trusted_oil_gas_source=False,
                timeout=RSS_TIMEOUT,
            )
        )
    return results


def fetch_adzuna_optional() -> list[dict[str, Any]]:
    """Optional free Adzuna API — runs only if ADZUNA_APP_ID & ADZUNA_APP_KEY env vars are set."""
    app_id = os.environ.get("ADZUNA_APP_ID", "").strip()
    app_key = os.environ.get("ADZUNA_APP_KEY", "").strip()
    if not app_id or not app_key:
        return []

    results: list[dict[str, Any]] = []
    countries = [("gb", "UK / Offshore"), ("us", "USA")]
    keywords = ["rig electrician", "offshore drilling", "oil and gas maintenance"]
    for country, default_loc in countries:
        for kw in keywords:
            try:
                resp = _http_get(
                    f"https://api.adzuna.com/v1/api/jobs/{country}/search/1",
                    params={
                        "app_id": app_id,
                        "app_key": app_key,
                        "results_per_page": 20,
                        "what": kw,
                        "content-type": "application/json",
                    },
                    timeout=API_TIMEOUT,
                )
                resp.raise_for_status()
                payload = resp.json()
                for item in payload.get("results", []):
                    company = (item.get("company") or {}).get("display_name", "Oil & Gas Operator")
                    location = (item.get("location") or {}).get("display_name", default_loc)
                    sal_min = item.get("salary_min")
                    sal_max = item.get("salary_max")
                    salary_str = f"{int(sal_min)}–{int(sal_max)}" if sal_min and sal_max else ""
                    job = normalize_job(
                        title=item.get("title", ""),
                        company=company,
                        location=location,
                        description=item.get("description", ""),
                        source="Adzuna",
                        apply_url=item.get("redirect_url", ""),
                        salary_range=salary_str,
                        published_at=item.get("created", ""),
                        trusted_oil_gas_source=False,
                    )
                    if job:
                        results.append(job)
            except Exception as exc:
                print(f"[warn] Adzuna ({country}/{kw}) failed: {exc}", file=sys.stderr)
    return results


def fetch_jooble_optional() -> list[dict[str, Any]]:
    """Optional free Jooble API — runs only if JOOBLE_API_KEY env var is set."""
    api_key = os.environ.get("JOOBLE_API_KEY", "").strip()
    if not api_key:
        print("[info] Jooble skipped (JOOBLE_API_KEY not set)")
        return []

    results: list[dict[str, Any]] = []
    queries = [
        ("rig electrician", "Middle East"),
        ("oil gas driller", ""),
        ("offshore HSE officer", ""),
        ("drilling mechanic", ""),
    ]
    raw_total = 0
    for kw, loc in queries:
        try:
            resp = _http_post(
                f"https://jooble.org/api/{api_key}",
                json_body={"keywords": kw, "location": loc},
                timeout=API_TIMEOUT,
            )
            resp.raise_for_status()
            payload = resp.json()
            items = payload.get("jobs") or []
            raw_total += len(items)
            for item in items:
                job = normalize_job(
                    title=item.get("title", ""),
                    company=item.get("company", "Oil & Gas Operator"),
                    location=item.get("location", loc or "Worldwide"),
                    description=item.get("snippet", ""),
                    source="Jooble",
                    apply_url=item.get("link", ""),
                    salary_range=item.get("salary", ""),
                    published_at=item.get("updated", ""),
                    trusted_oil_gas_source=False,
                )
                if job:
                    results.append(job)
        except Exception as exc:
            print(f"[warn] Jooble ({kw}) failed: {exc}", file=sys.stderr)
    print(f"[info] Jooble returned {raw_total} raw items -> {len(results)} verified jobs")
    return results


def deduplicate_and_rank(jobs: list[dict[str, Any]]) -> list[dict[str, Any]]:
    seen_keys: set[str] = set()
    unique: list[dict[str, Any]] = []
    for job in jobs:
        url_key = job["apply_url"].split("?")[0].lower().rstrip("/")
        title_key = f"{job['company'].lower()}|{job['title'].lower()}"
        if url_key in seen_keys or title_key in seen_keys:
            continue
        seen_keys.add(url_key)
        seen_keys.add(title_key)
        unique.append(job)
    unique.sort(key=lambda j: j.get("match_score", 0), reverse=True)
    return unique[:MAX_JOBS]


def load_previous_valid_jobs() -> list[dict[str, Any]]:
    """Loads previous jobs.json and re-validates every entry under the strict filter."""
    if not OUTPUT_PATH.exists():
        return []
    valid: list[dict[str, Any]] = []
    try:
        data = json.loads(OUTPUT_PATH.read_text(encoding="utf-8"))
        for raw in data.get("jobs", []):
            if not isinstance(raw, dict):
                continue
            rechecked = normalize_job(
                title=str(raw.get("title", "")),
                company=str(raw.get("company", "")),
                location=str(raw.get("location", "")),
                description=str(raw.get("description") or raw.get("summary") or ""),
                source=str(raw.get("source", "OilGasRSS")),
                apply_url=str(raw.get("apply_url", "")),
                salary_range=str(raw.get("salary_range", "")),
                published_at=str(raw.get("published_at", "")),
                trusted_oil_gas_source=False,
            )
            if rechecked:
                valid.append(rechecked)
    except Exception as exc:
        print(f"[warn] Could not read previous {OUTPUT_PATH}: {exc}", file=sys.stderr)
    return valid


def write_json_atomic(payload: dict[str, Any]) -> None:
    OUTPUT_PATH.parent.mkdir(parents=True, exist_ok=True)
    fd, tmp_name = tempfile.mkstemp(dir=str(OUTPUT_PATH.parent), suffix=".tmp")
    try:
        with os.fdopen(fd, "w", encoding="utf-8") as tmp_file:
            json.dump(payload, tmp_file, ensure_ascii=False, indent=2)
            tmp_file.write("\n")
        os.replace(tmp_name, OUTPUT_PATH)
    except Exception:
        if os.path.exists(tmp_name):
            os.unlink(tmp_name)
        raise


def main() -> int:
    reset_circuit_breaker()

    careerjet_jobs = fetch_careerjet_oil_gas()
    rigzone_jobs = fetch_rss_feed(
        feed_name="Rigzone",
        feed_url="https://www.rigzone.com/jobs/rss/",
        default_location="Middle East / Global",
        trusted_oil_gas_source=True,
    )
    energyjobline_jobs = fetch_rss_feed(
        feed_name="EnergyJobline",
        feed_url="https://www.energyjobline.com/jobs/rss/",
        default_location="Global Energy",
        trusted_oil_gas_source=True,
    )
    google_jobs = fetch_google_oil_gas_jobs_rss()
    optioncarriere_jobs = fetch_optioncarriere_algeria()
    adzuna_jobs = fetch_adzuna_optional()
    jooble_jobs = fetch_jooble_optional()

    print(
        "[info] Source counts — "
        f"Careerjet: {len(careerjet_jobs)} | "
        f"Rigzone: {len(rigzone_jobs)} | "
        f"EnergyJobline: {len(energyjobline_jobs)} | "
        f"Google RSS: {len(google_jobs)} | "
        f"Optioncarriere DZ: {len(optioncarriere_jobs)} | "
        f"Adzuna: {len(adzuna_jobs)} | "
        f"Jooble: {len(jooble_jobs)}"
    )

    collected: list[dict[str, Any]] = []
    collected.extend(careerjet_jobs)
    collected.extend(rigzone_jobs)
    collected.extend(energyjobline_jobs)
    collected.extend(google_jobs)
    collected.extend(optioncarriere_jobs)
    collected.extend(adzuna_jobs)
    collected.extend(jooble_jobs)

    jobs = deduplicate_and_rank(collected)
    if not jobs:
        previous_valid = load_previous_valid_jobs()
        if previous_valid:
            print(
                f"[info] Live feeds returned 0 valid jobs; preserving {len(previous_valid)} verified previous jobs."
            )
            write_json_atomic(
                {
                    "updated_at": utc_now_iso(),
                    "source": "github-actions",
                    "count": len(previous_valid),
                    "jobs": previous_valid,
                }
            )
            return 0
        print("[warn] No valid Oil & Gas jobs retrieved from live feeds.")
        write_json_atomic(
            {
                "updated_at": utc_now_iso(),
                "source": "github-actions",
                "count": 0,
                "jobs": [],
            }
        )
        return 0

    payload = {
        "updated_at": utc_now_iso(),
        "source": "github-actions",
        "count": len(jobs),
        "jobs": jobs,
    }
    write_json_atomic(payload)
    print(f"[ok] Saved {len(jobs)} verified Oil & Gas jobs to {OUTPUT_PATH}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
