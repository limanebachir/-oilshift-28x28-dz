package com.example.model

/**
 * Strict, deterministic job matcher enforcing BOTH:
 *  1) Exact Job Title / Specialty / trade-discipline alignment (zero cross-trade leakage)
 *  2) Years of Experience & seniority alignment (title seniority + explicit year ranges)
 *  3) Target region filtering (no fallback dumping of unrelated regions)
 *
 * Pure Kotlin (no Android framework dependencies) so it can be unit-tested directly on the JVM.
 */
object JobStrictMatcher {

    private val NON_ALPHA_NUM = Regex("""[^a-z0-9\u0600-\u06FF]+""", RegexOption.IGNORE_CASE)
    private val GENERIC_CUSTOM_TOKENS = setOf(
        "and", "the", "for", "with", "from", "oil", "gas", "rig", "rigs", "field",
        "offshore", "onshore", "senior", "sr", "junior", "jr", "chief", "lead",
        "assistant", "asst", "trainee", "intern", "internship", "engineer",
        "technician", "operator", "officer", "supervisor", "manager", "specialist",
        "coordinator", "level", "dept", "department"
    )

    private val WORD_SEPARATOR_PATTERN = Regex("""[\s/,()\-–—|]+""")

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

    private val ELECTRICAL_ALLOWED = listOf(
        "electrician", "electrical", "e&i", "e & i", "scr", "vfd", "automation",
        "plc", "scada", "dcs", "instrumentation", "instrument", "i&c", "i & c",
        "power generation", "switchgear", "high voltage", "hv", "lv", "compex",
        "electronics", "control engineer", "controls engineer", "control technician",
        "controls technician", "cable jointer", "generator technician", "atex"
    )
    private val ELECTRICAL_EXCLUDED = listOf(
        "turbine mechanic", "rig mechanic", "diesel mechanic", "mechanic", "mechanical",
        "hydraulic", "welder", "welding", "pipefitter", "hse", "ehs", "hsse", "qhse",
        "safety", "driller", "drilling engineer", "toolpusher", "roughneck", "roustabout",
        "derrickman", "mud engineer", "medic", "paramedic", "camp boss", "storekeeper",
        "crane operator", "driver", "wireline", "slickline", "reservoir",
        "petroleum engineer", "production operator", "hr", "human resources", "admin",
        "accountant", "catering"
    )

    private val DRILLING_CREW_ALLOWED = listOf(
        "driller", "drilling", "toolpusher", "tool pusher", "rig manager",
        "rig superintendent", "derrickman", "derrick hand", "roughneck", "roustabout",
        "floorhand", "motorhand", "night pusher", "tour pusher", "oim",
        "barge master", "well control", "workover"
    )
    private val DRILLING_CREW_EXCLUDED = listOf(
        "electrician", "electrical", "e&i", "mechanic", "mechanical", "turbine",
        "hse", "ehs", "hsse", "qhse", "safety", "welder", "welding", "pipefitter",
        "medic", "paramedic", "camp boss", "storekeeper", "crane", "driver",
        "wireline", "slickline", "reservoir", "production operator", "plc", "scada",
        "automation", "instrumentation", "mud engineer", "drilling fluid", "hr", "admin"
    )

    private val DRILLING_FLUIDS_ALLOWED = listOf(
        "mud engineer", "mud technician", "drilling fluid", "drilling fluids", "fluids engineer"
    )

    private val MECHANICAL_GENERAL_ALLOWED = listOf(
        "mechanic", "mechanical", "diesel", "engine", "hydraulic", "hydraulics",
        "turbine", "compressor", "rotating equipment", "millwright", "fitter",
        "machinist", "maintenance technician", "maintenance supervisor",
        "maintenance engineer", "maintenance lead", "bop technician", "chief mechanic"
    )
    private val MECHANICAL_EXCLUDED = listOf(
        "electrician", "electrical", "e&i", "plc", "scada", "automation",
        "instrumentation", "hse", "ehs", "hsse", "qhse", "safety", "driller",
        "toolpusher", "roughneck", "roustabout", "derrickman", "mud engineer",
        "medic", "paramedic", "camp boss", "storekeeper", "crane", "driver",
        "wireline", "slickline", "reservoir", "production operator", "hr", "admin"
    )

