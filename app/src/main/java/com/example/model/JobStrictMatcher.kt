package com.example.model

/**
 * Strict, deterministic job matcher enforcing:
 *  1) Non-job directory/search/news rejection (defense-in-depth on device)
 *  2) Exact Job Title / Specialty / discipline matching with HARD cross-trade exclusion:
 *     conflicting trade words reject the job unless the title also explicitly names
 *     the user's primary trade anchor (e.g. "electrical" or "electrician").
 *  3) Years of Experience & seniority alignment (title seniority + explicit year ranges)
 *  4) Target region filtering (zero fallback dumping of unrelated trades or regions)
 *
 * Pure Kotlin (no Android framework dependencies) so it can be unit-tested directly on the JVM.
 */
object JobStrictMatcher {

    private val NON_ALPHA_NUM = Regex("""[^a-z0-9\u0600-\u06FF]+""", RegexOption.IGNORE_CASE)
    private val WORD_SEPARATOR_PATTERN = Regex("""[\s/,()\-–—|]+""")

    private val GENERIC_CUSTOM_TOKENS = setOf(
        "and", "the", "for", "with", "from", "oil", "gas", "rig", "rigs", "field",
        "offshore", "onshore", "senior", "sr", "junior", "jr", "chief", "lead",
        "assistant", "asst", "trainee", "intern", "internship", "engineer",
        "technician", "operator", "officer", "supervisor", "manager", "specialist",
        "coordinator", "level", "dept", "department", "professional"
    )

    private val NON_JOB_LISTING_PHRASES = listOf(
        "search oil", "browse jobs", "jobs in", "jobs with", "job titles",
        "skill list", "featured employer", "news roundup", "riglogix",
        "empowers professionals", "employment hits", "hiring picks up",
        "discussing commercial terms", "gets approval to buy", "names new",
        "buys norway", "sells first", "immunology", "executive outreach",
        "enterprise sdr", "hse training jobs", "press release"
    )

    private val NON_JOB_LISTING_REGEX = Regex(
        """(?:\b(?:jobs?|careers?)\s*$|,\s*jobs?\b|\bsearch\b.*\bjobs?\b)""",
        RegexOption.IGNORE_CASE
    )

    private enum class TradeGroup {
        ELECTRICAL_AUTOMATION,
        DRILLING_FLUIDS,
        DRILLING_CREW,
        MECHANICAL_WELDING,
        MECHANICAL_HYDRAULIC,
        MECHANICAL_DIESEL,
        MECHANICAL_PLANNER,
        MECHANICAL_GENERAL,
        HSE_MEDIC,
        HSE_GENERAL,
        PRODUCTION_WIRELINE,
        PRODUCTION_WELLHEAD,
        PRODUCTION_RESERVOIR,
        PRODUCTION_PROCESS,
        PRODUCTION_OPERATOR,
        LOGISTICS_CAMP,
        LOGISTICS_STORE,
        LOGISTICS_CRANE_DRIVER,
        LOGISTICS_ADMIN_HR,
        CUSTOM
    }

    private data class DisciplineRule(
        val allowed: List<String>,
        val excluded: List<String>,
        val overrideAnchors: List<String>
    )

    private val ELECTRICAL_RULE = DisciplineRule(
        allowed = listOf(
            "electrician", "electrical", "electronic", "electronics",
            "instrument", "instrumentation", "plc", "scada", "dcs",
            "automation", "scr", "vfd", "etr", "hv", "power",
            "e&i", "e & i", "i&c", "i & c", "switchgear", "compex",
            "cable jointer", "control engineer", "controls engineer",
            "control technician", "controls technician"
        ),
        excluded = listOf(
            "mechanical", "mechanic", "hse", "ehs", "hsse", "qhse", "safety",
            "driller", "drilling engineer", "toolpusher", "tool pusher", "mud",
            "geologist", "geophysicist", "welder", "welding", "scaffolder",
            "scaffolding", "crane", "pipefitter", "pipe fitter", "hydraulic",
            "diesel", "turbine", "compressor", "roughneck", "roustabout",
            "derrickman", "medic", "paramedic", "camp boss", "storekeeper",
            "driver", "wireline", "slickline", "reservoir", "petroleum engineer",
            "production operator", "hr", "human resources", "admin",
            "accountant", "catering", "ndt", "rigger", "painter", "insulator"
        ),
        overrideAnchors = listOf("electrical", "electrician")
    )

