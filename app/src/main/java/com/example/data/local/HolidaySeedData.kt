package com.example.data.local

/**
 * Pre-programmed Algerian National & Islamic/Religious Holidays (2025-2030).
 * Lunar dates are approximate astronomical estimates and are 100% editable in the Holidays Manager.
 */
object HolidaySeedData {

    fun defaultHolidays(): List<HolidayEntity> {
        val list = mutableListOf<HolidayEntity>()

        // Algerian National Holidays (fixed Gregorian dates for 2025..2030)
        for (year in 2025..2030) {
            list += HolidayEntity(
                keyId = "dz_new_year_$year",
                dateIso = "$year-01-01",
                type = HolidayType.NATIONAL,
                nameAr = "رأس السنة الميلادية",
                nameFr = "Jour de l'An",
                nameEn = "New Year's Day",
                isMajorConflict = false
            )
            list += HolidayEntity(
                keyId = "dz_yennayer_$year",
                dateIso = "$year-01-12",
                type = HolidayType.NATIONAL,
                nameAr = "رأس السنة الأمازيغية (يناير)",
                nameFr = "Yennayer (Nouvel An Amazigh)",
                nameEn = "Yennayer (Amazigh New Year)",
                isMajorConflict = false
            )
            list += HolidayEntity(
                keyId = "dz_labour_$year",
                dateIso = "$year-05-01",
                type = HolidayType.NATIONAL,
                nameAr = "عيد العمال العالمي",
                nameFr = "Fête du Travail",
                nameEn = "Labour Day",
                isMajorConflict = false
            )
            list += HolidayEntity(
                keyId = "dz_independence_$year",
                dateIso = "$year-07-05",
                type = HolidayType.NATIONAL,
                nameAr = "عيد الاستقلال والشباب",
                nameFr = "Fête de l'Indépendance",
                nameEn = "Independence Day",
                isMajorConflict = false
            )
            list += HolidayEntity(
                keyId = "dz_revolution_$year",
                dateIso = "$year-11-01",
                type = HolidayType.NATIONAL,
                nameAr = "ذكرى اندلاع الثورة التحريرية",
                nameFr = "Anniversaire de la Révolution",
                nameEn = "Revolution Day",
                isMajorConflict = false
            )
        }

        // Islamic / Religious Holidays (2025..2030)
        // Format: year -> (ramadan, eidFitr, eidAdha, hijriNewYear, ashura, mawlid)
        val islamicByYear = listOf(
            IslamicYearDates(2025, "2025-03-01", "2025-03-31", "2025-06-06", "2025-06-26", "2025-07-05", "2025-09-04"),
            IslamicYearDates(2026, "2026-02-18", "2026-03-20", "2026-05-27", "2026-06-16", "2026-06-25", "2026-08-25"),
            IslamicYearDates(2027, "2027-02-08", "2027-03-10", "2027-05-16", "2027-06-06", "2027-06-15", "2027-08-14"),
            IslamicYearDates(2028, "2028-01-28", "2028-02-27", "2028-05-05", "2028-05-25", "2028-06-03", "2028-08-03"),
            IslamicYearDates(2029, "2029-01-16", "2029-02-15", "2029-04-24", "2029-05-14", "2029-05-23", "2029-07-23"),
            IslamicYearDates(2030, "2030-01-05", "2030-02-04", "2030-04-13", "2030-05-04", "2030-05-13", "2030-07-12")
        )

        for (y in islamicByYear) {
            list += HolidayEntity(
                keyId = "isl_ramadan_${y.year}",
                dateIso = y.ramadan,
                type = HolidayType.RELIGIOUS,
                nameAr = "أول رمضان المبارك",
                nameFr = "1er Ramadan",
                nameEn = "Start of Ramadan",
                isMajorConflict = true
            )
            list += HolidayEntity(
                keyId = "isl_eid_fitr_${y.year}",
                dateIso = y.eidFitr,
                type = HolidayType.RELIGIOUS,
                nameAr = "عيد الفطر المبارك",
                nameFr = "Aïd El-Fitr",
                nameEn = "Eid El-Fitr",
                isMajorConflict = true
            )
            list += HolidayEntity(
                keyId = "isl_eid_adha_${y.year}",
                dateIso = y.eidAdha,
                type = HolidayType.RELIGIOUS,
                nameAr = "عيد الأضحى المبارك",
                nameFr = "Aïd El-Adha",
                nameEn = "Eid El-Adha",
                isMajorConflict = true
            )
            list += HolidayEntity(
                keyId = "isl_hijri_${y.year}",
                dateIso = y.hijriNewYear,
                type = HolidayType.RELIGIOUS,
                nameAr = "رأس السنة الهجرية (أول محرم)",
                nameFr = "Nouvel An Hégirien (Awal Moharram)",
                nameEn = "Islamic New Year",
                isMajorConflict = false
            )
            list += HolidayEntity(
                keyId = "isl_ashura_${y.year}",
                dateIso = y.ashura,
                type = HolidayType.RELIGIOUS,
                nameAr = "يوم عاشوراء",
                nameFr = "Achoura",
                nameEn = "Ashura",
                isMajorConflict = false
            )
            list += HolidayEntity(
                keyId = "isl_mawlid_${y.year}",
                dateIso = y.mawlid,
                type = HolidayType.RELIGIOUS,
                nameAr = "المولد النبوي الشريف",
                nameFr = "Mawlid Ennabawi",
                nameEn = "Mawlid (Prophet's Birthday)",
                isMajorConflict = false
            )
        }
        return list
    }

    fun defaultWorkAlarms(): List<WorkAlarmEntity> = listOf(
        WorkAlarmEntity(
            hour = 5,
            minute = 30,
            label = "Wake Up / الاستيقاظ للمناوبة",
            isEnabled = true,
            workShiftOnly = true,
            repeatDaysMask = 127,
            toneType = 0
        ),
        WorkAlarmEntity(
            hour = 5,
            minute = 45,
            label = "Safety Briefing / التجمع الصباحي",
            isEnabled = false,
            workShiftOnly = true,
            repeatDaysMask = 127,
            toneType = 1
        ),
        WorkAlarmEntity(
            hour = 6,
            minute = 0,
            label = "Shift Handover / بداية الوردية",
            isEnabled = false,
            workShiftOnly = true,
            repeatDaysMask = 127,
            toneType = 2
        )
    )

    private data class IslamicYearDates(
        val year: Int,
        val ramadan: String,
        val eidFitr: String,
        val eidAdha: String,
        val hijriNewYear: String,
        val ashura: String,
        val mawlid: String
    )
}
