#!/usr/bin/env python3
"""
Fetches genuine Oil & Gas, Drilling, Offshore, Onshore, Petrochemical, and
Field/Rig Electrical & Maintenance jobs from real Oil & Gas public feeds and
job search RSS sources.

Filters out jobs older than 7 days (MAX_JOB_AGE_DAYS = 7) and generic search
pages, while prioritizing Electrical, E&I, Instrumentation, SCR/VFD, and
PLC/SCADA roles at the top of the 60-job feed.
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

try:
    from requests.adapters import HTTPAdapter
except Exception:  # pragma: no cover - allows minimal stubbing in offline tests
    HTTPAdapter = None  # type: ignore[assignment]

OUTPUT_PATH = Path(__file__).resolve().parent.parent / "data" / "jobs.json"
RSS_TIMEOUT: tuple[int, int] = (5, 6)  # (connect_timeout, read_timeout) seconds
API_TIMEOUT: tuple[int, int] = (5, 10)
CIRCUIT_BREAKER_THRESHOLD = 2
USER_AGENT = "OilShift28x28-JobFetcher/2.1 (+https://github.com/limanebachir/-oilshift-28x28-dz)"
MAX_JOBS = 60
MAX_JOB_AGE_DAYS = 7  # استبعاد أي وظيفة أقدم من أسبوع واحد (7 أيام)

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


def parse_job_datetime(raw: str | None) -> datetime | None:
    """Parses RSS pubDate or ISO-8601 date strings into timezone-aware UTC datetime."""
    if not raw:
        return None
    text = raw.strip()
    if not text:
        return None

    # Try RFC 2822 (RSS pubDate: "Wed, 23 Dec 2026 07:54:42 GMT")
    try:
        dt = parsedate_to_datetime(text)
        if dt.tzinfo is None:
            dt = dt.replace(tzinfo=timezone.utc)
        return dt.astimezone(timezone.utc)
    except Exception:
        pass

    # Try ISO 8601 ("2026-12-23T22:31:40Z" or "2026-12-23")
    try:
        normalized = text.replace("Z", "+00:00")
        dt = datetime.fromisoformat(normalized)
        if dt.tzinfo is None:
            dt = dt.replace(tzinfo=timezone.utc)
        return dt.astimezone(timezone.utc)
    except Exception:
        pass

    return None


def is_within_max_age(published_at: str | None, max_days: int = MAX_JOB_AGE_DAYS) -> bool:
    """
    Returns True if the job was published within the last `max_days` days.
    If no valid date is provided by the feed, allow it (treated as fresh).
    """
    dt = parse_job_datetime(published_at)
    if dt is None:
        return True
    cutoff = datetime.now(timezone.utc) - timedelta(days=max_days)
    return dt >= cutoff


# Priority terms for Electrical / E&I / Instrumentation roles (+25 score bonus)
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

# Generic search / listing pages to reject (e.g., "Search Oil & Gas Jobs", "17,000+ Open Roles")
EXCLUDED_GENERIC_PATTERNS = [
    re.compile(r"\bopen roles\b", re.I),
    re.compile(r"^search\s+oil\s*&\s*gas\s+jobs", re.I),
    re.compile(r"\bjobs?\s+in\s+[a-z\s,]+\(\d[\d,]*\+", re.I),
    re.compile(r"\bskill\s+list\b", re.I),
    re.compile(r"^offshore\s+jobs\s+in\b", re.I),
]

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

EXCLUDED_NEWS_TITLE_TERMS = (
    "names new", "name new", "named new", "announces", "announced", "announcement",
    "appoint
