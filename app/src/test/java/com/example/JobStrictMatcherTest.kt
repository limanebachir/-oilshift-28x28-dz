package com.example

import com.example.model.CareerProfile
import com.example.model.JobMatch
import com.example.model.JobStrictMatcher
import com.example.model.TargetRegion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JobStrictMatcherTest {

    private fun makeJob(
        id: String,
        title: String,
        location: String = "Abu Dhabi, UAE",
        summary: String = "",
        company: String = "ADNOC Drilling",
        tags: List<String> = emptyList(),
        score: Int = 80
    ) = JobMatch(
        id = id,
        title = title,
        company = company,
        location = location,
        rotation = "28/28",
        source = "Rigzone",
        matchScore = score,
        salaryRange = "Competitive",
        tags = tags,
        summary = summary,
        tailoredBullets = emptyList(),
        coverLetter = ""
    )

    @Test
    fun chiefElectrician_onlyShowsElectricalAutomationTrades() {
        val jobs = listOf(
            makeJob("e1", "Chief Electrician", summary = "SCR/VFD maintenance on offshore rig"),
            makeJob("e2", "Rig Electrician", summary = "High voltage switchgear and ATEX"),
            makeJob("e3", "PLC / SCADA Automation Technician", summary = "Rig control loops"),
            makeJob("e4", "Instrumentation & Control Engineer", summary = "DCS calibration"),
            makeJob("e5", "Power Generation Electrical Specialist", summary = "Switchgear"),
            makeJob("b1", "Rig Mechanic", summary = "CAT diesel engines"),
            makeJob("b2", "Turbine Mechanic", summary = "Solar gas turbine maintenance"),
            makeJob("b3", "HSE Officer", summary = "NEBOSH offshore safety"),
            makeJob("b4", "Driller", summary = "IWCF well control"),
            makeJob("b5", "Toolpusher", summary = "Rig operations"),
            makeJob("b6", "Welder / Pipefitter", summary = "Offshore piping"),
            makeJob("b7", "Crane Operator", summary = "Heavy lifting"),
            makeJob("b8", "Production Operator", summary = "CPF monitoring")
        )

        val matched = JobStrictMatcher.filterAndRank(
            jobs = jobs,
            profile = CareerProfile(specialty = "Chief Electrician", yearsExperience = "10", targetRegion = TargetRegion.ALL)
        )
        val ids = matched.map { it.id }.toSet()
        assertEquals(setOf("e1", "e2", "e3", "e4", "e5"), ids)
    }

    @Test
    fun seniorExperience_filtersOutJuniorTraineeInternAssistantAndLowCapRoles() {
        val jobs = listOf(
            makeJob("keep_chief", "Chief Electrician", summary = "Lead electrical crew on land rig"),
            makeJob("keep_sr", "Senior Rig Electrician", summary = "Requires 8+ years offshore experience"),
            makeJob("keep_unspecified", "Rig Electrician", summary = "Maintain SCR drives and generators"),
            makeJob("drop_jr", "Junior Rig Electrician", summary = "Entry electrical support"),
            makeJob("drop_trainee", "Electrician Trainee", summary = "Training program"),
            makeJob("drop_intern", "Electrical Engineering Intern", summary = "Summer internship"),
            makeJob("drop_asst", "Assistant Electrician", summary = "Assist rig electrician"),
            makeJob("drop_cap", "Rig Electrician", summary = "Looking for 0-2 years of experience in oilfield")
        )

        val matched = JobStrictMatcher.filterAndRank(
            jobs = jobs,
            profile = CareerProfile(specialty = "Rig Electrician", yearsExperience = "12", targetRegion = TargetRegion.ALL)
        )
        assertEquals(setOf("keep_chief", "keep_sr", "keep_unspecified"), matched.map { it.id }.toSet())
    }

    @Test
    fun juniorExperience_filtersOutSeniorChiefManagerAndHighYearsRoles() {
        val jobs = listOf(
            makeJob("keep_jr", "Junior Rig Electrician", summary = "1-2 years experience"),
            makeJob("keep_plain", "Rig Electrician", summary = "Maintain rig lighting and motors"),
            makeJob("keep_low_range", "Rig Electrician", summary = "0-2 years experience preferred"),
            makeJob("drop_chief", "Chief Electrician", summary = "Lead electrical crew"),
            makeJob("drop_sr", "Senior Rig Electrician", summary = "Offshore jack-up"),
            makeJob("drop_sup", "Electrical Supervisor", summary = "Supervise rig electricians"),
            makeJob("drop_mgr", "Electrical Manager", summary = "Fleet electrical management"),
            makeJob("drop_8plus", "Rig Electrician", summary = "Minimum 8 years offshore drilling experience"),
            makeJob("drop_10plus", "Rig Electrician", summary = "10+ years SCR/VFD experience required")
        )

        val matched = JobStrictMatcher.filterAndRank(
            jobs = jobs,
            profile = CareerProfile(specialty = "Rig Electrician", yearsExperience = "1", targetRegion = TargetRegion.ALL)
        )
        assertEquals(setOf("keep_jr", "keep_plain", "keep_low_range"), matched.map { it.id }.toSet())
    }

    @Test
    fun blankYearsWithSeniorTitle_stillRejectsEntryRoles() {
        val jobs = listOf(
            makeJob("k1", "Chief Electrician"),
            makeJob("k2", "Rig Electrician"),
            makeJob("d1", "Junior Electrician"),
            makeJob("d2", "Electrician Trainee"),
            makeJob("d3", "Assistant Electrician")
        )
        val matched = JobStrictMatcher.filterAndRank(
            jobs = jobs,
            profile = CareerProfile(specialty = "Chief Electrician", yearsExperience = "", targetRegion = TargetRegion.ALL)
        )
        assertEquals(setOf("k1", "k2"), matched.map { it.id }.toSet())
    }

    @Test
    fun assistantDriller_keepsAssistantDrillerButExcludesOtherTrades() {
        val jobs = listOf(
            makeJob("a1", "Assistant Driller", summary = "5+ years rig floor experience"),
            makeJob("a2", "Driller", summary = "IWCF required"),
            makeJob("d1", "Rig Electrician"),
            makeJob("d2", "Rig Mechanic"),
            makeJob("d3", "HSE Officer"),
            makeJob("d4", "Mud Engineer")
        )
        val matched = JobStrictMatcher.filterAndRank(
            jobs = jobs,
            profile = CareerProfile(specialty = "Assistant Driller", yearsExperience = "8", targetRegion = TargetRegion.ALL)
        )
        assertEquals(setOf("a1", "a2"), matched.map { it.id }.toSet())
    }

    @Test
    fun mechanicalAndHse_doNotCrossContaminate() {
        val jobs = listOf(
            makeJob("m1", "Rig Mechanic"),
            makeJob("m2", "Turbine Mechanic"),
            makeJob("e1", "Chief Electrician"),
            makeJob("h1", "HSE Officer / Supervisor"),
            makeJob("d1", "Driller")
        )
        val mech = JobStrictMatcher.filterAndRank(
            jobs,
            CareerProfile(specialty = "Rig Mechanic", yearsExperience = "6", targetRegion = TargetRegion.ALL)
        )
        assertEquals(setOf("m1", "m2"), mech.map { it.id }.toSet())

        val hse = JobStrictMatcher.filterAndRank(
            jobs,
            CareerProfile(specialty = "HSE Officer / Supervisor", yearsExperience = "6", targetRegion = TargetRegion.ALL)
        )
        assertEquals(setOf("h1"), hse.map { it.id }.toSet())
    }

    @Test
    fun regionFiltering_neverDumpsUnrelatedRegions() {
        val gulfOnly = listOf(makeJob("g1", "Rig Electrician", location = "Abu Dhabi, UAE", company = "ADNOC Drilling"))
        val algeriaMatched = JobStrictMatcher.filterAndRank(
            gulfOnly,
            CareerProfile(specialty = "Rig Electrician", yearsExperience = "5", targetRegion = TargetRegion.ALGERIA)
        )
        assertTrue(algeriaMatched.isEmpty())
    }

    @Test
    fun extractYearsRequirement_parsesCommonFormats() {
        assertEquals(
            JobStrictMatcher.YearsRange(8, null),
            JobStrictMatcher.extractYearsRequirement("Requires 8+ years offshore experience")
        )
        assertEquals(
            JobStrictMatcher.YearsRange(0, 2),
            JobStrictMatcher.extractYearsRequirement("Entry level role, 0-2 years experience")
        )
        assertEquals(
            JobStrictMatcher.YearsRange(10, null),
            JobStrictMatcher.extractYearsRequirement("Minimum of 10 years in oil and gas")
        )
        assertEquals(null, JobStrictMatcher.extractYearsRequirement("28/28 rotational shift in Abu Dhabi"))
    }

    @Test
    fun matchesSpecialty_wordBoundaryPreventsPartialFalsePositives() {
        assertFalse(JobStrictMatcher.matchesSpecialty("Turbine Mechanic", "Chief Electrician"))
        assertFalse(JobStrictMatcher.matchesSpecialty("Description Writer", "SCR Technician"))
        assertTrue(JobStrictMatcher.matchesSpecialty("E&I Technician", "Rig Electrician"))
    }

    @Test
    fun chiefElectrician_rejectsReportedNonElectricalAndDirectoryTitles() {
        val jobs = listOf(
            makeJob("bad1", "R&D Mechanical Engineer (Wireline & Perforating)", company = "Halliburton"),
            makeJob("bad2", "HSE, Drilling Jobs in Paramaribo", company = "Rigzone"),
            makeJob("bad3", "Offshore Rig Mechanic (Contract/Rotational)", company = "Rigzone"),
            makeJob("bad4", "Maintenance Professional - Senior", company = "Halliburton"),
            makeJob("bad5", "Power Plant Mechanic", company = "ADNOC"),
            makeJob("bad6", "Search Oil & Gas Jobs with ENI", company = "Rigzone"),
            makeJob("bad7", "Remote Enterprise SDR: Executive Outreach & Pipeline", company = "JobBoard"),
            makeJob("bad8", "Senior Medical Director, Early Pipeline Immunology", company = "Bio"),
            makeJob("bad9", "HSE Electrical Safety Jobs in Qatar", company = "Rigzone"),
            makeJob("bad10", "ATEX Mechanical Inspector", company = "SLB"),
            makeJob("bad11", "Offshore Rig Geologist", company = "Rigzone"),
            makeJob("bad12", "Offshore Scaffolder", company = "ADES"),
            makeJob("ok1", "Rig Electrician", company = "Rigzone"),
            makeJob("ok2", "Chief Electrician", company = "ADNOC Drilling"),
            makeJob("ok3", "Offshore ETR (Electro-Technical Rating)", company = "Transocean"),
            makeJob("ok4", "HV Electrical Supervisor", company = "Nabors"),
            makeJob("ok5", "Electronic Systems Technician", company = "SLB"),
            makeJob("ok6", "Electrical & Mechanical Technician", company = "ENTP")
        )

        val matched = JobStrictMatcher.filterAndRank(
            jobs = jobs,
            profile = CareerProfile(
                specialty = "Chief Electrician",
                yearsExperience = "10",
                targetRegion = TargetRegion.ALL
            )
        )
        assertEquals(
            setOf("ok1", "ok2", "ok3", "ok4", "ok5", "ok6"),
            matched.map { it.id }.toSet()
        )
    }

    @Test
    fun blankSpecialty_returnsEmptyWhenStrictRoleRequired() {
        val jobs = listOf(
            makeJob("e1", "Rig Electrician"),
            makeJob("m1", "Rig Mechanic"),
            makeJob("h1", "HSE Officer")
        )
        val matched = JobStrictMatcher.filterAndRank(
            jobs = jobs,
            profile = CareerProfile(specialty = "", yearsExperience = "8", targetRegion = TargetRegion.ALL),
            requireStrictRoleWhenBlank = true
        )
        assertTrue(matched.isEmpty())
    }
}