    private val DRILLING_CREW_RULE = DisciplineRule(
        allowed = listOf(
            "driller", "toolpusher", "tool pusher", "rig manager",
            "rig superintendent", "derrickman", "derrick hand", "roughneck",
            "roustabout", "floorhand", "motorhand", "night pusher",
            "tour pusher", "oim", "barge master", "well control"
        ),
        excluded = listOf(
            "electrician", "electrical", "electronic", "e&i", "mechanic",
            "mechanical", "turbine", "hse", "ehs", "hsse", "qhse", "safety",
            "welder", "welding", "scaffolder", "pipefitter", "medic", "paramedic",
            "camp boss", "storekeeper", "crane", "driver", "wireline", "slickline",
            "reservoir", "production operator", "plc", "scada", "automation",
            "instrumentation", "mud", "geologist", "hr", "admin", "ndt"
        ),
        overrideAnchors = listOf("driller", "toolpusher", "tool pusher", "roughneck", "roustabout", "derrickman")
    )

    private val DRILLING_FLUIDS_RULE = DisciplineRule(
        allowed = listOf(
            "mud engineer", "mud technician", "drilling fluid", "drilling fluids", "fluids engineer"
        ),
        excluded = listOf(
            "electrician", "electrical", "electronic", "mechanic", "mechanical",
            "hse", "ehs", "safety", "driller", "toolpusher", "roughneck",
            "roustabout", "derrickman", "welder", "scaffolder", "crane",
            "geologist", "medic", "camp boss", "storekeeper", "wireline", "slickline"
        ),
        overrideAnchors = listOf("mud engineer", "drilling fluid", "drilling fluids")
    )

    private val MECHANICAL_COMMON_EXCLUDED = listOf(
        "electrician", "electrical", "electronic", "e&i", "plc", "scada",
        "automation", "instrumentation", "hse", "ehs", "hsse", "qhse", "safety",
        "driller", "toolpusher", "roughneck", "roustabout", "derrickman", "mud",
        "geologist", "scaffolder", "medic", "paramedic", "camp boss",
        "storekeeper", "crane", "driver", "wireline", "slickline", "reservoir",
        "production operator", "hr", "admin"
    )

    private val MECHANICAL_GENERAL_RULE = DisciplineRule(
        allowed = listOf(
            "mechanic", "mechanical", "diesel", "engine", "hydraulic", "hydraulics",
            "turbine", "compressor", "rotating equipment", "millwright", "fitter",
            "machinist", "bop technician", "chief mechanic"
        ),
        excluded = MECHANICAL_COMMON_EXCLUDED,
        overrideAnchors = listOf("mechanical", "mechanic")
    )

    private val HSE_RULE = DisciplineRule(
        allowed = listOf(
            "hse", "ehs", "hsse", "qhse", "safety", "nebosh", "iosh",
            "loss prevention", "environmental", "fire officer", "firefighter",
            "emergency response"
        ),
        excluded = listOf(
            "electrician", "electrical", "electronic", "mechanic", "mechanical",
            "turbine", "driller", "toolpusher", "roughneck", "roustabout",
            "derrickman", "mud", "geologist", "welder", "welding", "scaffolder",
            "pipefitter", "crane", "driver", "storekeeper", "camp boss",
            "wireline", "slickline", "reservoir", "production operator",
            "plc", "scada", "automation", "instrumentation"
        ),
        overrideAnchors = listOf("hse", "ehs", "hsse", "qhse", "safety")
    )

