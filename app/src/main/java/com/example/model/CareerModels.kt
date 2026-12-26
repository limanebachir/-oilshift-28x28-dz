package com.example.model

enum class CareerStep {
    WELCOME,
    WIZARD,
    COMMAND_CENTER
}

enum class CareerInnerTab {
    MATCHES,
    CVS,
    TRACKER
}

enum class TargetRegion(val apiValue: String) {
    ALGERIA("Algeria"),
    GULF("Gulf"),
    WORLDWIDE("Worldwide"),
    ALL("All")
}

enum class CareerDepartment {
    DRILLING_CREW,
    ELECTRICAL_AUTOMATION,
    MECHANICAL_MAINTENANCE,
    HSE_SAFETY,
    PRODUCTION_RESERVOIR,
    LOGISTICS_SUPPORT
}

enum class CareerSkillCategory {
    SAFETY_CERTS,
    OPERATIONS,
    TECHNICAL
}

enum class ApplicationStatus(val apiValue: String) {
    SENT("sent"),
    IN_REVIEW("in_review"),
    INTERVIEW("interview");

    companion object {
        fun fromRaw(raw: String?): ApplicationStatus {
            val v = raw?.trim()?.lowercase() ?: return SENT
            return when {
                v.contains("interview") || v.contains("call") || v.contains("shortlist") -> INTERVIEW
                v.contains("review") || v.contains("screen") || v.contains("seen") || v.contains("open") -> IN_REVIEW
                else -> SENT
            }
        }
    }
}

data class RoleDepartmentGroup(
    val department: CareerDepartment,
    val roles: List<String>
)

data class SkillCategoryGroup(
    val category: CareerSkillCategory,
    val skills: List<String>
)

object CareerRolePresets {
    val departmentGroups: List<RoleDepartmentGroup> = listOf(
        RoleDepartmentGroup(
            department = CareerDepartment.DRILLING_CREW,
            roles = listOf(
                "Rig Manager / Toolpusher",
                "Driller",
                "Assistant Driller",
                "Derrickman",
                "Roughneck",
                "Roustabout",
                "Mud Engineer"
            )
        ),
        RoleDepartmentGroup(
            department = CareerDepartment.ELECTRICAL_AUTOMATION,
            roles = listOf(
                "Chief Electrician",
                "Rig Electrician",
                "Electrical Supervisor",
                "Instrumentation & Control Engineer",
                "PLC / Automation Technician"
            )
        ),
        RoleDepartmentGroup(
            department = CareerDepartment.MECHANICAL_MAINTENANCE,
            roles = listOf(
                "Chief Mechanic",
                "Rig Mechanic",
                "Diesel Engine Technician",
                "Hydraulic Technician",
                "Welder / Pipefitter",
                "Maintenance Planner"
            )
        ),
        RoleDepartmentGroup(
            department = CareerDepartment.HSE_SAFETY,
            roles = listOf(
                "HSE Officer / Supervisor",
                "Safety Advisor",
                "First Aid / Medic"
            )
        ),
        RoleDepartmentGroup(
            department = CareerDepartment.PRODUCTION_RESERVOIR,
            roles = listOf(
                "Production Operator",
                "Process Engineer",
                "Petroleum Engineer",
                "Reservoir Engineer",
                "Wellhead Technician",
                "Wireline / Slickline Operator"
            )
        ),
        RoleDepartmentGroup(
            department = CareerDepartment.LOGISTICS_SUPPORT,
            roles = listOf(
                "Rig Medic",
                "Camp Boss",
                "Storekeeper",
                "Driver / Crane Operator",
                "Admin / HR Coordinator"
            )
        )
    )

    val allRoles: List<String> = departmentGroups.flatMap { it.roles }
}

object CareerSkillPresets {
    val categorizedSkills: List<SkillCategoryGroup> = listOf(
        SkillCategoryGroup(
            category = CareerSkillCategory.SAFETY_CERTS,
            skills = listOf(
                "H2S",
                "IWCF",
                "BOSIET",
                "NEBOSH",
                "ATEX",
                "First Aid",
                "LOTO"
            )
        ),
        SkillCategoryGroup(
            category = CareerSkillCategory.OPERATIONS,
            skills = listOf(
                "Onshore",
                "Offshore",
                "28/28 Rotation",
                "Workover",
                "Directional Drilling",
                "Wireline",
                "Slickline"
            )
        ),
        SkillCategoryGroup(
            category = CareerSkillCategory.TECHNICAL,
            skills = listOf(
                "Electrical / SCR",
                "PLC / SCADA",
                "Hydraulics",
                "Diesel Engines",
                "Welding",
                "NDT / Inspection",
                "Mud Engineering",
                "HSE Management",
                "Well Control",
                "Crane Operations"
            )
        )
    )

