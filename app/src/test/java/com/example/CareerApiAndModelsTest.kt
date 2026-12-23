package com.example

import com.example.data.CareerApiClient
import com.example.model.ApplicationStatus
import com.example.model.CareerDepartment
import com.example.model.CareerProfile
import com.example.model.CareerRolePresets
import com.example.model.CareerSampleData
import com.example.model.CareerSkillPresets
import com.example.model.CareerTextFormatter
import com.example.model.TargetRegion
import com.example.model.isJobBoardName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CareerApiAndModelsTest {

    @Test
    fun baseUrlValidation_acceptsHttpAndHttpsAndTrimsSlash() {
        val https = CareerApiClient.normalizeAndValidateBaseUrl("https://jobfinder.example.com/")
        assertTrue(https.isSuccess)
        assertEquals("https://jobfinder.example.com", https.getOrNull())

        val http = CareerApiClient.normalizeAndValidateBaseUrl("http://192.168.1.5:8000///")
        assertTrue(http.isSuccess)
        assertEquals("http://192.168.1.5:8000", http.getOrNull())
    }

    @Test
    fun baseUrlValidation_rejectsNonHttpSchemesAndBlank() {
        assertTrue(CareerApiClient.normalizeAndValidateBaseUrl("").isFailure)
        assertTrue(CareerApiClient.normalizeAndValidateBaseUrl("ftp://example.com").isFailure)
        assertTrue(CareerApiClient.normalizeAndValidateBaseUrl("not a url").isFailure)
    }

    @Test
    fun githubJobsUrl_andCacheBuster_areFormattedSafely() {
        assertEquals(
            "https://raw.githubusercontent.com/limanebachir/-oilshift-28x28-dz/main/data/jobs.json",
            CareerApiClient.GITHUB_JOBS_URL
        )
        assertEquals(
            "https://raw.githubusercontent.com/limanebachir/-oilshift-28x28-dz/main/data/jobs.json?t=123456",
            CareerApiClient.buildCacheBustedUrl(CareerApiClient.GITHUB_JOBS_URL, 123456L)
        )
        assertEquals(
            "https://example.com/jobs.json?x=1&t=789",
            CareerApiClient.buildCacheBustedUrl("https://example.com/jobs.json?x=1", 789L)
        )
    }

    @Test
    fun applicationStatus_mapsRawStringsAccurately() {
        assertEquals(ApplicationStatus.INTERVIEW, ApplicationStatus.fromRaw("Interview scheduled"))
        assertEquals(ApplicationStatus.INTERVIEW, ApplicationStatus.fromRaw("shortlisted"))
        assertEquals(ApplicationStatus.IN_REVIEW, ApplicationStatus.fromRaw("under_review"))
        assertEquals(ApplicationStatus.IN_REVIEW, ApplicationStatus.fromRaw("screening"))
        assertEquals(ApplicationStatus.SENT, ApplicationStatus.fromRaw("sent"))
        assertEquals(ApplicationStatus.SENT, ApplicationStatus.fromRaw(null))
    }

    @Test
    fun roleAndSkillPresets_coverAllDepartmentsAndCategories() {
        assertEquals(6, CareerRolePresets.departmentGroups.size)
        val departments = CareerRolePresets.departmentGroups.map { it.department }.toSet()
        assertTrue(CareerDepartment.DRILLING_CREW in departments)
        assertTrue(CareerDepartment.ELECTRICAL_AUTOMATION in departments)
        assertTrue(CareerDepartment.MECHANICAL_MAINTENANCE in departments)
        assertTrue(CareerDepartment.HSE_SAFETY in departments)
        assertTrue(CareerDepartment.PRODUCTION_RESERVOIR in departments)
        assertTrue(CareerDepartment.LOGISTICS_SUPPORT in departments)
        assertTrue("Driller" in CareerRolePresets.allRoles)
        assertTrue("HSE Officer / Supervisor" in CareerRolePresets.allRoles)
        assertTrue("Rig Mechanic" in CareerRolePresets.allRoles)
        assertTrue("Production Operator" in CareerRolePresets.allRoles)
        assertTrue("Camp Boss" in CareerRolePresets.allRoles)

        assertEquals(3, CareerSkillPresets.categorizedSkills.size)
        assertTrue("H2S" in CareerSkillPresets.defaultSkills)
        assertTrue("BOSIET" in CareerSkillPresets.defaultSkills)
        assertTrue("NEBOSH" in CareerSkillPresets.defaultSkills)
        assertTrue("28/28 Rotation" in CareerSkillPresets.defaultSkills)
        assertTrue("Mud Engineering" in CareerSkillPresets.defaultSkills)
        assertTrue("Crane Operations" in CareerSkillPresets.defaultSkills)
    }

    @Test
    fun sampleData_filtersByRegionAndIncludesAlgerianGulfAndWorldwideCompanies() {
        val allMatches = CareerSampleData.buildMatches(
            CareerProfile(fullName = "Karim", targetRegion = TargetRegion.ALL)
        )
        val companies = allMatches.map { it.company }.toSet()
        listOf(
            "Sonatrach", "ENAFOR", "ENTP", "ENSP", "ENGCB",
            "ADNOC Drilling", "Arabian Drilling", "ADES", "Saudi Aramco",
            "SLB", "Halliburton", "Nabors", "KCA Deutag"
        ).forEach { expected ->
            assertTrue("Expected $expected in ALL matches", expected in companies)
        }

        val algeriaMatches = CareerSampleData.buildMatches(
            CareerProfile(targetRegion = TargetRegion.ALGERIA)
        )
        assertEquals(5, algeriaMatches.size)
        assertTrue(algeriaMatches.any { it.title == "Driller" })
        assertTrue(algeriaMatches.any { it.title == "Production Operator" })

        val gulfMatches = CareerSampleData.buildMatches(
            CareerProfile(targetRegion = TargetRegion.GULF)
        )
        assertEquals(4, gulfMatches.size)

        val worldwideMatches = CareerSampleData.buildMatches(
            CareerProfile(targetRegion = TargetRegion.WORLDWIDE)
        )
        assertEquals(4, worldwideMatches.size)
    }

    @Test
    fun sampleTracker_buildsSentInReviewAndInterviewRecords() {
        val matches = CareerSampleData.buildMatches(
            CareerProfile(fullName = "Karim", specialty = "Driller", targetRegion = TargetRegion.ALL)
        )
        val tracker = CareerSampleData.buildTracker(matches)
        assertEquals(3, tracker.size)
        val statuses = tracker.map { it.status }.toSet()
        assertTrue(ApplicationStatus.INTERVIEW in statuses)
        assertTrue(ApplicationStatus.IN_REVIEW in statuses)
        assertTrue(ApplicationStatus.SENT in statuses)
    }

    @Test
    fun isJobBoardName_identifiesBoardsAndPreservesRealEmployers() {
        listOf(
            "", "   ", "LinkedIn", "LinkedIn Jobs", "Google", "Jooble", "Careerjet",
            "Rigzone", "Energy Jobline", "EnergyJobline", "Optioncarriere DZ",
            "Indeed", "Glassdoor", "Adzuna", "Worldwide", "Unknown"
        ).forEach { name ->
            assertTrue("Expected '$name' to be detected as job board", isJobBoardName(name))
        }

        listOf("ADNOC Drilling", "Sonatrach", "ENAFOR", "ENTP", "SLB", "Halliburton", "Saudi Aramco")
            .forEach { realCompany ->
                assertFalse("Expected '$realCompany' to be kept as real employer", isJobBoardName(realCompany))
            }
    }

    @Test
    fun careerTextFormatter_sanitizesJobBoardNamesInBulletsAndCoverLetter() {
        val rawBullets = listOf(
            "Direct experience aligned with the Chief Electrician role at LinkedIn covering Oil & Gas.",
            "Strong adherence to PTW and LOTO."
        )
        val cleanBullets = CareerTextFormatter.sanitizeTailoredBullets(rawBullets, "LinkedIn")
        assertEquals(
            "Direct experience aligned with the Chief Electrician role covering Oil & Gas.",
            cleanBullets[0]
        )
        assertEquals("Strong adherence to PTW and LOTO.", cleanBullets[1])

        // Real employer stays untouched
        val realBullets = CareerTextFormatter.sanitizeTailoredBullets(
            listOf("Direct experience aligned with the Chief Electrician role at ADNOC Drilling covering Oil & Gas."),
            "ADNOC Drilling"
        )
        assertEquals(
            "Direct experience aligned with the Chief Electrician role at ADNOC Drilling covering Oil & Gas.",
            realBullets[0]
        )

        val rawCover = "Dear Hiring Team at LinkedIn,\n\nI would welcome the opportunity to contribute to LinkedIn.\n\nBest regards,\nOilShift Candidate"
        val cleanCover = CareerTextFormatter.sanitizeCoverLetter(rawCover, "LinkedIn", "Limane Bachir")
        assertTrue(cleanCover.startsWith("Dear Hiring Team,"))
        assertTrue(cleanCover.contains("contribute to your organization."))
        assertFalse(cleanCover.contains("LinkedIn"))
        assertTrue(cleanCover.endsWith("Limane Bachir"))

        val defaultBoardCover = CareerTextFormatter.buildDefaultCoverLetter(
            company = "Jooble",
            roleTitle = "Rig Electrician",
            location = "Abu Dhabi",
            rotation = "28/28",
            expYears = "10",
            skillsText = "SCR, ATEX",
            candidateName = "Limane Bachir"
        )
        assertTrue(defaultBoardCover.startsWith("Dear Hiring Team,"))
        assertTrue(defaultBoardCover.contains("contribute to your organization."))
        assertFalse(defaultBoardCover.contains("Jooble"))

        val defaultRealCover = CareerTextFormatter.buildDefaultCoverLetter(
            company = "ENAFOR",
            roleTitle = "Rig Electrician",
            location = "Hassi Messaoud",
            rotation = "28/28",
            expYears = "10",
            skillsText = "SCR, ATEX",
            candidateName = "Limane Bachir"
        )
        assertTrue(defaultRealCover.startsWith("Dear Hiring Team at ENAFOR,"))
        assertTrue(defaultRealCover.contains("contribute to ENAFOR."))
    }
}