    private val MEDIC_RULE = DisciplineRule(
        allowed = listOf("medic", "paramedic", "first aid", "rig nurse", "occupational health"),
        excluded = listOf(
            "electrician", "electrical", "mechanic", "mechanical", "driller",
            "toolpusher", "welder", "scaffolder", "crane", "geologist", "mud",
            "medical director", "immunology"
        ),
        overrideAnchors = listOf("rig medic", "paramedic", "first aid")
    )

    private val PRODUCTION_COMMON_EXCLUDED = listOf(
        "electrician", "electrical", "electronic", "mechanic", "mechanical",
        "turbine", "hse", "ehs", "hsse", "qhse", "safety", "driller",
        "toolpusher", "roughneck", "roustabout", "derrickman", "mud",
        "geologist", "welder", "welding", "scaffolder", "pipefitter", "crane",
        "driver", "camp boss", "storekeeper", "medic", "paramedic", "hr", "admin"
    )

    private val LOGISTICS_COMMON_EXCLUDED = listOf(
        "electrician", "electrical", "electronic", "mechanic", "mechanical",
        "turbine", "driller", "toolpusher", "roughneck", "roustabout",
        "derrickman", "hse", "ehs", "hsse", "qhse", "safety", "welder",
        "welding", "scaffolder", "pipefitter", "reservoir", "wireline",
        "slickline", "mud", "geologist", "plc", "scada"
    )

    private val ENTRY_OR_JUNIOR_TERMS = listOf(
        "junior", "jr", "entry level", "entry-level", "trainee", "intern",
        "internship", "apprentice", "graduate", "helper", "assistant", "asst",
        "fresh", "associate"
    )
    private val STRICT_ENTRY_TERMS = listOf(
        "trainee", "intern", "internship", "apprentice", "graduate", "fresh",
        "entry level", "entry-level", "helper"
    )
    private val SENIOR_OR_CHIEF_TERMS = listOf(
        "chief", "senior", "sr", "lead", "principal", "supervisor",
        "superintendent", "manager", "director", "head of", "oim", "toolpusher",
        "master"
    )

    private val RANGE_YEARS_REGEX = Regex(
        """(?<![a-z0-9])(\d{1,2})\s*(?:-|–|—|to)\s*(\d{1,2})\s*\+?\s*(?:years?|yrs?)(?![a-z0-9])""",
        RegexOption.IGNORE_CASE
    )
    private val MIN_PLUS_YEARS_REGEX = Regex(
        """(?<![a-z0-9])(\d{1,2})\s*\+\s*(?:years?|yrs?)(?![a-z0-9])""",
        RegexOption.IGNORE_CASE
    )
    private val PHRASE_MIN_YEARS_REGEX = Regex(
        """(?:minimum|at\s+least|min\.?|over|more\s+than)\s+(?:of\s+)?(\d{1,2})\s*\+?\s*(?:years?|yrs?)(?![a-z0-9])""",
        RegexOption.IGNORE_CASE
    )
    private val PLAIN_YEARS_EXP_REGEX = Regex(
        """(?<![a-z0-9])(\d{1,2})\s*(?:years?|yrs?)(?:'|’)?\s+(?:of\s+)?(?:[a-z&/\-]+\s+){0,3}experience(?![a-z0-9])""",
        RegexOption.IGNORE_CASE
    )

    data class YearsRange(val minYears: Int, val maxYears: Int?)