    val defaultSkills: List<String> = categorizedSkills.flatMap { it.skills }
}

data class CareerProfile(
    val fullName: String = "",
    val email: String = "",
    val linkedInUrl: String = "",
    val specialty: String = "",
    val yearsExperience: String = "",
    val selectedSkills: Set<String> = setOf("H2S", "Onshore", "28/28 Rotation"),
    val targetRegion: TargetRegion = TargetRegion.ALL,
    val cvFileName: String = "",
    val cvRawText: String = "",
    val notesAndPreferences: String = ""
)

data class JobMatch(
    val id: String,
    val title: String,
    val company: String,
    val location: String,
    val rotation: String,
    val source: String,
    val matchScore: Int,
    val salaryRange: String,
    val tags: List<String>,
    val summary: String,
    val tailoredBullets: List<String>,
    val coverLetter: String,
    val applyUrl: String = "",
    val publishedAt: String = "",
    val region: String = "",
    val recruiterEmail: String = "",
    val applyEmail: String = "",
    val applyChannel: String = "web"
)

data class ApplicationRecord(
    val id: String,
    val jobId: String,
    val roleTitle: String,
    val company: String,
    val location: String,
    val sentDate: String,
    val status: ApplicationStatus,
    val replyPreview: String,
    val aiSuggestion: String,
    val applyEmail: String = "",
    val messageId: String = "",
    val threadId: String = "",
    val hasUnreadReply: Boolean = false
)

private data class SampleJobTemplate(
    val id: String,
    val title: String,
    val company: String,
    val region: TargetRegion,
    val location: String,
    val rotation: String,
    val source: String,
    val baseScore: Int,
    val salaryRange: String,
    val tags: List<String>,
    val summary: String,
    val bullets: (expYears: String, skillsText: String) -> List<String>,
    val applyUrl: String
)

object CareerSampleData {

