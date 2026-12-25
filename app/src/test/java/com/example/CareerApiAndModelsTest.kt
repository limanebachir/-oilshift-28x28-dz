package com.example

import com.example.data.CareerApiClient
import com.example.model.ApplicationStatus
import com.example.model.CareerDepartment
import com.example.model.CareerProfile
import com.example.model.CareerRolePresets
import com.example.model.CareerSampleData
import com.example.model.CareerSkillPresets
import com.example.model.CareerTextFormatter
import com.example.model.JobMatch
import com.example.model.LiveJobFeedProcessor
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

    @Test
    fun liveJobFeedProcessor_filters80PlusWithoutRoleExclusion_andSortsNewestFirst() {
        fun sampleJob(id: String, title: String, score: Int, publishedAt: String) = JobMatch(
            id = id,
            title = title,
            company = "ADNOC Drilling",
            location = "Abu Dhabi",
            rotation = "28/28",
            source = "LinkedIn",
            matchScore = score,
            salaryRange = "Competitive",
            tags = listOf("Offshore"),
            summary = "Oil & gas field role",
            tailoredBullets = emptyList(),
            coverLetter = "",
            applyUrl = "https://example.com/$id",
            publishedAt = publishedAt
        )

        val raw = listOf(
            sampleJob("j_below_80", "Chief Electrician", 79, "2026-12-24T12:00:00Z"),
            sampleJob("j_at_80", "Rig Electrician", 80, "2026-12-24T10:00:00Z"),
            sampleJob("j_old_99", "Chief Electrician", 99, "Fri, 11 Dec 2026 08:00:00 GMT"),
            sampleJob("j_mid_90", "Offshore Rig Mechanic", 90, "2026-12-20T12:30:00+02:00"),
            sampleJob("j_newest_91", "HSE Advisor", 91, "2026-12-24T04:00:00Z"),
            sampleJob("j_no_date_95", "Driller", 95, ""),
            sampleJob("j_no_date_92", "Toolpusher", 92, "not-a-date")
        )

        val result = LiveJobFeedProcessor.filterAndSortLiveJobs(raw)
        assertEquals(
            listOf("j_at_80", "j_newest_91", "j_mid_90", "j_old_99", "j_no_date_95", "j_no_date_92"),
            result.map { it.id }
        )
    }

    @Test
    fun liveJobFeedProcessor_gulfRegionStrictlyFiltersNonGulfJobs() {
        fun sampleJob(id: String, title: String, location: String, region: String, summary: String) = JobMatch(
            id = id,
            title = title,
            company = "Operator",
            location = location,
            rotation = "28/28",
            source = "RSS",
            matchScore = 88,
            salaryRange = "Competitive",
            tags = listOf("Electrical"),
            summary = summary,
            tailoredBullets = emptyList(),
            coverLetter = "",
            applyUrl = "https://example.com/$id",
            publishedAt = "2026-12-24T04:00:00Z",
            region = region
        )

        val raw = listOf(
            sampleJob("worldwide_us", "Rig Electrician", "Houston, TX", "Worldwide", "Texas onshore drilling"),
            sampleJob("romania_trap", "Rig Electrician", "Romania", "Worldwide", "Role for woman engineer"),
            sampleJob("uae_loc", "Chief Electrician", "Abu Dhabi, UAE", "Worldwide", "Offshore jack-up"),
            sampleJob("ksa_desc", "Electrical Supervisor", "Worldwide", "Worldwide", "Based in Dammam, KSA"),
            sampleJob("qatar_title", "Offshore Electrician - Doha", "Worldwide", "Worldwide", "Rotational role"),
            sampleJob("gulf_region", "PLC Technician", "Field", "Gulf", "Onshore drilling")
        )

        val gulfOnly = LiveJobFeedProcessor.filterAndSortLiveJobs(raw, TargetRegion.GULF)
        assertEquals(
            listOf("uae_loc", "ksa_desc", "qatar_title", "gulf_region"),
            gulfOnly.map { it.id }
        )

        // When TargetRegion.ALL is selected, non-Gulf jobs are still returned by the processor
        val allRegions = LiveJobFeedProcessor.filterAndSortLiveJobs(raw, TargetRegion.ALL)
        assertEquals(6, allRegions.size)
    }

    @Test
    fun liveJobFeedProcessor_parsesRfc1123AndIsoTimestamps() {
        val rfc = LiveJobFeedProcessor.parsePublishedAtEpochMillis("Fri, 11 Dec 2026 08:00:00 GMT")
        val iso = LiveJobFeedProcessor.parsePublishedAtEpochMillis("2026-12-11T08:00:00Z")
        val isoOffset = LiveJobFeedProcessor.parsePublishedAtEpochMillis("2026-12-11T10:00:00+02:00")
        val isoFrac = LiveJobFeedProcessor.parsePublishedAtEpochMillis("2026-12-11T08:00:00.500Z")

        assertTrue(rfc > 0L)
        assertEquals(rfc, iso)
        assertEquals(rfc, isoOffset)
        assertEquals(rfc + 500L, isoFrac)
        assertEquals(Long.MIN_VALUE, LiveJobFeedProcessor.parsePublishedAtEpochMillis(""))
        assertEquals(Long.MIN_VALUE, LiveJobFeedProcessor.parsePublishedAtEpochMillis("invalid"))
    }

    @Test
    fun careerTextFormatter_contactHeaderAndSignature_handleOptionalFieldsAndAvoidDuplicates() {
        val fullHeader = CareerTextFormatter.buildCvContactHeader(
            candidateName = "Limane Bachir",
            email = "limane@outlook.com",
            linkedInUrl = "https://linkedin.com/in/limanebachir"
        )
        assertEquals(
            "Limane Bachir\nEmail: limane@outlook.com | LinkedIn: https://linkedin.com/in/limanebachir",
            fullHeader
        )

        val emailOnlyHeader = CareerTextFormatter.buildCvContactHeader(
            candidateName = "Limane Bachir",
            email = "limane@gmail.com",
            linkedInUrl = ""
        )
        assertEquals("Limane Bachir\nEmail: limane@gmail.com", emailOnlyHeader)

        val base = "Best regards,\nLimane Bachir"
        val signedOnce = CareerTextFormatter.appendContactSignature(
            base,
            "limane@outlook.com",
            "https://linkedin.com/in/limanebachir"
        )
        val signedTwice = CareerTextFormatter.appendContactSignature(
            signedOnce,
            "limane@outlook.com",
            "https://linkedin.com/in/limanebachir"
        )
        assertEquals(
            "Best regards,\nLimane Bachir\nEmail: limane@outlook.com\nLinkedIn: https://linkedin.com/in/limanebachir",
            signedOnce
        )
        assertEquals(signedOnce, signedTwice)
    }

    @Test
    fun careerTextFormatter_resolvesRecruiterEmailAndBuildsMailtoUri() {
        fun sampleJob(recruiterEmail: String = "", applyUrl: String = "", summary: String = "") = JobMatch(
            id = "j1",
            title = "Rig Electrician",
            company = "ADNOC Drilling",
            location = "Abu Dhabi, UAE",
            rotation = "28/28",
            source = "Direct",
            matchScore = 95,
            salaryRange = "Competitive",
            tags = listOf("Electrical"),
            summary = summary,
            tailoredBullets = emptyList(),
            coverLetter = "",
            applyUrl = applyUrl,
            recruiterEmail = recruiterEmail
        )

        assertEquals("hr@adnoc.ae", CareerTextFormatter.resolveRecruiterEmail(sampleJob(recruiterEmail = "hr@adnoc.ae")))
        assertEquals(
            "jobs@aramco.com",
            CareerTextFormatter.resolveRecruiterEmail(sampleJob(applyUrl = "mailto:jobs@aramco.com?subject=Test"))
        )
        assertEquals(
            "recruiter@slb.com",
            CareerTextFormatter.resolveRecruiterEmail(sampleJob(summary = "Send CV to recruiter@slb.com today."))
        )
        assertEquals("", CareerTextFormatter.resolveRecruiterEmail(sampleJob(applyUrl = "https://linkedin.com/jobs/123")))

        val mailto = CareerTextFormatter.buildMailtoUriString(
            recruiterEmail = "hr@adnoc.ae",
            subject = "Application: Rig Electrician",
            body = "Hello team,\nEmail: me@outlook.com"
        )
        assertTrue(mailto.startsWith("mailto:hr@adnoc.ae?subject=Application%3A%20Rig%20Electrician&body="))
        assertFalse(mailto.contains("+"))
    }
}