    /**
     * Filters and scores live or preview jobs strictly against the user's profile:
     * non-job/news exclusion, target region, exact specialty/discipline, and
     * years of experience/seniority. Never falls back to returning unrelated trades.
     */
    fun filterAndRank(
        jobs: List<JobMatch>,
        profile: CareerProfile,
        requireStrictRoleWhenBlank: Boolean = false
    ): List<JobMatch> {
        val candidateSpecialty = profile.specialty.trim()
        val candidateYears = profile.yearsExperience.trim().toIntOrNull()
        val selectedSkillsLower = profile.selectedSkills.map { it.lowercase() }.toSet()

        return jobs
            .asSequence()
            .filter { !isNonJobListingTitle(it.title) }
            .filter { matchesRegion(it, profile.targetRegion) }
            .filter { job ->
                if (candidateSpecialty.isBlank()) {
                    !requireStrictRoleWhenBlank
                } else {
                    matchesSpecialty(job.title, candidateSpecialty)
                }
            }
            .filter { job ->
                matchesExperience(
                    jobTitle = job.title,
                    jobText = "${job.title} ${job.summary} ${job.tags.joinToString(" ")}",
                    candidateSpecialty = candidateSpecialty,
                    candidateYears = candidateYears
                )
            }
            .map { job ->
                val titleLower = job.title.lowercase()
                val exactTitleBoost = when {
                    candidateSpecialty.isNotBlank() && titleLower.contains(candidateSpecialty.lowercase()) -> 12
                    candidateSpecialty.isNotBlank() && matchesPrimarySpecialtyToken(titleLower, candidateSpecialty) -> 7
                    else -> 0
                }
                val skillHits = job.tags.count { tag ->
                    val t = tag.lowercase()
                    selectedSkillsLower.any { sel -> t.contains(sel) || sel.contains(t) }
                }
                val expBonus = if (candidateYears != null) {
                    val req = extractYearsRequirement("${job.title} ${job.summary}")
                    if (req != null && candidateYears >= req.minYears) 4 else 0
                } else {
                    0
                }
                val finalScore = (job.matchScore + exactTitleBoost + skillHits * 2 + expBonus)
                    .coerceIn(55, 99)
                job.copy(matchScore = finalScore)
            }
            .sortedByDescending { it.matchScore }
            .toList()
    }

    fun isNonJobListingTitle(title: String): Boolean {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return true
        val lower = trimmed.lowercase()
        if (NON_JOB_LISTING_PHRASES.any { lower.contains(it) }) return true
        if (NON_JOB_LISTING_REGEX.containsMatchIn(trimmed)) return true
        return false
    }

    fun matchesRegion(job: JobMatch, targetRegion: TargetRegion): Boolean {
        return when (targetRegion) {
            TargetRegion.ALL, TargetRegion.WORLDWIDE -> true
            TargetRegion.ALGERIA -> {
                val blob = "${job.location} ${job.company} ${job.summary}".lowercase()
                listOf(
                    "algeria", "algérie", "hassi", "ouargla", "in amenas",
                    "adrar", "sonatrach", "enafor", "entp", "ensp", "engcb"
                ).any { blob.contains(it) }
            }
            TargetRegion.GULF -> {
                val blob = "${job.location} ${job.company} ${job.summary}".lowercase()
                listOf(
                    "uae", "abu dhabi", "dubai", "saudi", "ksa", "dammam", "dhahran",
                    "riyadh", "qatar", "doha", "oman", "muscat", "kuwait", "bahrain",
                    "gulf", "middle east", "adnoc", "aramco", "arabian drilling", "ades"
                ).any { blob.contains(it) }
            }
        }
    }