    fun buildMatches(profile: CareerProfile): List<JobMatch> {
        val candidateName = profile.fullName.ifBlank { "Oil & Gas Specialist" }
        val candidateSpecialty = profile.specialty.trim().lowercase()
        val expYears = profile.yearsExperience.ifBlank { "6" }
        val skillsList = profile.selectedSkills.ifEmpty { setOf("H2S", "IWCF", "Onshore", "28/28 Rotation") }
        val skillsText = skillsList.joinToString(", ")
        val notePref = profile.notesAndPreferences.trim()
        val rotationNote = if (notePref.isNotEmpty()) " Alignment note: $notePref." else ""

        val templates = listOf(
            // --- ALGERIA ---
            SampleJobTemplate(
                id = "job_enafor_driller",
                title = "Driller",
                company = "ENAFOR",
                region = TargetRegion.ALGERIA,
                location = "Hassi Messaoud, Algeria",
                rotation = "28/28",
                source = "ENAFOR Careers",
                baseScore = 91,
                salaryRange = "Competitive + Field Allowance",
                tags = listOf("IWCF", "Well Control", "Onshore", "28/28 Rotation"),
                summary = "Operate automated land drilling rigs across southern Algerian fields, supervising Assistant Drillers, Derrickmen, and floor crews under strict well-control standards.",
                bullets = { exp, skills ->
                    listOf(
                        "Over $exp+ years in onshore drilling operations with verified expertise in $skills.",
                        "Executed safe tripping, casing running, and BOP pressure testing with zero Lost Time Incidents (LTI).",
                        "Led multilingual rig-floor crews during high-pressure drilling phases and rig moves across Hassi Messaoud.",
                        "Maintained accurate tour sheets, drilling parameters, and disciplined Relève handovers."
                    )
                },
                applyUrl = "https://www.enafor.dz"
            ),
            SampleJobTemplate(
                id = "job_sonatrach_prod",
                title = "Production Operator",
                company = "Sonatrach",
                region = TargetRegion.ALGERIA,
                location = "Hassi R'Mel / Berkine, Algeria",
                rotation = "28/28",
                source = "Sonatrach Portal",
                baseScore = 90,
                salaryRange = "Competitive Oilfield Package",
                tags = listOf("H2S", "PLC / SCADA", "Onshore", "LOTO"),
                summary = "Monitor gas/oil separation trains, wellhead manifolds, compressors, and SCADA control panels to achieve safe daily production targets.",
                bullets = { exp, skills ->
                    listOf(
                        "$exp+ years operating central processing facilities (CPF), wellpads, and gathering stations ($skills).",
                        "Performed safe start-up/shutdown sequences, gas sampling, and LOTO isolations for maintenance teams.",
                        "Rapidly identified process upsets on SCADA/DCS trends, minimizing flaring and unplanned deferments.",
                        "Champions Permit-to-Work (PTW) compliance and H2S emergency readiness during rotational shifts."
                    )
                },
                applyUrl = "https://sonatrach.com"
            ),
            SampleJobTemplate(
                id = "job_entp_mech",
                title = "Rig Mechanic",
                company = "ENTP",
                region = TargetRegion.ALGERIA,
                location = "In Amenas / Hassi Messaoud, Algeria",
                rotation = "28/28",
                source = "ENTP Recruitment",
                baseScore = 88,
                salaryRange = "Competitive + Rotational Bonus",
                tags = listOf("Diesel Engines", "Hydraulics", "Onshore", "28/28 Rotation"),
                summary = "Lead preventive and corrective maintenance on CAT diesel engines, triplex mud pumps, drawworks, and rig hydraulic systems.",
                bullets = { exp, skills ->
                    listOf(
                        "$exp+ years maintaining heavy drilling machinery including mud pumps, top drives, and diesel gensets ($skills).",
                        "Reduced unplanned mechanical downtime through scheduled oil sampling, vibration checks, and spares planning.",
                        "Diagnosed high-pressure hydraulic circuits, torque converters, and pneumatic clutches in desert heat.",
                        "Worked seamlessly with Toolpushers and Electricians to complete fast, incident-free rig moves."
                    )
                },
                applyUrl = "https://www.entp.dz"
            ),
            SampleJobTemplate(
                id = "job_engcb_hse",
                title = "HSE Officer / Supervisor",
                company = "ENGCB",
                region = TargetRegion.ALGERIA,
                location = "Ouargla / Adrar, Algeria",
                rotation = "28/28",
                source = "LinkedIn Jobs",
                baseScore = 89,
                salaryRange = "Competitive HSE Package",
                tags = listOf("NEBOSH", "H2S", "HSE Management", "First Aid"),
                summary = "Oversee field HSE compliance, daily Toolbox Talks, Permit-to-Work audits, and emergency drills on oilfield construction and wellpad projects.",
                bullets = { exp, skills ->
                    listOf(
                        "$exp+ years enforcing oilfield HSE systems, PTW audits, and risk assessments ($skills).",
                        "Facilitated daily safety briefings, STOP/observation programs, and H2S evacuation drills with high crew engagement.",
                        "Investigated near-misses using root-cause analysis and closed corrective actions ahead of target dates.",
                        "Maintained full compliance with Algerian regulatory standards and operator safety directives."
                    )
                },
                applyUrl = "https://www.engcb.dz"
            ),
            SampleJobTemplate(
                id = "job_ensp_wireline",
                title = "Wireline / Slickline Operator",
                company = "ENSP",
                region = TargetRegion.ALGERIA,
                location = "Hassi Messaoud, Algeria",
                rotation = "28/28",
                source = "ENSP Careers",
                baseScore = 86,
                salaryRange = "Competitive + Field Bonus",
                tags = listOf("Wireline", "Slickline", "Well Control", "H2S"),
                summary = "Execute cased-hole slickline and wireline interventions including plug setting, downhole gauge runs, and wellhead pressure control rigging.",
                bullets = { exp, skills ->
                    listOf(
                        "$exp+ years supporting live-well wireline and slickline intervention campaigns ($skills).",
                        "Rigged up lubricators, BOP stacks, and pressure-control equipment safely for high-pressure gas wells.",
                        "Collected accurate bottom-hole pressure/temperature data and supported fishing operations under tight schedules.",
                        "Zero-incident track record executing wellsite JSA and hazardous-zone checks."
                    )
                },
                applyUrl = "https://www.ensp.dz"
            ),

            // --- GULF ---
            SampleJobTemplate(
                id = "job_adnoc_elec",
                title = "Rig Electrician",
                company = "ADNOC Drilling",
                region = TargetRegion.GULF,
                location = "Abu Dhabi, UAE (Onshore)",
                rotation = "28/28",
                source = "LinkedIn Jobs",
                baseScore = 92,
                salaryRange = "$6,800 – $8,600 / mo tax-free",
                tags = listOf("Electrical / SCR", "ATEX", "H2S", "Onshore"),
                summary = "Maintain SCR/VFD drives, top-drive power systems, generators, and Ex/ATEX hazardous-area electrical equipment on desert land rigs.",
                bullets = { exp, skills ->
                    listOf(
                        "$exp+ years supporting automated drilling rigs with strong command of $skills.",
                        "Cut electrical NPT by performing proactive insulation checks, switchgear servicing, and generator synchronization.",
                        "Delivered strict compliance with ADNOC HSE, Permit-to-Work (PTW), LOTO, and ATEX Zone 1/2 inspections.",
                        "Collaborated across multinational crews to ensure smooth 28/28 Relève handovers."
                    )
                },
                applyUrl = "https://www.adnocdrilling.ae"
            ),
            SampleJobTemplate(
                id = "job_adc_asst_driller",
                title = "Assistant Driller",
                company = "Arabian Drilling",
                region = TargetRegion.GULF,
                location = "Dammam / Ghawar, KSA",
                rotation = "28/28",
                source = "RigZone",
                baseScore = 90,
                salaryRange = "$5,900 – $7,500 / mo",
                tags = listOf("IWCF", "Well Control", "Onshore", "H2S"),
                summary = "Assist the Driller with cyber-base operations, BOP drills, floor safety leadership, and tubular handling across Aramco-contracted rigs.",
                bullets = { exp, skills ->
                    listOf(
                        "$exp+ years in high-spec rig floor operations backed by $skills.",
                        "Supervised Roughnecks and Derrickmen during casing runs, tripping, and directional drilling operations.",
                        "Participated actively in kick-detection drills and well-control readiness verified by IWCF standards.",
                        "Maintained disciplined housekeeping, dropped-object checks, and shift handover accuracy."
                    )
                },
                applyUrl = "https://www.arabian-drilling.com"
            ),
            SampleJobTemplate(
                id = "job_ades_hse",
                title = "HSE Officer / Supervisor",
                company = "ADES",
                region = TargetRegion.GULF,
                location = "Al Khobar / Offshore Gulf",
                rotation = "28/28",
                source = "GulfTalent",
                baseScore = 89,
                salaryRange = "$6,200 – $7,800 / mo",
                tags = listOf("BOSIET", "NEBOSH", "Offshore", "HSE Management"),
                summary = "Lead offshore jack-up rig safety culture, permit audits, lifting plan verification, and emergency response team drills.",
                bullets = { exp, skills ->
                    listOf(
                        "$exp+ years advancing zero-incident offshore & onshore safety performance ($skills).",
                        "Led lifeboat, fire-fighting, man-overboard, and H2S emergency response drills for 90+ POB crews.",
                        "Audited lifting & crane operations, confined-space entries, and working-at-height permits daily.",
                        "Partnered with OIM and Drilling Superintendents to close third-party safety audit actions promptly."
                    )
                },
                applyUrl = "https://www.adesgroup.com"
            ),
            SampleJobTemplate(
                id = "job_aramco_process",
                title = "Process Engineer",
                company = "Saudi Aramco",
                region = TargetRegion.GULF,
                location = "Dhahran / Abqaiq, KSA",
                rotation = "28/28",
                source = "Aramco Careers",
                baseScore = 87,
                salaryRange = "$7,800 – $9,800 / mo tax-free",
                tags = listOf("Onshore", "HSE Management", "PLC / SCADA", "NDT / Inspection"),
                summary = "Optimize oil and gas stabilization units, debottlenecking studies, HAZOP reviews, and reliability programs across major field assets.",
                bullets = { exp, skills ->
                    listOf(
                        "$exp+ years supporting upstream processing facilities and turnaround planning ($skills).",
                        "Participated in HAZOP/SIL workshops and root-cause troubleshooting to elevate asset throughput and safety.",
                        "Coordinated with operations and maintenance teams to close integrity and inspection recommendations.",
                        "Translated live SCADA trend analysis into actionable energy-efficiency and reliability improvements."
                    )
                },
                applyUrl = "https://www.aramco.com/careers"
            ),

            // --- WORLDWIDE ---
            SampleJobTemplate(
                id = "job_slb_mud",
                title = "Mud Engineer",
                company = "SLB",
                region = TargetRegion.WORLDWIDE,
                location = "Doha / Global Mobility",
                rotation = "28/28",
                source = "SLB Careers",
                baseScore = 89,
                salaryRange = "$7,000 – $8,800 / mo",
                tags = listOf("Mud Engineering", "Directional Drilling", "Offshore", "BOSIET"),
                summary = "Formulate and monitor water- and oil-based drilling fluids on HPHT and directional wells across international land and offshore basins.",
                bullets = { exp, skills ->
                    listOf(
                        "$exp+ years optimizing drilling fluid rheology, mud weight, and solids-control efficiency ($skills).",
                        "Minimized stuck-pipe and lost-circulation risks via rapid rig-site lab testing and proactive pill treatments.",
                        "Prepared accurate daily mud recaps, chemical inventories, and post-well engineering lessons learned.",
                        "Collaborated seamlessly with Drilling Engineers, Company Men, and Derrickmen on international rotations."
                    )
                },
                applyUrl = "https://careers.slb.com"
            ),
            SampleJobTemplate(
                id = "job_halliburton_wellhead",
                title = "Wellhead Technician",
                company = "Halliburton",
                region = TargetRegion.WORLDWIDE,
                location = "Aberdeen / North Africa Pool",
                rotation = "28/28",
                source = "Halliburton Careers",
                baseScore = 88,
                salaryRange = "$6,500 – $8,200 / mo",
                tags = listOf("Workover", "Well Control", "Hydraulics", "IWCF"),
                summary = "Install, pressure-test, and service surface wellhead assemblies, Christmas trees, and valve actuators across global workover fleets.",
                bullets = { exp, skills ->
                    listOf(
                        "$exp+ years servicing surface wellheads, X-mas trees, and high-pressure valves ($skills).",
                        "Completed safe rig-up, torqueing, and hydrostatic testing in line with API 6A and client well-integrity specs.",
                        "Diagnosed hydraulic seal leaks and actuator faults rapidly during critical completion/workover operations.",
                        "Delivered clear service tickets and defect reports for international asset teams."
                    )
                },
                applyUrl = "https://jobs.halliburton.com"
            ),
            SampleJobTemplate(
                id = "job_nabors_ic",
                title = "Instrumentation & Control Engineer",
                company = "Nabors",
                region = TargetRegion.WORLDWIDE,
                location = "Muscat / International",
                rotation = "28/28",
                source = "EnergyJobline",
                baseScore = 87,
                salaryRange = "$6,800 – $8,400 / mo",
                tags = listOf("PLC / SCADA", "ATEX", "Onshore", "28/28 Rotation"),
                summary = "Maintain automated drilling control loops, cyber-chair instrumentation, PLC networks, and hazardous-area sensors across SmartRig fleets.",
                bullets = { exp, skills ->
                    listOf(
                        "$exp+ years troubleshooting rig instrumentation, PLC racks, and SCADA telemetry ($skills).",
                        "Calibrated pressure, torque, gas, and flow transmitters to safeguard well-control accuracy.",
                        "Maintained complete loop diagrams, Ex-equipment registers, and preventive maintenance logs.",
                        "Ready for rapid international mobilization across Gulf, North Africa, and global basins."
                    )
                },
                applyUrl = "https://www.nabors.com"
            ),
            SampleJobTemplate(
                id = "job_kca_crane",
                title = "Driver / Crane Operator",
                company = "KCA Deutag",
                region = TargetRegion.WORLDWIDE,
                location = "Basra / International Pool",
                rotation = "28/28",
                source = "KCA Deutag Portal",
                baseScore = 85,
                salaryRange = "$5,400 – $6,900 / mo",
                tags = listOf("Crane Operations", "Onshore", "H2S", "LOTO"),
                summary = "Execute safe heavy-lifting operations, tubular transfers, and rig-move transport across high-spec land drilling locations.",
                bullets = { exp, skills ->
                    listOf(
                        "$exp+ years executing critical lifts, rig-move hauls, and yard logistics safely ($skills).",
                        "Verified load charts, rigging gear inspections, and lift-plan sign-offs prior to every hoist.",
                        "Maintained spotless incident record coordinating banksmen, Roustabouts, and Night Pushers.",
                        "Performed daily pre-use mechanical checks and hydraulic fault reporting on mobile cranes."
                    )
                },
                applyUrl = "https://www.kcadeutag.com"
            )
        )

        val filtered = when (profile.targetRegion) {
            TargetRegion.ALGERIA -> templates.filter { it.region == TargetRegion.ALGERIA }
            TargetRegion.GULF -> templates.filter { it.region == TargetRegion.GULF }
            TargetRegion.WORLDWIDE -> templates.filter { it.region == TargetRegion.WORLDWIDE }
            TargetRegion.ALL -> templates
        }

        val normalizedSelectedSkills = skillsList.map { it.lowercase() }.toSet()

        return filtered.map { t ->
            val titleTokens = t.title.lowercase().split(" ", "/", "-", "&").filter { it.length >= 3 }
            val specialtyMatch = candidateSpecialty.isNotBlank() && (
                t.title.lowercase().contains(candidateSpecialty) ||
                    candidateSpecialty.contains(t.title.lowercase()) ||
                    titleTokens.any { candidateSpecialty.contains(it) }
                )
            val skillOverlapCount = t.tags.count { tag ->
                tag.lowercase() in normalizedSelectedSkills ||
                    normalizedSelectedSkills.any { sel ->
                        tag.lowercase().contains(sel) || sel.contains(tag.lowercase())
                    }
            }
            val boostedScore = (t.baseScore +
                (if (specialtyMatch) 6 else 0) +
                skillOverlapCount * 2
                ).coerceIn(72, 98)

            JobMatch(
                id = t.id,
                title = t.title,
                company = t.company,
                location = t.location,
                rotation = t.rotation,
                source = t.source,
                matchScore = boostedScore,
                salaryRange = t.salaryRange,
                tags = t.tags,
                summary = t.summary,
                tailoredBullets = t.bullets(expYears, skillsText),
                coverLetter = buildCoverLetter(
                    candidateName = candidateName,
                    email = profile.email,
                    linkedInUrl = profile.linkedInUrl,
                    company = t.company,
                    role = t.title,
                    location = t.location,
                    rotation = t.rotation,
                    expYears = expYears,
                    skillsText = skillsText,
                    extraNote = rotationNote
                ),
                applyUrl = t.applyUrl
            )
        }.sortedByDescending { it.matchScore }
    }

