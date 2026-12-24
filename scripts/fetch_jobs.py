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

# استعلامات Google News RSS الموجهة لمواقع التوظيف ومنشورات الخليج
RSS_QUERIES = [
    # --- 1. LinkedIn Jobs (تغطية كل دول الخليج) ---
    'site:linkedin.com/jobs ("Electrical Supervisor" OR "Chief Electrician" OR "Rig Electrician") ("Saudi Arabia" OR "UAE" OR "Kuwait" OR "Qatar" OR "Oman" OR "Bahrain")',
    'site:linkedin.com/jobs ("E&I Supervisor" OR "Electrical Engineer" OR "PLC" OR "ATEX" OR "SCR" OR "VFD") ("Oil" OR "Gas" OR "Drilling" OR "Rig") ("Saudi" OR "UAE" OR "Kuwait" OR "Qatar" OR "Oman" OR "Bahrain")',
    # --- 2. LinkedIn Posts - English (مسؤولو التوظيف وشركات EPC) ---
    'site:linkedin.com/posts ("Electrical Supervisor" OR "Chief Electrician" OR "Rig Electrician") ("Kuwait" OR "UAE" OR "Abu Dhabi" OR "Dubai" OR "Saudi" OR "Qatar" OR "Oman" OR "Bahrain" OR "GCC") ("hiring" OR "vacancy" OR "urgent" OR "cv" OR "apply")',
    'site:linkedin.com/posts ("Electrical" OR "Electrician" OR "E&I") ("Worley" OR "Wood" OR "McDermott" OR "Halian" OR "Petrofac" OR "NPCC") ("hiring" OR "vacancy" OR "job" OR "cv")',
    # --- 3. LinkedIn Posts - الشركات الوطنية وشركات الحفر والخدمات ---
    'site:linkedin.com/posts ("Electrical" OR "Electrician" OR "E&I") ("Aramco" OR "ADNOC" OR "KOC" OR "KNPC" OR "KGOC" OR "QatarEnergy" OR "PDO" OR "OQ" OR "Bapco" OR "Tatweer") ("hiring" OR "vacancy" OR "job" OR "cv")',
    'site:linkedin.com/posts ("Electrical" OR "Electrician" OR "E&I") ("ADES" OR "Nabors" OR "Arabian Drilling" OR "ADNOC Drilling" OR "Kuwait Drilling" OR "SLB" OR "