    fun matchesSpecialty(jobTitle: String, candidateSpecialty: String): Boolean {
        val cleanTitle = jobTitle.trim()
        val cleanSpecialty = candidateSpecialty.trim()
        if (cleanTitle.isEmpty() || cleanSpecialty.isEmpty()) return false
        if (isNonJobListingTitle(cleanTitle)) return false

        val trade = resolveTradeGroup(cleanSpecialty)
        return when (trade) {
            TradeGroup.ELECTRICAL_AUTOMATION -> matchesDiscipline(cleanTitle, ELECTRICAL_RULE)
            TradeGroup.DRILLING_FLUIDS -> matchesDiscipline(cleanTitle, DRILLING_FLUIDS_RULE)
            TradeGroup.DRILLING_CREW -> matchesDiscipline(cleanTitle, DRILLING_CREW_RULE)
            TradeGroup.MECHANICAL_WELDING -> matchesDiscipline(
                cleanTitle,
                DisciplineRule(
                    allowed = listOf("welder", "welding", "pipefitter", "pipe fitter", "fabricator", "boilermaker"),
                    excluded = MECHANICAL_COMMON_EXCLUDED,
                    overrideAnchors = listOf("welder", "welding", "pipefitter", "pipe fitter")
                )
            )
            TradeGroup.MECHANICAL_HYDRAULIC -> matchesDiscipline(
                cleanTitle,
                DisciplineRule(
                    allowed = listOf("hydraulic", "hydraulics", "bop technician", "bop mechanic", "rig mechanic", "chief mechanic", "mechanic", "mechanical"),
                    excluded = MECHANICAL_COMMON_EXCLUDED,
                    overrideAnchors = listOf("hydraulic", "hydraulics", "mechanical", "mechanic")
                )
            )
            TradeGroup.MECHANICAL_DIESEL -> matchesDiscipline(
                cleanTitle,
                DisciplineRule(
                    allowed = listOf("diesel", "engine", "generator mechanic", "power pack", "rig mechanic", "chief mechanic", "mechanic"),
                    excluded = MECHANICAL_COMMON_EXCLUDED,
                    overrideAnchors = listOf("diesel", "mechanical", "mechanic")
                )
            )
            TradeGroup.MECHANICAL_PLANNER -> matchesDiscipline(
                cleanTitle,
                DisciplineRule(
                    allowed = listOf("maintenance planner", "planner", "cmms", "sap pm", "reliability engineer", "maintenance coordinator"),
                    excluded = MECHANICAL_COMMON_EXCLUDED,
                    overrideAnchors = listOf("maintenance planner", "reliability engineer")
                )
            )
            TradeGroup.MECHANICAL_GENERAL -> matchesDiscipline(cleanTitle, MECHANICAL_GENERAL_RULE)
            TradeGroup.HSE_MEDIC -> matchesDiscipline(cleanTitle, MEDIC_RULE)
            TradeGroup.HSE_GENERAL -> matchesDiscipline(cleanTitle, HSE_RULE)
            TradeGroup.PRODUCTION_WIRELINE -> matchesDiscipline(
                cleanTitle,
                DisciplineRule(
                    allowed = listOf("wireline", "slickline", "e-line", "coiled tubing", "well intervention"),
                    excluded = PRODUCTION_COMMON_EXCLUDED,
                    overrideAnchors = listOf("wireline", "slickline")
                )
            )
            TradeGroup.PRODUCTION_WELLHEAD -> matchesDiscipline(
                cleanTitle,
                DisciplineRule(
                    allowed = listOf("wellhead", "christmas tree", "x-mas tree", "surface valve", "well integrity", "well intervention"),
                    excluded = PRODUCTION_COMMON_EXCLUDED,
                    overrideAnchors = listOf("wellhead")
                )
            )
            TradeGroup.PRODUCTION_RESERVOIR -> matchesDiscipline(
                cleanTitle,
                DisciplineRule(
                    allowed = listOf("reservoir", "petroleum", "petrophysic", "subsurface", "production engineer"),
                    excluded = PRODUCTION_COMMON_EXCLUDED,
                    overrideAnchors = listOf("reservoir", "petroleum engineer")
                )
            )
            TradeGroup.PRODUCTION_PROCESS -> matchesDiscipline(
                cleanTitle,
                DisciplineRule(
                    allowed = listOf("process engineer", "process specialist", "facilities engineer", "production engineer"),
                    excluded = PRODUCTION_COMMON_EXCLUDED,
                    overrideAnchors = listOf("process engineer")
                )
            )
            TradeGroup.PRODUCTION_OPERATOR -> matchesDiscipline(
                cleanTitle,
                DisciplineRule(
                    allowed = listOf("production operator", "plant operator", "field operator", "process operator", "control room operator", "gathering station", "wellpad", "cpf operator"),
                    excluded = PRODUCTION_COMMON_EXCLUDED,
                    overrideAnchors = listOf("production operator", "control room operator")
                )
            )
            TradeGroup.LOGISTICS_CAMP -> matchesDiscipline(
                cleanTitle,
                DisciplineRule(
                    allowed = listOf("camp boss", "catering", "steward", "camp manager", "housekeeping", "hospitality"),
                    excluded = LOGISTICS_COMMON_EXCLUDED,
                    overrideAnchors = listOf("camp boss", "catering")
                )
            )
            TradeGroup.LOGISTICS_STORE -> matchesDiscipline(
                cleanTitle,
                DisciplineRule(
                    allowed = listOf("storekeeper", "warehouse", "materials", "inventory", "stock"),
                    excluded = LOGISTICS_COMMON_EXCLUDED,
                    overrideAnchors = listOf("storekeeper", "warehouse")
                )
            )
            TradeGroup.LOGISTICS_CRANE_DRIVER -> matchesDiscipline(
                cleanTitle,
                DisciplineRule(
                    allowed = listOf("crane", "driver", "lifting", "rigger", "banksman", "forklift", "heavy vehicle", "truck"),
                    excluded = LOGISTICS_COMMON_EXCLUDED,
                    overrideAnchors = listOf("crane operator", "crane")
                )
            )
            TradeGroup.LOGISTICS_ADMIN_HR -> matchesDiscipline(
                cleanTitle,
                DisciplineRule(
                    allowed = listOf("admin", "hr", "human resources", "personnel", "crew coordinator", "mobilization", "logistics coordinator"),
                    excluded = LOGISTICS_COMMON_EXCLUDED,
                    overrideAnchors = listOf("hr", "human resources", "crew coordinator")
                )
            )
            TradeGroup.CUSTOM -> matchesCustomSpecialty(cleanTitle, cleanSpecialty)
        }
    }