    fun buildTracker(matches: List<JobMatch>): List<ApplicationRecord> {
        val today = ShiftDate.today()
        val first = matches.getOrNull(0)
        val second = matches.getOrNull(1)
        val third = matches.getOrNull(2)
        val records = mutableListOf<ApplicationRecord>()
        if (first != null) {
            records.add(
                ApplicationRecord(
                    id = "app_1",
                    jobId = first.id,
                    roleTitle = first.title,
                    company = first.company,
                    location = first.location,
                    sentDate = today.plusDays(-2).toIsoString(),
                    status = ApplicationStatus.INTERVIEW,
                    replyPreview = "Dear Candidate, our Operations HR team shortlisted your profile for a 30-minute technical interview covering ${first.title} field duties and HSE readiness.",
                    aiSuggestion = "Confirm your leave window availability and prepare concise examples of safe operations, teamwork, and troubleshooting."
                )
            )
        }
        if (second != null) {
            records.add(
                ApplicationRecord(
                    id = "app_2",
                    jobId = second.id,
                    roleTitle = second.title,
                    company = second.company,
                    location = second.location,
                    sentDate = today.plusDays(-5).toIsoString(),
                    status = ApplicationStatus.IN_REVIEW,
                    replyPreview = "Thank you for applying to ${second.company}. Your tailored CV is currently under review by the Field Operations Supervisor.",
                    aiSuggestion = "Keep scanned copies of your valid safety certifications (H2S, IWCF/BOSIET/NEBOSH) and work certificates ready."
                )
            )
        }
        if (third != null) {
            records.add(
                ApplicationRecord(
                    id = "app_3",
                    jobId = third.id,
                    roleTitle = third.title,
                    company = third.company,
                    location = third.location,
                    sentDate = today.plusDays(-7).toIsoString(),
                    status = ApplicationStatus.SENT,
                    replyPreview = "Application submitted with your tailored CV and English cover letter. Awaiting recruiter response.",
                    aiSuggestion = "Follow up politely in 5–7 business days highlighting your readiness for ${third.rotation} rotation mobilization."
                )
            )
        }
        return records
    }