    private val HSE_ALLOWED = listOf(
        "hse", "ehs", "hsse", "qhse", "safety", "nebosh", "iosh",
        "loss prevention", "environmental", "fire officer", "firefighter",
        "emergency response"
    )
    private val HSE_EXCLUDED = listOf(
        "electrician", "electrical", "mechanic", "mechanical", "turbine",
        "driller", "toolpusher", "roughneck", "roustabout", "derrickman",
        "welder", "welding", "pipefitter", "crane", "driver", "storekeeper",
        "camp boss", "wireline", "slickline", "reservoir", "production operator",
        "plc", "scada", "automation", "instrumentation", "mud engineer"
    )

    private val MEDIC_ALLOWED = listOf(
        "medic", "paramedic", "first aid", "rig nurse", "occupational health", "clinical"
    )

    private val PRODUCTION_COMMON_EXCLUDED = listOf(
        "electrician", "electrical", "mechanic", "mechanical", "turbine",
        "hse", "ehs", "hsse", "qhse", "safety", "driller", "toolpusher",
        "roughneck", "roustabout", "derrickman", "welder", "welding", "pipefitter",
        "crane", "driver", "camp boss", "storekeeper", "medic", "paramedic", "hr", "admin"
    )

    private val LOGISTICS_COMMON_EXCLUDED = listOf(
        "electrician", "electrical", "mechanic", "mechanical", "turbine",
        "driller", "toolpusher", "roughneck", "roustabout", "derrickman",
        "hse", "ehs", "hsse", "qhse", "safety", "welder", "welding", "pipefitter",
        "reservoir", "wireline", "slickline", "mud engineer", "plc", "scada"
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
     * target region, exact specialty/trade discipline, and years of experience/seniority.
     * Never falls back to returning unrelated jobs or unrelated regions.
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

        val trade = resolveTradeGroup(cleanSpecialty)
        return when (trade) {
            TradeGroup.ELECTRICAL_AUTOMATION ->
                containsAnyTerm(cleanTitle, ELECTRICAL_ALLOWED) &&
                    !containsAnyTerm(cleanTitle, ELECTRICAL_EXCLUDED)

            TradeGroup.DRILLING_FLUIDS ->
                containsAnyTerm(cleanTitle, DRILLING_FLUIDS_ALLOWED) &&
                    !containsAnyTerm(cleanTitle, DRILLING_CREW_EXCLUDED - "mud engineer" - "drilling fluid")

            TradeGroup.DRILLING_CREW ->
                containsAnyTerm(cleanTitle, DRILLING_CREW_ALLOWED) &&
                    !containsAnyTerm(cleanTitle, DRILLING_CREW_EXCLUDED)

            TradeGroup.MECHANICAL_WELDING ->
                containsAnyTerm(cleanTitle, listOf("welder", "welding", "pipefitter", "pipe fitter", "fabricator", "boilermaker")) &&
                    !containsAnyTerm(cleanTitle, MECHANICAL_EXCLUDED)

            TradeGroup.MECHANICAL_HYDRAULIC ->
                containsAnyTerm(cleanTitle, listOf("hydraulic", "hydraulics", "bop technician", "bop mechanic", "rig mechanic", "chief mechanic", "mechanic", "mechanical")) &&
                    !containsAnyTerm(cleanTitle, MECHANICAL_EXCLUDED)

            TradeGroup.MECHANICAL_DIESEL ->
                containsAnyTerm(cleanTitle, listOf("diesel", "engine", "generator mechanic", "power pack", "rig mechanic", "chief mechanic", "mechanic")) &&
                    !containsAnyTerm(cleanTitle, MECHANICAL_EXCLUDED)

            TradeGroup.MECHANICAL_PLANNER ->
                containsAnyTerm(cleanTitle, listOf("maintenance planner", "planner", "cmms", "sap pm", "reliability engineer", "maintenance coordinator")) &&
                    !containsAnyTerm(cleanTitle, MECHANICAL_EXCLUDED)

            TradeGroup.MECHANICAL_GENERAL ->
                containsAnyTerm(cleanTitle, MECHANICAL_GENERAL_ALLOWED) &&
                    !containsAnyTerm(cleanTitle, MECHANICAL_EXCLUDED)

            TradeGroup.HSE_MEDIC ->
                containsAnyTerm(cleanTitle, MEDIC_ALLOWED) &&
                    !containsAnyTerm(cleanTitle, listOf("electrician", "mechanic", "driller", "welder", "crane"))

            TradeGroup.HSE_GENERAL ->
                containsAnyTerm(cleanTitle, HSE_ALLOWED) &&
                    !containsAnyTerm(cleanTitle, HSE_EXCLUDED)

            TradeGroup.PRODUCTION_WIRELINE ->
                containsAnyTerm(cleanTitle, listOf("wireline", "slickline", "e-line", "coiled tubing", "well intervention")) &&
                    !containsAnyTerm(cleanTitle, PRODUCTION_COMMON_EXCLUDED)

            TradeGroup.PRODUCTION_WELLHEAD ->
                containsAnyTerm(cleanTitle, listOf("wellhead", "christmas tree", "x-mas tree", "surface valve", "well integrity", "well intervention")) &&
                    !containsAnyTerm(cleanTitle, PRODUCTION_COMMON_EXCLUDED)

            TradeGroup.PRODUCTION_RESERVOIR ->
                containsAnyTerm(cleanTitle, listOf("reservoir", "petroleum", "petrophysic", "subsurface", "production engineer")) &&
                    !containsAnyTerm(cleanTitle, PRODUCTION_COMMON_EXCLUDED)

            TradeGroup.PRODUCTION_PROCESS ->
                containsAnyTerm(cleanTitle, listOf("process engineer", "process specialist", "facilities engineer", "production engineer")) &&
                    !containsAnyTerm(cleanTitle, PRODUCTION_COMMON_EXCLUDED)

            TradeGroup.PRODUCTION_OPERATOR ->
                containsAnyTerm(cleanTitle, listOf("production operator", "plant operator", "field operator", "process operator", "control room operator", "gathering station", "wellpad", "cpf operator")) &&
                    !containsAnyTerm(cleanTitle, PRODUCTION_COMMON_EXCLUDED)

            TradeGroup.LOGISTICS_CAMP ->
                containsAnyTerm(cleanTitle, listOf("camp boss", "catering", "steward", "camp manager", "housekeeping", "hospitality")) &&
                    !containsAnyTerm(cleanTitle, LOGISTICS_COMMON_EXCLUDED)

            TradeGroup.LOGISTICS_STORE ->
                containsAnyTerm(cleanTitle, listOf("storekeeper", "warehouse", "materials", "inventory", "stock")) &&
                    !containsAnyTerm(cleanTitle, LOGISTICS_COMMON_EXCLUDED)

            TradeGroup.LOGISTICS_CRANE_DRIVER ->
                containsAnyTerm(cleanTitle, listOf("crane", "driver", "lifting", "rigger", "banksman", "forklift", "heavy vehicle", "truck")) &&
                    !containsAnyTerm(cleanTitle, LOGISTICS_COMMON_EXCLUDED)

            TradeGroup.LOGISTICS_ADMIN_HR ->
                containsAnyTerm(cleanTitle, listOf("admin", "hr", "human resources", "personnel", "crew coordinator", "mobilization", "logistics coordinator")) &&
                    !containsAnyTerm(cleanTitle, LOGISTICS_COMMON_EXCLUDED)

            TradeGroup.CUSTOM -> matchesCustomSpecialty(cleanTitle, cleanSpecialty)
        }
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

        // Check whether the user explicitly asked for a specific title qualifier (e.g., "Assistant Driller")
        val userExplicitlyWantsAssistant = containsTerm(specLower, "assistant") || containsTerm(specLower, "asst")
        val userExplicitlyWantsJunior = containsAnyTerm(specLower, listOf("junior", "jr", "trainee", "intern", "apprentice"))

        // Case A: Junior / entry-level candidate (0–3 yrs, or blank years with junior specialty)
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

        // Case B: Senior / Chief candidate (8+ yrs, or blank years with senior/chief specialty)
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

        // Case C: Mid-level candidate (4–7 yrs)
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
            // Electrical & Automation (check before mechanical/general!)
            containsAnyTerm(
                s,
                listOf(
                    "electrician", "electrical", "e&i", "scr", "vfd", "switchgear",
                    "power generation", "high voltage", "compex", "plc", "scada",
                    "dcs", "automation", "instrumentation", "instrument", "i&c",
                    "control engineer", "électricien", "électrique", "automatisme",
                    "كهربائي", "كهرباء", "أتمتة"
                )
            ) -> TradeGroup.ELECTRICAL_AUTOMATION

            // HSE / First Aid / Medic
            containsAnyTerm(s, listOf("medic", "paramedic", "first aid", "rig nurse", "طبيب", "ممرض")) ->
                TradeGroup.HSE_MEDIC
            containsAnyTerm(
                s,
                listOf("hse", "ehs", "hsse", "qhse", "safety", "nebosh", "iosh", "sécurité", "سلامة")
            ) -> TradeGroup.HSE_GENERAL

            // Drilling Crew & Fluids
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

            // Mechanical & Maintenance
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

            // Production & Reservoir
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

            // Logistics & Support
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