    private fun matchesDiscipline(jobTitle: String, rule: DisciplineRule): Boolean {
        val hasAllowed = containsAnyTerm(jobTitle, rule.allowed)
        if (!hasAllowed) return false
        val hasExcluded = containsAnyTerm(jobTitle, rule.excluded)
        if (!hasExcluded) return true
        // Allow genuine dual-trade roles ONLY when the title explicitly names the user's primary trade anchor.
        return containsAnyTerm(jobTitle, rule.overrideAnchors)
    }

    fun matchesExperience(
        jobTitle: String,
        jobText: String,
        candidateSpecialty: String,
        candidateYears: Int?
    ): Boolean {
        val specLower = candidateSpecialty.lowercase()
        val specialtyImpliesSenior = containsAnyTerm(specLower, SENIOR_OR_CHIEF_TERMS)
        val specialtyImpliesJunior = containsAnyTerm(specLower, ENTRY_OR_JUNIOR_TERMS)

        val jobIsEntryOrJunior = containsAnyTerm(jobTitle, ENTRY_OR_JUNIOR_TERMS)
        val jobIsStrictEntry = containsAnyTerm(jobTitle, STRICT_ENTRY_TERMS)
        val jobIsSeniorOrChief = containsAnyTerm(jobTitle, SENIOR_OR_CHIEF_TERMS)
        val reqYears = extractYearsRequirement(jobText)

        val userExplicitlyWantsAssistant = containsTerm(specLower, "assistant") || containsTerm(specLower, "asst")
        val userExplicitlyWantsJunior = containsAnyTerm(specLower, listOf("junior", "jr", "trainee", "intern", "apprentice"))

        val isJuniorCandidate = (candidateYears != null && candidateYears <= 3) ||
            (candidateYears == null && specialtyImpliesJunior)
        if (isJuniorCandidate) {
            if (jobIsSeniorOrChief) return false
            if (reqYears != null) {
                val allowedMaxMin = if (candidateYears != null) candidateYears + 3 else 4
                if (reqYears.minYears >= allowedMaxMin) return false
            }
            return true
        }

        val isSeniorCandidate = (candidateYears != null && candidateYears >= 8) ||
            (candidateYears == null && specialtyImpliesSenior)
        if (isSeniorCandidate) {
            if (jobIsStrictEntry && !userExplicitlyWantsJunior) return false
            if (jobIsEntryOrJunior && !(userExplicitlyWantsAssistant && containsTerm(jobTitle, "assistant"))) {
                return false
            }
            if (reqYears != null) {
                if (reqYears.maxYears != null && candidateYears != null && reqYears.maxYears <= 4 && candidateYears >= 8) {
                    return false
                }
                if (candidateYears != null && reqYears.minYears > candidateYears + 3) {
                    return false
                }
            }
            return true
        }

        if (candidateYears != null && candidateYears in 4..7) {
            if (jobIsStrictEntry && !userExplicitlyWantsJunior) return false
            if (reqYears != null && reqYears.minYears > candidateYears + 3) {
                return false
            }
        }

        return true
    }