    private fun buildCoverLetter(
        candidateName: String,
        email: String = "",
        linkedInUrl: String = "",
        company: String,
        role: String,
        location: String,
        rotation: String,
        expYears: String,
        skillsText: String,
        extraNote: String
    ): String {
        val greeting = if (isJobBoardName(company)) {
            "Dear Hiring Team,"
        } else {
            "Dear Hiring Team at $company,"
        }
        val orgPossessive = if (isJobBoardName(company)) {
            "your organization's"
        } else {
            "$company's"
        }
        val base = """
$greeting

I am writing to express my strong interest in the $role position based in $location ($rotation rotation). With over $expYears years of hands-on oilfield experience, I bring disciplined operational reliability, strong safety awareness, and consistent field performance under demanding conditions.

My core strengths and certifications include: $skillsText. Throughout my career, I have prioritized safe Permit-to-Work execution, clear team communication, and efficient problem resolution during critical drilling, production, and maintenance activities.

I thrive in structured rotational environments ($rotation), maintain thorough Relève handovers, and collaborate effectively across multinational Oil & Gas crews.$extraNote

Thank you for your time and consideration. Please find my tailored CV highlights attached, and I would welcome the opportunity to discuss how my background supports $orgPossessive ongoing operations.

Best regards,
$candidateName
""".trimIndent()
        return CareerTextFormatter.appendContactSignature(base, email, linkedInUrl)
    }
}

