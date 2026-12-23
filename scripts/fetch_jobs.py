#!/usr/bin/env python3
"""
Fetches real Oil & Gas, drilling, electrical, mechanical, HSE, and industrial
maintenance jobs from free public APIs and RSS feeds, maps them to the exact
schema expected by OilShift's CareerModels.kt (JobMatch), and writes valid JSON
to data/jobs.json.

If external feeds fail temporarily, existing valid jobs in data/jobs.json are
preserved instead of overwriting with an empty or corrupted file.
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

import requests

OUTPUT_PATH = Path(__file__).resolve().parent.parent / "data" / "jobs.json"
REQUEST_TIMEOUT = 15
USER_AGENT = "OilShift28x28-JobFetcher/1.0 (+https://github.com/limanebachir/-oilshift-28x28-dz)"
MAX_JOBS = 60

STRONG_OIL_GAS_TERMS = (
    "oil", "gas", "oilfield", "oil & gas", "oil and gas", "drilling", "rig", "rigs",
    "offshore", "onshore", "petroleum", "petrochemical", "petrochemicals",
    "wellhead", "subsea", "pipeline", "pipelines", "refinery", "refining", "lng",
    "upstream", "midstream", "downstream", "wireline", "slickline", "workover",
    "completions", "reservoir", "hydrocarbon", "hydrocarbons", "fpso",
    "jack-up", "jackup", "semi-submersible", "bop", "mud logging",
    "directional drilling", "mud engineer", "well control",
    "atex", "iecex", "h2s", "iwcf", "bosiet", "foet", "huet",
    "scr", "vfd", "ross hill", "top drive", "drawworks", "mud pump", "mud pumps",
    "toolpusher", "driller", "assistant driller", "roustabout", "roughneck",
    "derrickman", "rig electrician", "chief electrician", "rig mechanic",
    "chief mechanic", "camp boss", "rig medic",
    "enafor", "entp", "ensp", "engcb", "sonatrach", "adnoc", "aramco",
    "saudi aramco", "arabian drilling", "ades", "slb", "schlumberger",
    "halliburton", "nabors", "kca deutag", "baker hughes", "weatherford",
    "transocean", "valaris", "saipem", "technip", "totalenergies",
    "chevron", "exxonmobil", "shell", "eni",
)

FIELD_OPS_OVERRIDE_TERMS = (
    "oilfield", "drilling", "rig", "offshore", "onshore", "wellhead",
    "subsea", "pipeline", "refinery", "petrochemical", "lng", "workover",
    "wireline", "slickline", "mud engineer", "well control", "toolpusher",
    "driller", "roustabout", "roughneck", "derrickman",
)

KEYWORDS_TECHNICAL_TERMS = (
    "electrician", "chief electrician", "electrical", "plc", "scada", "dcs",
    "instrumentation", "maintenance", "mechanic", "hydraulic", "hydraulics",
    "diesel", "turbine", "generator", "high voltage", "switchgear",
    "commissioning", "hse", "ehs", "safety officer", "welder", "pipefitter",
    "ndt", "crane operator", "control engineer", "process engineer",
    "reliability", "loto", "ptw", "permit to work", "nebosh", "iosh",
)

EXCLUDED_TITLE_TERMS = (
    "robotics", "robotic", "frontend", "front-end", "front end",
    "backend", "back-end", "back end", "full stack", "fullstack", "full-stack",
    "web developer", "software developer", "software engineer",
    "mobile developer", "android developer", "ios developer",
    "react", "vue", "angular", "node.js", "python developer", "java developer",
    "devops", "sre", "site reliability", "data scientist", "data engineer",
    "machine learning", "ai engineer", "ux designer", "ui designer",
    "product designer", "product manager", "scrum master", "qa engineer",
    "cybersecurity", "cloud architect", "blockchain", "web3",
    "it support", "helpdesk", "seo",
    "marketing", "sales manager", "account executive", "business development",
    "recruiter", "talent acquisition", "copywriter", "content writer",
    "social media", "graphic designer", "accountant", "bookkeeper",
    "auditor", "payroll", "tax", "legal counsel", "attorney", "lawyer",
    "nurse", "doctor", "physician", "dentist", "pharmacist",
    "teacher", "tutor", "professor", "chef", "waiter", "cashier",
    "retail", "customer support", "customer success", "real estate",
)


def _compile_terms(terms: tuple[str, ...]) -> list[re.Pattern[str]]:
    patterns: list[re.Pattern[str]] = []
    for term in terms:
        escaped = re.escape(term)
        # Allow flexible hyphen/space separators inside multi-word terms
        escaped = escaped.replace(r"\ ", r"[\s-]+")
        patterns.append(re.compile(rf"(?<![a-z0-9]){escaped}(?![a-z0-9])", re.I))
    return patterns


STRONG_OIL_GAS_PATTERNS = _compile_terms(STRONG_OIL_GAS_TERMS)
FIELD_OPS_OVERRIDE_PATTERNS = _compile_terms(FIELD_OPS_OVERRIDE_TERMS)
TECHNICAL_PATTERNS = _compile_terms(KEYWORDS_TECHNICAL_TERMS)
EXCLUDED_TITLE_PATTERNS = _compile_terms(EXCLUDED_TITLE_TERMS)

TAG_PATTERNS: list[tuple[str, str]] = [
    ("SCR / VFD", r"\b(scr|vfd|variable frequency|ross hill|drive system)\b"),
    ("ATEX", r"\b(atex|hazardous area|iecex|zone [012])\b"),
    ("H2S", r"\b(h2s|hydrogen sulfide)\b"),
    ("IWCF", r"\b(iwcf|well control)\b"),
    ("BOSIET", r"\b(bosiet|huet|foet)\b"),
    ("NEBOSH", r"\b(nebosh|iosh)\b"),
    ("PLC / SCADA", r"\b(plc|scada|dcs|siemens|allen[- ]bradley|automation)\b"),
    ("Electrical", r"\b(electrician|electrical|switchgear|high voltage|hv/lv|power plant)\b"),
    ("Mechanical", r"\b(mechanic|mechanical|diesel|turbine|hydraulic|rotating equipment)\b"),
    ("Drilling", r"\b(drilling|driller|rig|toolpusher|workover|wellhead)\b"),
    ("Offshore", r"\b(offshore|jack[- ]up|semi[- ]sub|fpso|platform|subsea)\b"),
    ("Onshore", r"\b(onshore|land rig|desert|field)\b"),
    ("HSE", r"\b(hse|ehs|safety|ptw|permit to work|loto)\b"),
    ("Maintenance", r"\b(maintenance|commissioning|troubleshooting|reliability)\b"),
    ("Wireline", r"\b(wireline|slickline|logging)\b"),
]

HEADERS = {
    "User-Agent": USER_AGENT,
    "Accept": "application/json, application/xml, text/xml;q=0.9, */*;q=0.8",
}


def utc_now_iso() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def strip_html(raw: str | None) -> str:
    if not raw:
        return ""
    text = re.sub(r"<(script|style)[^>]*>.*?</\1>", " ", raw, flags=re.S | re.I)
    text = re.sub(r"<br\s*/?>", "\n", text, flags=re.I)
    text = re.sub(r"</?(p|div|li|ul|ol|h[1-6])[^>]*>", " ", text, flags=re.I)
    text = re.sub(r"<[^>]+>", " ", text)
    text = html.unescape(text)
    text = re.sub(r"\s+", " ", text).strip()
    return text


def shorten(text: str, limit: int = 240) -> str:
    if len(text) <= limit:
        return text
    cut = text[:limit].rsplit(" ", 1)[0]
    return cut.rstrip(" ,.;:-") + "…"


def make_job_id(source: str, company: str, title: str, url: str) -> str:
    key = f"{source}|{company}|{title}|{url}".lower().strip()
    digest = hashlib.sha1(key.encode("utf-8")).hexdigest()[:12]
    return f"live_{digest}"


def _count_matches(patterns: list[re.Pattern[str]], text: str) -> int:
    return sum(1 for pattern in patterns if pattern.search(text))


def compute_relevance(title: str, company: str, description: str) -> tuple[bool, int]:
    header = f"{title} {company}".strip()
    full_text = f"{header} {description}".strip()

    has_excluded_title = any(p.search(title) for p in EXCLUDED_TITLE_PATTERNS)
    has_field_ops_in_title = any(p.search(title) for p in FIELD_OPS_OVERRIDE_PATTERNS)
    if has_excluded_title and not has_field_ops_in_title:
        return False, 0

    strong_header_hits = _count_matches(STRONG_OIL_GAS_PATTERNS, header)
    strong_total_hits = _count_matches(STRONG_OIL_GAS_PATTERNS, full_text)

    # Require at least one strong Oil & Gas / Drilling keyword.
    # If it only appears in the body (not title/company), require >= 2 strong hits
    # so generic companies casually mentioning "gas" or "oil" once are filtered out.
    if strong_header_hits == 0 and strong_total_hits < 2:
        return False, 0

    tech_hits = _count_matches(TECHNICAL_PATTERNS, full_text)
    score = (
        70
        + min(strong_header_hits * 8, 16)
        + min(strong_total_hits * 3, 9)
        + min(tech_hits * 2, 6)
    )
    return True, max(72, min(score, 97))


def extract_tags(text: str) -> list[str]:
    lower = text.lower()
    tags: list[str] = []
    for label, pattern in TAG_PATTERNS:
        if re.search(pattern, lower, flags=re.I):
            tags.append(label)
        if len(tags) >= 5:
            break
    if not tags:
        tags.append("Oil & Gas")
    return tags


def detect_rotation(text: str) -> str:
    match = re.search(r"\b(\d{2}\s*[/x×]\s*\d{2})\b", text, flags=re.I)
    if match:
        return re.sub(r"\s+", "", match.group(1)).replace("x", "/").replace("×", "/")
    lower = text.lower()
    if "rotation" in lower or "rotational" in lower or "hitch" in lower:
        return "Rotational"
    if "offshore" in lower:
        return "Offshore Shift"
    if "remote" in lower:
        return "Remote / Flexible"
    return "Full-Time"


def detect_region(location: str, description: str) -> str:
    blob = f"{location} {description}".lower()
    if any(k in blob for k in ("algeria", "algérie", "hassi messaoud", "hassi r'mel", "ouargla", "in amenas", "sonatrach", "enafor", "entp")):
        return "Algeria"
    if any(k in blob for k in ("uae", "abu dhabi", "dubai", "saudi", "ksa", "dammam", "riyadh", "qatar", "doha", "oman", "muscat", "kuwait", "bahrain", "middle east", "gulf")):
        return "Gulf"
    return "Worldwide"


def build_tailored_bullets(title: str, company: str, tags: list[str], rotation: str) -> list[str]:
    tags_str = ", ".join(tags[:4]) if tags else "Oil & Gas operations & safety"
    return [
        f"Aligned hands-on experience for {title} at {company} covering {tags_str}.",
        "Strong track record maintaining safe Permit-to-Work (PTW), LOTO, and zero-LTI compliance.",
        f"Disciplined shift execution, troubleshooting, and clear handover reporting ({rotation}).",
        "Effective collaboration across multinational field operations, maintenance, and HSE crews.",
    ]


def build_cover_letter(title: str, company: str, location: str, rotation: str, tags: list[str]) -> str:
    tags_str = ", ".join(tags[:4]) if tags else "oilfield operations, maintenance, and safety"
    return (
        f"Dear Hiring Team at {company},\n\n"
        f"I am applying for the {title} opportunity ({location} | {rotation}). "
        f"My hands-on field background aligns closely with your requirements in {tags_str}.\n\n"
        "Throughout my career in Oil & Gas and industrial operations, I have focused on safe "
        "Permit-to-Work execution, dependable troubleshooting, and disciplined shift handovers "
        "to minimize downtime and protect crew safety.\n\n"
        f"I would welcome the opportunity to discuss how my experience can contribute to {company}. "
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
    force_include: bool = False,
) -> dict[str, Any] | None:
    clean_title = strip_html(title)
    clean_company = strip_html(company) or "Oil & Gas Operator"
    clean_location = strip_html(location) or "Worldwide"
    clean_desc = strip_html(description)
    clean_url = (apply_url or "").strip()

    if not clean_title or not clean_url.startswith(("http://", "https://")):
        return None

    combined = f"{clean_title} {clean_company} {clean_location} {clean_desc}"
    is_relevant, score = compute_relevance(clean_title, clean_company, clean_desc)
    if not is_relevant and not force_include:
        return None
    if force_include and any(p.search(clean_title) for p in EXCLUDED_TITLE_PATTERNS):
        if not any(p.search(clean_title) for p in FIELD_OPS_OVERRIDE_PATTERNS):
            return None
    if force_include and score == 0:
        score = 82

    tags = extract_tags(combined)
    rotation = detect_rotation(combined)
    region = detect_region(clean_location, clean_desc)
    summary = shorten(clean_desc, 230) if clean_desc else f"{clean_title} role at {clean_company} ({clean_location})."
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


def fetch_remotive_jobs() -> list[dict[str, Any]]:
    queries = ["oil", "drilling", "offshore", "petroleum", "gas", "electrician"]
    results: list[dict[str, Any]] = []
    for query in queries:
        try:
            resp = requests.get(
                "https://remotive.com/api/remote-jobs",
                params={"search": query, "limit": 25},
                headers=HEADERS,
                timeout=REQUEST_TIMEOUT,
            )
            resp.raise_for_status()
            payload = resp.json()
            for item in payload.get("jobs", []):
                job = normalize_job(
                    title=item.get("title", ""),
                    company=item.get("company_name", ""),
                    location=item.get("candidate_required_location", "Remote / Worldwide"),
                    description=item.get("description", ""),
                    source="Remotive",
                    apply_url=item.get("url", ""),
                    salary_range=item.get("salary", ""),
                    published_at=item.get("publication_date", ""),
                )
                if job:
                    results.append(job)
        except Exception as exc:
            print(f"[warn] Remotive query '{query}' failed: {exc}", file=sys.stderr)
    return results


def fetch_arbeitnow_jobs() -> list[dict[str, Any]]:
    results: list[dict[str, Any]] = []
    for page in (1, 2):
        try:
            resp = requests.get(
                "https://www.arbeitnow.com/api/job-board-api",
                params={"page": page},
                headers=HEADERS,
                timeout=REQUEST_TIMEOUT,
            )
            resp.raise_for_status()
            payload = resp.json()
            for item in payload.get("data", []):
                tags_text = " ".join(item.get("tags") or [])
                job = normalize_job(
                    title=item.get("title", ""),
                    company=item.get("company_name", ""),
                    location=item.get("location", "Europe / International"),
                    description=f"{item.get('description', '')} {tags_text}",
                    source="Arbeitnow",
                    apply_url=item.get("url", ""),
                    published_at=str(item.get("created_at", "")),
                )
                if job:
                    results.append(job)
        except Exception as exc:
            print(f"[warn] Arbeitnow page {page} failed: {exc}", file=sys.stderr)
    return results


def fetch_jobicy_jobs() -> list[dict[str, Any]]:
    results: list[dict[str, Any]] = []
    for tag in ("engineering", "energy"):
        try:
            resp = requests.get(
                "https://jobicy.com/api/v2/remote-jobs",
                params={"count": 30, "tag": tag},
                headers=HEADERS,
                timeout=REQUEST_TIMEOUT,
            )
            resp.raise_for_status()
            payload = resp.json()
            for item in payload.get("jobs", []):
                salary_min = item.get("annualSalaryMin")
                salary_max = item.get("annualSalaryMax")
                currency = item.get("salaryCurrency") or ""
                salary_str = ""
                if salary_min and salary_max:
                    salary_str = f"{salary_min}–{salary_max} {currency}/yr".strip()
                job = normalize_job(
                    title=item.get("jobTitle", ""),
                    company=item.get("companyName", ""),
                    location=item.get("jobGeo", "Worldwide"),
                    description=item.get("jobDescription") or item.get("jobExcerpt") or "",
                    source="Jobicy",
                    apply_url=item.get("url", ""),
                    salary_range=salary_str,
                    published_at=item.get("pubDate", ""),
                )
                if job:
                    results.append(job)
        except Exception as exc:
            print(f"[warn] Jobicy tag '{tag}' failed: {exc}", file=sys.stderr)
    return results


def fetch_rss_jobs(feed_name: str, feed_url: str, force_include: bool = False) -> list[dict[str, Any]]:
    results: list[dict[str, Any]] = []
    try:
        resp = requests.get(feed_url, headers=HEADERS, timeout=REQUEST_TIMEOUT)
        resp.raise_for_status()
        root = ET.fromstring(resp.content)
        for item in root.findall(".//item"):
            raw_title = (item.findtext("title") or "").strip()
            link = (item.findtext("link") or "").strip()
            desc = (item.findtext("description") or "").strip()
            pub_date = (item.findtext("pubDate") or "").strip()

            company = feed_name
            title = raw_title
            if " - " in raw_title:
                parts = raw_title.split(" - ", 1)
                title = parts[0].strip()
                company = parts[1].strip() or feed_name
            elif " at " in raw_title:
                parts = raw_title.rsplit(" at ", 1)
                title = parts[0].strip()
                company = parts[1].strip() or feed_name

            job = normalize_job(
                title=title,
                company=company,
                location="Middle East / Global",
                description=desc,
                source=feed_name,
                apply_url=link,
                published_at=pub_date,
                force_include=force_include,
            )
            if job:
                results.append(job)
    except Exception as exc:
        print(f"[warn] RSS feed '{feed_name}' ({feed_url}) failed: {exc}", file=sys.stderr)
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


def load_previous_jobs() -> list[dict[str, Any]]:
    if not OUTPUT_PATH.exists():
        return []
    try:
        data = json.loads(OUTPUT_PATH.read_text(encoding="utf-8"))
        jobs = data.get("jobs", [])
        if isinstance(jobs, list) and jobs:
            return jobs
    except Exception as exc:
        print(f"[warn] Could not read previous {OUTPUT_PATH}: {exc}", file=sys.stderr)
    return []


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
    collected: list[dict[str, Any]] = []
    collected.extend(fetch_remotive_jobs())
    collected.extend(fetch_arbeitnow_jobs())
    collected.extend(fetch_jobicy_jobs())
    collected.extend(
        fetch_rss_jobs("Rigzone", "https://www.rigzone.com/jobs/rss/", force_include=True)
    )
    collected.extend(
        fetch_rss_jobs("EnergyJobline", "https://www.energyjobline.com/jobs/rss/", force_include=False)
    )

    jobs = deduplicate_and_rank(collected)
    if not jobs:
        previous = load_previous_jobs()
        if previous:
            print(
                f"[info] All external feeds returned 0 jobs; preserving {len(previous)} previous valid jobs."
            )
            return 0
        print("[warn] No live jobs retrieved and no previous data/jobs.json exists.")
        if not OUTPUT_PATH.exists():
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
    print(f"[ok] Saved {len(jobs)} relevant Oil & Gas jobs to {OUTPUT_PATH}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