    fun extractYearsRequirement(text: String): YearsRange? {
        if (text.isBlank()) return null

        RANGE_YEARS_REGEX.find(text)?.let { m ->
            val low = m.groupValues[1].toIntOrNull()
            val high = m.groupValues[2].toIntOrNull()
            if (low != null && high != null && low in 0..25 && high in low..30) {
                return YearsRange(minYears = low, maxYears = high)
            }
        }
        MIN_PLUS_YEARS_REGEX.find(text)?.let { m ->
            val min = m.groupValues[1].toIntOrNull()
            if (min != null && min in 1..25) {
                return YearsRange(minYears = min, maxYears = null)
            }
        }
        PHRASE_MIN_YEARS_REGEX.find(text)?.let { m ->
            val min = m.groupValues[1].toIntOrNull()
            if (min != null && min in 1..25) {
                return YearsRange(minYears = min, maxYears = null)
            }
        }
        PLAIN_YEARS_EXP_REGEX.find(text)?.let { m ->
            val min = m.groupValues[1].toIntOrNull()
            if (min != null && min in 1..25) {
                return YearsRange(minYears = min, maxYears = null)
            }
        }
        return null
    }

    private fun resolveTradeGroup(specialty: String): TradeGroup {
        val s = specialty.lowercase()
        return when {
            containsAnyTerm(
                s,
                listOf(
                    "electrician", "electrical", "electronic", "electronics",
                    "e&i", "etr", "scr", "vfd", "switchgear", "power", "hv",
                    "compex", "plc", "scada", "dcs", "automation",
                    "instrumentation", "instrument", "i&c", "control engineer",
                    "controls engineer", "électricien", "électrique",
                    "automatisme", "كهربائي", "كهرباء", "أتمتة"
                )
            ) -> TradeGroup.ELECTRICAL_AUTOMATION

            containsAnyTerm(s, listOf("medic", "paramedic", "first aid", "rig nurse", "طبيب", "ممرض")) ->
                TradeGroup.HSE_MEDIC
            containsAnyTerm(
                s,
                listOf("hse", "ehs", "hsse", "qhse", "safety", "nebosh", "iosh", "sécurité", "سلامة")
            ) -> TradeGroup.HSE_GENERAL

            containsAnyTerm(s, listOf("mud engineer", "drilling fluid", "mud technician")) ->
                TradeGroup.DRILLING_FLUIDS
            containsAnyTerm(
                s,
                listOf(
                    "toolpusher", "rig manager", "driller", "derrickman", "roughneck",
                    "roustabout", "drilling", "floorhand", "motorhand", "night pusher",
                    "foreur", "حفار", "حفر"
                )
            ) -> TradeGroup.DRILLING_CREW

            containsAnyTerm(s, listOf("welder", "welding", "pipefitter", "pipe fitter", "لحام", "soudeur")) ->
                TradeGroup.MECHANICAL_WELDING
            containsAnyTerm(s, listOf("hydraulic", "hydraulics", "هيدروليك")) ->
                TradeGroup.MECHANICAL_HYDRAULIC
            containsAnyTerm(s, listOf("diesel", "engine")) ->
                TradeGroup.MECHANICAL_DIESEL
            containsAnyTerm(s, listOf("maintenance planner", "planner")) ->
                TradeGroup.MECHANICAL_PLANNER
            containsAnyTerm(
                s,
                listOf(
                    "mechanic", "mechanical", "turbine", "compressor", "millwright",
                    "fitter", "machinist", "maintenance", "mécanicien", "ميكانيكي", "صيانة"
                )
            ) -> TradeGroup.MECHANICAL_GENERAL

            containsAnyTerm(s, listOf("wireline", "slickline", "coiled tubing")) ->
                TradeGroup.PRODUCTION_WIRELINE
            containsAnyTerm(s, listOf("wellhead", "christmas tree", "x-mas tree")) ->
                TradeGroup.PRODUCTION_WELLHEAD
            containsAnyTerm(s, listOf("reservoir", "petroleum engineer", "petrophysic", "مكامن")) ->
                TradeGroup.PRODUCTION_RESERVOIR
            containsAnyTerm(s, listOf("process engineer", "facilities engineer")) ->
                TradeGroup.PRODUCTION_PROCESS
            containsAnyTerm(s, listOf("production operator", "plant operator", "field operator", "إنتاج")) ->
                TradeGroup.PRODUCTION_OPERATOR

            containsAnyTerm(s, listOf("camp boss", "catering", "steward")) ->
                TradeGroup.LOGISTICS_CAMP
            containsAnyTerm(s, listOf("storekeeper", "warehouse", "materials")) ->
                TradeGroup.LOGISTICS_STORE
            containsAnyTerm(s, listOf("crane", "driver", "rigger", "lifting", "سائق", "رافعة")) ->
                TradeGroup.LOGISTICS_CRANE_DRIVER
            containsAnyTerm(s, listOf("admin", "hr", "human resources", "crew coordinator")) ->
                TradeGroup.LOGISTICS_ADMIN_HR

            else -> TradeGroup.CUSTOM
        }
    }