private val JOB_BOARD_NAMES = listOf(
    "linkedin",
    "google",
    "jooble",
    "careerjet",
    "rigzone",
    "energyjobline",
    "optioncarriere",
    "indeed",
    "glassdoor",
    "adzuna",
    "worldwide",
    "unknown"
)

/**
 * Returns true when the company field is blank or represents a job board / aggregator / placeholder
 * rather than an actual hiring employer.
 */
fun isJobBoardName(company: String): Boolean {
    val normalized = company.trim().lowercase()
    if (normalized.isEmpty()) return true
    val compact = normalized.replace(Regex("""\s+"""), "")
    return JOB_BOARD_NAMES.any { board ->
        normalized.contains(board) || compact.contains(board)
    }
}

object CareerTextFormatter {

    fun sanitizeTailoredBullets(bullets: List<String>, company: String): List<String> {
        val trimmedCompany = company.trim()
        if (!isJobBoardName(trimmedCompany) || trimmedCompany.isEmpty()) return bullets

        val escapedCompany = Regex.escape(trimmedCompany)
        val atCompanyPattern = Regex("""\s+at\s+$escapedCompany(?=[.,;:!\s]|$)""", RegexOption.IGNORE_CASE)
        val spacesBeforePunct = Regex("""\s+([.,;:!])""")
        val multiSpaces = Regex(""" {2,}""")

        return bullets.map { bullet ->
            bullet
                .replace(atCompanyPattern, "")
                .replace(spacesBeforePunct, "$1")
                .replace(multiSpaces, " ")
                .trim()
        }
    }

    private val EMAIL_REGEX = Regex("""[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}""")

    fun sanitizeCoverLetter(
        coverLetter: String,
        company: String,
        candidateName: String,
        email: String = "",
        linkedInUrl: String = ""
    ): String {
        val withCandidate = coverLetter.replace("OilShift Candidate", candidateName)
        val trimmedCompany = company.trim()
        val cleaned = if (withCandidate.isBlank() || !isJobBoardName(trimmedCompany) || trimmedCompany.isEmpty()) {
            withCandidate
        } else {
            val escapedCompany = Regex.escape(trimmedCompany)
            val greetingPattern = Regex("""Dear Hiring Team at\s+$escapedCompany\s*,""", RegexOption.IGNORE_CASE)
            val contributePattern = Regex("""contribute to\s+$escapedCompany(?=[.,;:!\s]|$)""", RegexOption.IGNORE_CASE)
            val supportsPattern = Regex("""(supports?)\s+$escapedCompany's""", RegexOption.IGNORE_CASE)
            val roleAtPattern = Regex("""\s+at\s+$escapedCompany(?=[.,;:!\s]|$)""", RegexOption.IGNORE_CASE)
            val multiSpaces = Regex(""" {2,}""")

            withCandidate
                .replace(greetingPattern, "Dear Hiring Team,")
                .replace(contributePattern, "contribute to your organization")
                .replace(supportsPattern, "$1 your organization's")
                .replace(roleAtPattern, "")
                .replace(multiSpaces, " ")
                .trim()
        }
        if (cleaned.isBlank()) return ""
        return appendContactSignature(cleaned, email, linkedInUrl)
    }

    fun buildDefaultCoverLetter(
        company: String,
        roleTitle: String,
        location: String,
        rotation: String,
        expYears: String,
        skillsText: String,
        candidateName: String,
        email: String = "",
        linkedInUrl: String = ""
    ): String {
        val greeting = if (isJobBoardName(company)) "Dear Hiring Team," else "Dear Hiring Team at $company,"
        val target = if (isJobBoardName(company)) "your organization" else company.trim()
        val base = "$greeting\n\nI am writing to apply for the $roleTitle role ($location | $rotation). With $expYears+ years of Oil & Gas and industrial experience covering $skillsText, I would welcome the opportunity to contribute to $target.\n\nBest regards,\n$candidateName"
        return appendContactSignature(base, email, linkedInUrl)
    }

    fun appendContactSignature(
        coverLetter: String,
        email: String,
        linkedInUrl: String
    ): String {
        val trimmedEmail = email.trim()
        val trimmedLinkedIn = linkedInUrl.trim()
        val lines = mutableListOf<String>()
        if (trimmedEmail.isNotEmpty() && !coverLetter.contains(trimmedEmail, ignoreCase = true)) {
            lines.add("Email: $trimmedEmail")
        }
        if (trimmedLinkedIn.isNotEmpty() && !coverLetter.contains(trimmedLinkedIn, ignoreCase = true)) {
            lines.add("LinkedIn: $trimmedLinkedIn")
        }
        return if (lines.isEmpty()) {
            coverLetter.trimEnd()
        } else {
            coverLetter.trimEnd() + "\n" + lines.joinToString("\n")
        }
    }

    fun buildCvContactHeader(
        candidateName: String,
        email: String,
        linkedInUrl: String
    ): String {
        val lines = mutableListOf<String>()
        val name = candidateName.trim()
        if (name.isNotEmpty()) lines.add(name)
        val contactParts = buildList {
            email.trim().takeIf { it.isNotEmpty() }?.let { add("Email: $it") }
            linkedInUrl.trim().takeIf { it.isNotEmpty() }?.let { add("LinkedIn: $it") }
        }
        if (contactParts.isNotEmpty()) {
            lines.add(contactParts.joinToString(" | "))
        }
        return lines.joinToString("\n")
    }

    fun extractEmailAddress(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val candidate = if (trimmed.startsWith("mailto:", ignoreCase = true)) {
            trimmed.substringAfter(':').substringBefore('?')
        } else {
            trimmed
        }
        return EMAIL_REGEX.find(candidate)?.value.orEmpty()
    }