    private fun matchesCustomSpecialty(jobTitle: String, candidateSpecialty: String): Boolean {
        val titleLower = jobTitle.lowercase()
        val specLower = candidateSpecialty.lowercase()
        if (titleLower.contains(specLower)) return true

        val distinctiveTokens = specLower
            .split(WORD_SEPARATOR_PATTERN)
            .map { it.trim() }
            .filter { it.length >= 3 && it !in GENERIC_CUSTOM_TOKENS }

        if (distinctiveTokens.isEmpty()) return false
        return distinctiveTokens.all { token -> containsTerm(titleLower, token) }
    }

    private fun matchesPrimarySpecialtyToken(titleLower: String, specialty: String): Boolean {
        return specialty.lowercase()
            .split(WORD_SEPARATOR_PATTERN)
            .filter { it.length >= 3 && it !in GENERIC_CUSTOM_TOKENS }
            .any { token -> containsTerm(titleLower, token) }
    }

    internal fun containsAnyTerm(text: String, terms: List<String>): Boolean {
        return terms.any { term -> containsTerm(text, term) }
    }

    internal fun containsTerm(text: String, term: String): Boolean {
        val cleanedTerm = term.trim()
        if (cleanedTerm.isEmpty()) return false
        val normalizedText = text.replace(NON_ALPHA_NUM) { m ->
            if (m.value.contains("&")) "&" else " "
        }
        val escapedParts = cleanedTerm
            .split(Regex("""[\s-]+"""))
            .filter { it.isNotEmpty() }
            .joinToString("""[\s-]+""") { Regex.escape(it) }
        val pattern = Regex(
            """(?<![a-z0-9\u0600-\u06FF])$escapedParts(?![a-z0-9\u0600-\u06FF])""",
            RegexOption.IGNORE_CASE
        )
        return pattern.containsMatchIn(normalizedText)
    }
}