    fun resolveRecruiterEmail(job: JobMatch): String {
        return extractEmailAddress(job.applyEmail)
            .ifBlank { extractEmailAddress(job.recruiterEmail) }
            .ifBlank {
                if (job.applyUrl.trim().startsWith("mailto:", ignoreCase = true)) {
                    extractEmailAddress(job.applyUrl)
                } else {
                    ""
                }
            }
            .ifBlank { extractEmailAddress(job.summary) }
    }

    fun resolveApplyChannel(job: JobMatch): String {
        val resolvedEmail = resolveRecruiterEmail(job)
        if (resolvedEmail.isNotEmpty()) return "email"
        val channel = job.applyChannel.trim().lowercase()
        if (channel == "email" || channel == "linkedin" || channel == "web") return channel
        if (job.applyUrl.contains("linkedin.com", ignoreCase = true)) return "linkedin"
        return "web"
    }

    fun buildMailtoUriString(
        recruiterEmail: String,
        subject: String,
        body: String
    ): String {
        val encodedSubject = java.net.URLEncoder.encode(subject, "UTF-8").replace("+", "%20")
        val encodedBody = java.net.URLEncoder.encode(body, "UTF-8").replace("+", "%20")
        return "mailto:${recruiterEmail.trim()}?subject=$encodedSubject&body=$encodedBody"
    }
}

object LiveJobFeedProcessor {

    const val MIN_LIVE_MATCH_SCORE = 80

    val GULF_KEYWORDS: List<String> = listOf(
        "uae", "dubai", "abu dhabi", "sharjah",
        "saudi", "ksa", "riyadh", "jeddah", "dammam", "khobar",
        "qatar", "doha", "kuwait", "oman", "muscat",
        "bahrain", "manama", "gcc", "middle east", "arabian gulf", "gulf"
    )

    private val GULF_KEYWORD_REGEX = Regex(
        """\b(?:${GULF_KEYWORDS.joinToString("|") { Regex.escape(it) }})\b""",
        RegexOption.IGNORE_CASE
    )

    private val ISO_OFFSET_COLON_REGEX = Regex("""([+-]\d{2}):(\d{2})$""")

    /**
     * Returns true ONLY when the job's title, location, region, or summary/description
     * contains an explicit Gulf / GCC / Middle East keyword (excluding generic "Worldwide").
     */
    fun isGulfJob(job: JobMatch): Boolean {
        val combined = listOf(job.title, job.location, job.region, job.summary).joinToString(" ")
        return GULF_KEYWORD_REGEX.containsMatchIn(combined)
    }

    /**
     * Filters live feed jobs to match_score >= 80, strictly enforces Gulf/GCC keywords
     * when targetRegion is TargetRegion.GULF, and sorts by published_at descending (newest first),
     * with matchScore descending as tie-breaker.
     */
    fun filterAndSortLiveJobs(
        jobs: List<JobMatch>,
        targetRegion: TargetRegion = TargetRegion.ALL
    ): List<JobMatch> {
        return jobs
            .filter { it.matchScore >= MIN_LIVE_MATCH_SCORE }
            .filter { job ->
                if (targetRegion == TargetRegion.GULF) {
                    isGulfJob(job)
                } else {
                    true
                }
            }
            .sortedWith(
                compareByDescending<JobMatch> { parsePublishedAtEpochMillis(it.publishedAt) }
                    .thenByDescending { it.matchScore }
            )
    }

    /**
     * Parses RFC 1123 RSS timestamps and ISO-8601 timestamps into epoch milliseconds
     * using API-24-compatible SimpleDateFormat (no java.time dependency).
     * Returns Long.MIN_VALUE for blank or unparseable values so they sort last.
     */
    fun parsePublishedAtEpochMillis(raw: String): Long {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return Long.MIN_VALUE

        val normalizedIso = when {
            trimmed.endsWith("Z", ignoreCase = true) -> trimmed.dropLast(1) + "+0000"
            ISO_OFFSET_COLON_REGEX.containsMatchIn(trimmed) ->
                ISO_OFFSET_COLON_REGEX.replace(trimmed, "$1$2")
            else -> trimmed
        }

        val patterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss zzz" to trimmed,
            "EEE, dd MMM yyyy HH:mm:ss Z" to trimmed,
            "EEE, dd MMM yyyy HH:mm zzz" to trimmed,
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ" to normalizedIso,
            "yyyy-MM-dd'T'HH:mm:ssZ" to normalizedIso,
            "yyyy-MM-dd'T'HH:mm:ss" to normalizedIso,
            "yyyy-MM-dd HH:mm:ss" to trimmed,
            "yyyy-MM-dd" to trimmed
        )

        for ((pattern, candidate) in patterns) {
            try {
                val formatter = java.text.SimpleDateFormat(pattern, java.util.Locale.US).apply {
                    isLenient = false
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }
                val parsed = formatter.parse(candidate)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // Try next format
            }
        }
        return Long.MIN_VALUE
    }
}
