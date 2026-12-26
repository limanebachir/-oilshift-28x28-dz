package com.example.i18n

import com.example.data.local.HolidayEntity
import com.example.data.local.HolidayType
import com.example.model.AppLanguage
import com.example.model.CalendarType
import com.example.model.HijriCalendarHelper
import com.example.model.ShiftDate

/**
 * Complete 3-language instant localization (Arabic RTL, French LTR, English LTR).
 *
 * Implemented as an interface with singleton object implementations rather than a single
 * large data class constructor to stay well under the DEX 255-argument-register limit
 * (preventing ART VerifyError on <clinit> as localization grows).
 */
interface AppStrings {
    val appTitle: String
    val appSubtitle: String
    val creditsBanner: String
    val creditsTitle: String
    val creditsAuthor: String
    // Navigation tabs
    val navCalendar: String
    val navHolidays: String
    val navAlarms: String
    val navCareer: String
    val navSettings: String
    // Onboarding
    val welcomeTitle: String
    val welcomeSubtitle: String
    val firstNameLabel: String
    val lastNameLabel: String
    val workStartLabel: String
    val workEndLabel: String
    val preferredLanguageLabel: String
    val rotationCardTitle: String
    val rotationPresetsLabel: String
    val workDaysLabel: String
    val calculatedCycleFormat: String // e.g. "%d Work / %d Leave"
    val leaveDaysLabel: String
    val startUsingApp: String
    val validationNameRequired: String
    val validationDateOrder: String
    // Dashboard & Relève
    val greetingMorning: String
    val greetingAfternoon: String
    val greetingEvening: String
    val statusInWork: String
    val statusInLeave: String
    val dayOfFormat: String // "Day %1$d of %2$d"
    val daysUntilReleve: String // "%d days until Relève"
    val releveTomorrow: String
    val releveToday: String
    val nextReleveDateLabel: String
    val workShortCode: String
    val leaveShortCode: String
    val workLegend: String
    val leaveLegend: String
    val religiousLegend: String
    val nationalLegend: String
    val todayButton: String
    val selectYear: String
    // Holiday Conflict Checker
    val conflictCheckerTitle: String
    val conflictCheckerSubtitle: String
    val onDutyBadge: String
    val onLeaveBadge: String
    val noUpcomingMajorHolidays: String
    // Day detail & Notes
    val dayDetailsTitle: String
    val workDayNumber: String
    val leaveDayNumber: String
    val holidaysOnThisDay: String
    val notesAndAppointments: String
    val noNotesForDay: String
    val addNoteOrAppointment: String
    val editNoteTitle: String
    val noteTitleLabel: String
    val noteDetailsLabel: String
    val reminderTimeLabel: String
    val smartAlertsHeader: String
    val alert10DaysLabel: String
    val alert2DaysLabel: String
    val alertDayOfLabel: String
    val countdownRemainingFormat: String // "باقي %d يوم"
    val countdownToday: String
    val countdownTomorrow: String
    val countdownPassedFormat: String
    val saveAction: String
    val cancelAction: String
    val deleteAction: String
    val editAction: String
    // Alert banners & ringing modal
    val activeAlertsTitle: String
    val alertStage10Days: String
    val alertStage2Days: String
    val alertStageToday: String
    val snoozeAction: String
    val dismissAction: String
    val ringingNowTitle: String
    val stopAlarmAction: String
    val testBellAction: String
    // Holidays Manager
    val holidaysHeaderTitle: String
    val holidaysHeaderSubtitle: String
    val filterAll: String
    val filterNational: String
    val filterReligious: String
    val filterCustom: String
    val addCustomEvent: String
    val editHolidayTitle: String
    val holidayNameLabel: String
    val holidayDateLabel: String
    val holidayTypeLabel: String
    val shiftDateHint: String
    val plusOneDay: String
    val minusOneDay: String
    val restoreDefaultHolidays: String
    // Alarms tab
    val alarmsHeaderTitle: String
    val alarmsHeaderSubtitle: String
    val addAlarmButton: String
    val editAlarmTitle: String
    val alarmLabelHint: String
    val workShiftOnlyLabel: String
    val workShiftOnlyDesc: String
    val repeatDaysLabel: String
    val alarmToneLabel: String
    val toneRigBell: String
    val toneRadarPulse: String
    val toneWarmChime: String
    val testSoundButton: String
    val stopSoundButton: String
    val activeOnWorkDays: String
    val activeEveryCycle: String
    val pausedOnLeaveHint: String
    val noAlarmsEmpty: String
    // Settings
    val settingsTitle: String
    val profileSection: String
    val editProfileButton: String
    val appearanceSection: String
    val darkModeLabel: String
    val darkModeDesc: String
    val languageSection: String
    val calendarTypeSection: String
    val calendarGregorian: String
    val calendarHijri: String
    val hijriEraSuffix: String
    val scheduleExportSection: String
    val export6MonthButton: String
    val export6MonthDesc: String
    val schedulePreviewTitle: String
    val shareScheduleAction: String
    val notificationPermTitle: String
    val notificationPermDesc: String
    val enableNotificationsAction: String
    val notificationsEnabledBadge: String
    val offlineReadyBadge: String
    // Career Server URL (Settings)
    val careerServerSection: String
    val careerServerLabel: String
    val careerServerHint: String
    val careerServerSaveAction: String
    val careerServerSavedMsg: String
    val careerServerOfflineNote: String
    // Google OAuth / Gmail Integration (Settings)
    val gmailOAuthSection: String
    val gmailOAuthDesc: String
    val gmailConnectedBadge: String
    val gmailNotConnectedBadge: String
    val gmailScopesLabel: String
    val gmailConnectAction: String
    val gmailReconnectAction: String
    val gmailDisconnectAction: String
    val gmailConnectedToast: String
    val gmailDisconnectedToast: String
    val gmailAuthFailedPrefix: String
    // RigCareer AI - Hero
    val careerHeroTitle: String
    val careerHeroBadge: String
    val careerHeroSubtitle: String
    val careerHeroFeature1: String
    val careerHeroFeature2: String
    val careerHeroFeature3: String
    val careerHeroCta: String
    // RigCareer AI - Wizard
    val careerWizardTitle: String
    val careerWizardSubtitle: String
    val careerFullNameLabel: String
    val careerEmailLabel: String
    val careerEmailPlaceholder: String
    val careerLinkedInLabel: String
    val careerLinkedInPlaceholder: String
    val careerSpecialtyLabel: String
    val careerSpecialtyPlaceholder: String
    val careerBrowseRolesAction: String
    val careerRolePickerTitle: String
    val careerRoleSearchHint: String
    val careerNoRolesFound: String
    val careerDeptDrilling: String
    val careerDeptElectrical: String
    val careerDeptMechanical: String
    val careerDeptHse: String
    val careerDeptProduction: String
    val careerDeptLogistics: String
    val careerExperienceLabel: String
    val careerSkillsHeader: String
    val careerSkillCatSafety: String
    val careerSkillCatOperations: String
    val careerSkillCatTechnical: String
    val careerCustomSkillLabel: String
    val careerCustomSkillHint: String
    val careerAddSkillAction: String
    val careerRegionHeader: String
    val careerRegionAlgeria: String
    val careerRegionGulf: String
    val careerRegionWorldwide: String
    val careerRegionAll: String
    val careerCvHeader: String
    val careerUploadCvButton: String
    val careerCvAttachedFormat: String
    val careerCvPasteLabel: String
    val careerCvPastePlaceholder: String
    val careerNotesLabel: String
    val careerNotesPlaceholder: String
    val careerLaunchCta: String
    val careerSearchingLabel: String
    val careerValidationHint: String
    val careerResetProfileAction: String
    val careerProfileSavedToast: String
    // RigCareer AI - Command Center
    val careerEditProfileAction: String
    val careerRefreshAction: String
    val careerOfflinePreviewBadge: String
    val careerLiveServerBadge: String
    val careerLiveAutoUpdatedBadge: String
    val careerLastUpdatedPrefix: String
    val careerOpenJobLink: String
    val careerServerFallbackNotice: String
    val careerTabMatches: String
    val careerTabCvs: String
    val careerTabTracker: String
    val careerMatchLabel: String
    val careerViewCvAndApply: String
    val careerAppliedBadge: String
    val careerSourcePrefix: String
    val careerTailoredBulletsHeader: String
    val careerCoverLetterHeader: String
    val careerCopyAction: String
    val careerShareAction: String
    val careerDownloadAction: String
    val careerApplyNowAction: String
    val careerSendViaEmailAction: String
    val careerOpenAndApplyAction: String
    val careerMarkAsAppliedAction: String
    val careerCandidateHeaderLabel: String
    val careerCoverCopiedOpeningToast: String
    val careerOpeningEmailToast: String
    val careerNoEmailAppToast: String
    val careerNoApplyTargetToast: String
    val careerCvPdfHeader: String
    val careerSelectCvPdfAction: String
    val careerChangeCvPdfAction: String
    val careerRemoveCvPdfAction: String
    val careerCvPdfSavedToast: String
    val careerCvPdfRemovedToast: String
    val careerCvPdfRequiredToast: String
    val careerRecipientEmailLabel: String
    val careerRecipientEmailPlaceholder: String
    val careerRecipientEmailRequiredToast: String
    val careerSendAutoGmailAction: String
    val careerSendingGmailLabel: String
    val careerGmailSentSuccessToast: String
    val careerGmailSendFailedPrefix: String
    val careerGmailTokenExpiredToast: String
    val careerCopiedMessage: String
    val careerSavedMessage: String
    val careerAppliedSuccessMessage: String
    val careerNoMatchesEmpty: String
    val careerNoApplicationsEmpty: String
    val careerStatusSent: String
    val careerStatusInReview: String
    val careerStatusInterview: String
    val careerReplyPreviewHeader: String
    val careerAiSuggestionHeader: String
    val careerSentDatePrefix: String
    val careerLocalReplyPlaceholder: String
    val careerLocalSuggestionPlaceholder: String
    // Calendar arrays
    val monthNames: List<String>
    val hijriMonthNames: List<String>
    val weekdayShort: List<String> // Mon..Sun (index 0 = Mon, 6 = Sun)
    val weekdayLetter: List<String> // Mon..Sun single letter

    fun holidayName(holiday: HolidayEntity, language: AppLanguage): String = when (language) {
        AppLanguage.AR -> holiday.nameAr.ifBlank { holiday.nameEn }
        AppLanguage.FR -> holiday.nameFr.ifBlank { holiday.nameEn }
        AppLanguage.EN -> holiday.nameEn.ifBlank { holiday.nameFr }
    }

    fun holidayTypeLabel(type: String): String = when (type) {
        HolidayType.NATIONAL -> filterNational
        HolidayType.RELIGIOUS -> filterReligious
        else -> filterCustom
    }

    fun formatDateLong(
        date: ShiftDate,
        calendarType: CalendarType = CalendarType.GREGORIAN
    ): String {
        return if (calendarType == CalendarType.HIJRI) {
            val h = HijriCalendarHelper.toHijri(date)
            val monthName = hijriMonthNames.getOrElse(h.month - 1) { h.month.toString() }
            "${h.day} $monthName ${h.year} $hijriEraSuffix"
        } else {
            val monthName = monthNames.getOrElse(date.month - 1) { date.month.toString() }
            "${date.day} $monthName ${date.year}"
        }
    }

    fun formatDateField(
        date: ShiftDate,
        calendarType: CalendarType = CalendarType.GREGORIAN
    ): String {
        return if (calendarType == CalendarType.HIJRI) {
            formatDateLong(date, CalendarType.HIJRI)
        } else {
            "${date.toDisplayString()}  (${formatDateLong(date, CalendarType.GREGORIAN)})"
        }
    }

    fun formatMonthYear(
        year: Int,
        month: Int,
        calendarType: CalendarType = CalendarType.GREGORIAN
    ): String {
        return if (calendarType == CalendarType.HIJRI) {
            val monthName = hijriMonthNames.getOrElse(month - 1) { month.toString() }
            "$monthName $year $hijriEraSuffix"
        } else {
            val monthName = monthNames.getOrElse(month - 1) { month.toString() }
            "$monthName $year"
        }
    }

    fun formatCountdown(daysUntil: Long): String = when {
        daysUntil == 0L -> countdownToday
        daysUntil == 1L -> countdownTomorrow
        daysUntil > 1L -> String.format(countdownRemainingFormat, daysUntil.toInt())
        else -> String.format(countdownPassedFormat, (-daysUntil).toInt())
    }
}

object OilShiftStrings {

    fun forLanguage(language: AppLanguage): AppStrings = when (language) {
        AppLanguage.AR -> Arabic
        AppLanguage.FR -> French
        AppLanguage.EN -> English
    }

    private object Arabic : AppStrings {
        override val appTitle = "رزنامة المناوبة"
        override val appSubtitle = "جميع أنظمة المناوبة لعمال قطاع النفط والغاز"
        override val creditsBanner = "من إعداد: اليمان بشير — تطبيق مخصص لمساعدة عمال قطاع النفط والغاز بنظام المناوبة"
        override val creditsTitle = "حول التطبيق"
        override val creditsAuthor = "اليمان بشير"
        override val navCalendar = "الرزنامة"
        override val navHolidays = "الأعياد"
        override val navAlarms = "المنبه"
        override val navCareer = "الفرص AI"
        override val navSettings = "الإعدادات"
        override val welcomeTitle = "مرحباً بك في رزنامة المناوبة"
        override val welcomeSubtitle = "اضبط جدول مناوبتك (28×28، 21×30، 14×14، 42×21 أو نظام مخصص) لمتابعة العمل والعطلة والأعياد والمنبه بدون إنترنت."
        override val firstNameLabel = "الاسم"
        override val lastNameLabel = "اللقب"
        override val workStartLabel = "تاريخ بداية العمل (الوردية الحالية)"
        override val workEndLabel = "تاريخ بداية العطلة / التبديل (Relève)"
        override val preferredLanguageLabel = "اللغة المفضلة"
        override val rotationCardTitle = "نظام الدورة"
        override val rotationPresetsLabel = "أنظمة سريعة"
        override val workDaysLabel = "عدد أيام العمل"
        override val calculatedCycleFormat = "نظام الدورة: %1\$d يوم عمل / %2\$d يوم عطلة"
        override val leaveDaysLabel = "عدد أيام العطلة"
        override val startUsingApp = "ابدأ استخدام الرزنامة"
        override val validationNameRequired = "يرجى إدخال الاسم واللقب"
        override val validationDateOrder = "تاريخ النهاية يجب أن يكون بعد تاريخ البداية"
        override val greetingMorning = "صباح الخير"
        override val greetingAfternoon = "مساء الخير"
        override val greetingEvening = "مساء النور"
        override val statusInWork = "في العمل (الموقع)"
        override val statusInLeave = "في العطلة (الراحة)"
        override val dayOfFormat = "اليوم %1\$d من %2\$d"
        override val daysUntilReleve = "باقي %d يوم على التبديل (Relève)"
        override val releveTomorrow = "التبديل (Relève) غداً!"
        override val releveToday = "اليوم يوم التبديل!"
        override val nextReleveDateLabel = "تاريخ التبديل القادم"
        override val workShortCode = "عمل"
        override val leaveShortCode = "راحة"
        override val workLegend = "العمل"
        override val leaveLegend = "العطلة"
        override val religiousLegend = "ديني"
        override val nationalLegend = "وطني"
        override val todayButton = "اليوم"
        override val selectYear = "اختر السنة"
        override val conflictCheckerTitle = "فاحص تعارض الأعياد القادمة"
        override val conflictCheckerSubtitle = "هل ستكون في العمل أم في العطلة خلال المناسبات الكبرى؟"
        override val onDutyBadge = "في العمل"
        override val onLeaveBadge = "في العطلة"
        override val noUpcomingMajorHolidays = "لا توجد أعياد كبرى مبرمجة قريباً"
        override val dayDetailsTitle = "تفاصيل اليوم"
        override val workDayNumber = "يوم عمل رقم %1\$d من %2\$d"
        override val leaveDayNumber = "يوم عطلة رقم %1\$d من %2\$d"
        override val holidaysOnThisDay = "المناسبات في هذا اليوم"
        override val notesAndAppointments = "الملاحظات والمواعيد"
        override val noNotesForDay = "لا توجد ملاحظات أو مواعيد لهذا اليوم"
        override val addNoteOrAppointment = "إضافة ملاحظة / موعد"
        override val editNoteTitle = "تعديل الملاحظة / الموعد"
        override val noteTitleLabel = "عنوان الموعد أو الملاحظة"
        override val noteDetailsLabel = "تفاصيل إضافية (اختياري)"
        override val reminderTimeLabel = "وقت التنبيه"
        override val smartAlertsHeader = "التنبيهات الذكية التلقائية"
        override val alert10DaysLabel = "تنبيه قبل 10 أيام"
        override val alert2DaysLabel = "تنبيه قبل يومين"
        override val alertDayOfLabel = "تنبيه ورنين يوم الموعد"
        override val countdownRemainingFormat = "باقي %d يوم"
        override val countdownToday = "اليوم!"
        override val countdownTomorrow = "غداً (باقي 1 يوم)"
        override val countdownPassedFormat = "مضى منذ %d يوم"
        override val saveAction = "حفظ"
        override val cancelAction = "إلغاء"
        override val deleteAction = "حذف"
        override val editAction = "تعديل"
        override val activeAlertsTitle = "تنبيهات المواعيد النشطة"
        override val alertStage10Days = "تذكير قبل 10 أيام"
        override val alertStage2Days = "تذكير قبل يومين"
        override val alertStageToday = "موعد اليوم!"
        override val snoozeAction = "غفوة (5 د)"
        override val dismissAction = "إيقاف"
        override val ringingNowTitle = "تنبيه نشط الآن!"
        override val stopAlarmAction = "إيقاف الرنين"
        override val testBellAction = "تجربة الجرس"
        override val holidaysHeaderTitle = "إدارة الأعياد والمناسبات"
        override val holidaysHeaderSubtitle = "عدّل تواريخ الأعياد الهجرية (±1 يوم) أو أضف مناسباتك العائلية"
        override val filterAll = "الكل"
        override val filterNational = "وطني"
        override val filterReligious = "ديني"
        override val filterCustom = "عائلي/خاص"
        override val addCustomEvent = "إضافة مناسبة"
        override val editHolidayTitle = "تعديل المناسبة"
        override val holidayNameLabel = "اسم المناسبة"
        override val holidayDateLabel = "التاريخ"
        override val holidayTypeLabel = "النوع"
        override val shiftDateHint = "ضبط سريع (±1 يوم للأعياد الهجرية):"
        override val plusOneDay = "+1 يوم"
        override val minusOneDay = "-1 يوم"
        override val restoreDefaultHolidays = "استعادة الأعياد الافتراضية"
        override val alarmsHeaderTitle = "منبه العمل والورديات"
        override val alarmsHeaderSubtitle = "منبهات ذكية تعمل تلقائياً أثناء أيام العمل فقط عند الرغبة"
        override val addAlarmButton = "إضافة منبه"
        override val editAlarmTitle = "إعداد المنبه"
        override val alarmLabelHint = "تسمية المنبه (مثال: الاستيقاظ للمناوبة)"
        override val workShiftOnlyLabel = "أيام العمل فقط (28 يوم)"
        override val workShiftOnlyDesc = "يتوقف المنبه تلقائياً أثناء أيام العطلة والراحة"
        override val repeatDaysLabel = "أيام التكرار"
        override val alarmToneLabel = "نغمة المنبه"
        override val toneRigBell = "جرس الحقل القوي"
        override val toneRadarPulse = "نبض الرادار الحاد"
        override val toneWarmChime = "نغمة الفجر الهادئة"
        override val testSoundButton = "تجربة الصوت"
        override val stopSoundButton = "إيقاف الصوت"
        override val activeOnWorkDays = "أيام العمل فقط"
        override val activeEveryCycle = "جميع الأيام"
        override val pausedOnLeaveHint = "أنت حالياً في العطلة — المنبهات المخصصة للعمل متوقفة مؤقتاً"
        override val noAlarmsEmpty = "لا توجد منبهات بعد. أضف منبهك الصباحي للوردية."
        override val settingsTitle = "الإعدادات والملف الشخصي"
        override val profileSection = "الملف الشخصي ونظام الدورة"
        override val editProfileButton = "تعديل البيانات وتواريخ المناوبة"
        override val appearanceSection = "المظهر والراحة البصرية"
        override val darkModeLabel = "الوضع الليلي (مثالي للورديات الليلية)"
        override val darkModeDesc = "ألوان داكنة مريحة للعين في مواقع العمل"
        override val languageSection = "اللغة / Language / Langue"
        override val calendarTypeSection = "نوع التقويم"
        override val calendarGregorian = "ميلادي"
        override val calendarHijri = "هجري"
        override val hijriEraSuffix = "هـ"
        override val scheduleExportSection = "مشاركة وتصدير جدول 6 أشهر"
        override val export6MonthButton = "عرض ومشاركة جدول 6 أشهر القادمة"
        override val export6MonthDesc = "ملخص واضح لجميع فترات العمل والعطلة القادمة للطباعة أو الإرسال"
        override val schedulePreviewTitle = "جدول المناوبة للأشهر 6 القادمة"
        override val shareScheduleAction = "مشاركة / حفظ الملخص"
        override val notificationPermTitle = "إشعارات النظام"
        override val notificationPermDesc = "تفعيل الإشعارات للتنبيهات التلقائية ومنبه العمل"
        override val enableNotificationsAction = "تفعيل الإشعارات"
        override val notificationsEnabledBadge = "الإشعارات مفعّلة"
        override val offlineReadyBadge = "يعمل 100% بدون إنترنت"
        override val careerServerSection = "خادم البحث الذكي (RigCareer AI)"
        override val careerServerLabel = "رابط الخادم (Server URL)"
        override val careerServerHint = "https://your-job-finder-server.com"
        override val careerServerSaveAction = "حفظ الرابط"
        override val careerServerSavedMsg = "تم حفظ رابط الخادم بنجاح"
        override val careerServerOfflineNote = "عند تركه فارغاً، يعمل مسار الذكي بوضع المعاينة التجريبية بدون إنترنت."
        override val gmailOAuthSection = "ربط حساب Google / Gmail"
        override val gmailOAuthDesc = "اسمح للتطبيق بالوصول إلى Gmail للقراءة (gmail.readonly) وإرسال طلبات التوظيف مع ملف CV آلياً (gmail.send)."
        override val gmailConnectedBadge = "متصل بـ Gmail"
        override val gmailNotConnectedBadge = "غير متصل"
        override val gmailScopesLabel = "الصلاحيات: gmail.readonly • gmail.send"
        override val gmailConnectAction = "تسجيل الدخول بـ Google (Gmail)"
        override val gmailReconnectAction = "إعادة ربط الحساب / تحديث الصلاحيات"
        override val gmailDisconnectAction = "فصل الحساب"
        override val gmailConnectedToast = "تم ربط حساب Gmail بصلاحيتي القراءة والإرسال"
        override val gmailDisconnectedToast = "تم فصل حساب Google"
        override val gmailAuthFailedPrefix = "تعذر تسجيل الدخول بـ Google"
        override val careerHeroTitle = "مسار الذكي | AI"
        override val careerHeroBadge = "وكيل التوظيف لقطاع النفط والغاز"
        override val careerHeroSubtitle = "يفحص وكيل الذكاء الاصطناعي وظائف الحفر في الخليج والعالم، يخصّص سيرتك الذاتية لكل فرصة، يرسل الطلبات ويتابع ردود الشركات تلقائياً."
        override val careerHeroFeature1 = "فحص ذكي لفرص الخليج والعالم (28/28)"
        override val careerHeroFeature2 = "تخصيص السيرة الذاتية ورسالة التغطية لكل شركة"
        override val careerHeroFeature3 = "تتبع حالة الطلبات والردود واقتراحات المتابعة"
        override val careerHeroCta = "ابدأ الآن"
        override val careerWizardTitle = "ملفك المهني الذكي"
        override val careerWizardSubtitle = "أدخل بياناتك ومهاراتك الميدانية ليبدأ البحث وتخصيص السيرة الذاتية."
        override val careerFullNameLabel = "الاسم الكامل"
        override val careerEmailLabel = "البريد الإلكتروني (Outlook / Gmail)"
        override val careerEmailPlaceholder = "name@outlook.com / name@gmail.com"
        override val careerLinkedInLabel = "رابط حساب LinkedIn (اختياري)"
        override val careerLinkedInPlaceholder = "https://linkedin.com/in/your-profile"
        override val careerSpecialtyLabel = "المسمى الوظيفي / التخصص"
        override val careerSpecialtyPlaceholder = "مثال: حفار، مسؤول سلامة HSE، ميكانيكي، مشغل إنتاج..."
        override val careerBrowseRolesAction = "تصفح الوظائف"
        override val careerRolePickerTitle = "اختر وظيفتك أو تخصصك"
        override val careerRoleSearchHint = "ابحث عن وظيفة (Driller, HSE, Mechanic...)"
        override val careerNoRolesFound = "لا توجد نتيجة مطابقة — يمكنك كتابة تخصصك بحرية."
        override val careerDeptDrilling = "الحفر وطاقم الحفارة"
        override val careerDeptElectrical = "الكهرباء والأتمتة"
        override val careerDeptMechanical = "الميكانيك والصيانة"
        override val careerDeptHse = "الصحة والسلامة والبيئة (HSE)"
        override val careerDeptProduction = "الإنتاج والمكامن"
        override val careerDeptLogistics = "اللوجستيات والدعم"
        override val careerExperienceLabel = "سنوات الخبرة"
        override val careerSkillsHeader = "المهارات والشهادات (متعددة التخصصات)"
        override val careerSkillCatSafety = "السلامة والشهادات العامة"
        override val careerSkillCatOperations = "العمليات الميدانية"
        override val careerSkillCatTechnical = "المهارات التقنية"
        override val careerCustomSkillLabel = "أضف مهارة مخصصة"
        override val careerCustomSkillHint = "مثال: Drilling Rig Supervisor, CompEx..."
        override val careerAddSkillAction = "إضافة"
        override val careerRegionHeader = "المنطقة المستهدفة"
        override val careerRegionAlgeria = "الجزائر"
        override val careerRegionGulf = "الخليج"
        override val careerRegionWorldwide = "العالم"
        override val careerRegionAll = "الكل"
        override val careerCvHeader = "السيرة الذاتية (CV)"
        override val careerUploadCvButton = "رفع ملف CV (PDF / TXT)"
        override val careerCvAttachedFormat = "تم إرفاق: %s"
        override val careerCvPasteLabel = "أو الصق نص السيرة الذاتية هنا"
        override val careerCvPastePlaceholder = "ملخص الخبرة، أنواع الحفارات، الشهادات..."
        override val careerNotesLabel = "ملاحظات وتفضيلات الذكاء الاصطناعي"
        override val careerNotesPlaceholder = "مثال: مناوبة 28/28 فقط، حد أدنى للراتب، دول مستبعدة..."
        override val careerLaunchCta = "أطلق البحث الذكي"
        override val careerSearchingLabel = "جاري البحث ومطابقة الفرص..."
        override val careerValidationHint = "يمكنك البدء مباشرة أو إضافة بريدك وتخصصك لنتائج أدق."
        override val careerResetProfileAction = "مسح البيانات وإعادة البدء"
        override val careerProfileSavedToast = "تم حفظ بياناتك بنجاح"
        override val careerEditProfileAction = "تعديل الملف"
        override val careerRefreshAction = "تحديث"
        override val careerOfflinePreviewBadge = "وضع المعاينة المحلية"
        override val careerLiveServerBadge = "متصل بالخادم المباشر"
        override val careerLiveAutoUpdatedBadge = "متصل · محدّث تلقائياً"
        override val careerLastUpdatedPrefix = "آخر تحديث"
        override val careerOpenJobLink = "فتح الإعلان"
        override val careerServerFallbackNotice = "تعذر الاتصال بالإنترنت أو الخادم — يتم عرض نتائج معاينة محلية."
        override val careerTabMatches = "الفرص المطابقة"
        override val careerTabCvs = "خزنة السير الذاتية"
        override val careerTabTracker = "متتبع الردود"
        override val careerMatchLabel = "تطابق"
        override val careerViewCvAndApply = "عرض السيرة والتقديم"
        override val careerAppliedBadge = "تم التقديم"
        override val careerSourcePrefix = "المصدر"
        override val careerTailoredBulletsHeader = "نقاط السيرة الذاتية المخصّصة"
        override val careerCoverLetterHeader = "رسالة التغطية (Cover Letter)"
        override val careerCopyAction = "نسخ"
        override val careerShareAction = "مشاركة"
        override val careerDownloadAction = "حفظ"
        override val careerApplyNowAction = "تقديم الآن"
        override val careerSendViaEmailAction = "إرسال عبر البريد (Outlook / Gmail)"
        override val careerOpenAndApplyAction = "نسخ الرسالة وفتح رابط الوظيفة"
        override val careerMarkAsAppliedAction = "تحديد كـ تم التقديم"
        override val careerCandidateHeaderLabel = "معلومات التواصل في السيرة الذاتية"
        override val careerCoverCopiedOpeningToast = "تم نسخ رسالة التغطية! جارٍ فتح صفحة الوظيفة..."
        override val careerOpeningEmailToast = "جارٍ فتح تطبيق البريد الإلكتروني..."
        override val careerNoEmailAppToast = "لا يوجد تطبيق بريد — تم نسخ رسالة التغطية إلى الحافظة"
        override val careerNoApplyTargetToast = "تم نسخ رسالة التغطية إلى الحافظة"
        override val careerCvPdfHeader = "ملف السيرة الذاتية المرفق (CV PDF)"
        override val careerSelectCvPdfAction = "اختيار وحفظ ملف CV (PDF)"
        override val careerChangeCvPdfAction = "تغيير"
        override val careerRemoveCvPdfAction = "حذف"
        override val careerCvPdfSavedToast = "تم حفظ ملف السيرة الذاتية (PDF) لاستخدامه تلقائياً"
        override val careerCvPdfRemovedToast = "تم حذف ملف السيرة الذاتية المحفوظ"
        override val careerCvPdfRequiredToast = "يرجى اختيار ملف السيرة الذاتية (CV PDF) أولاً"
        override val careerRecipientEmailLabel = "إيميل الشركة / مسؤول التوظيف"
        override val careerRecipientEmailPlaceholder = "hr@company.com"
        override val careerRecipientEmailRequiredToast = "يرجى إدخال أو لصق إيميل الشركة بشكل صحيح"
        override val careerSendAutoGmailAction = "إرسال الطلب مع CV آلياً عبر Gmail"
        override val careerSendingGmailLabel = "جارٍ الإرسال عبر Gmail..."
        override val careerGmailSentSuccessToast = "تم إرسال الطلب مع CV بنجاح عبر Gmail وتحديث الحالة إلى تم التقديم!"
        override val careerGmailSendFailedPrefix = "فشل الإرسال عبر Gmail"
        override val careerGmailTokenExpiredToast = "انتهت صلاحية جلسة Google — يرجى إعادة الموافقة لإكمال الإرسال"
        override val careerCopiedMessage = "تم النسخ إلى الحافظة"
        override val careerSavedMessage = "تم حفظ الملف بنجاح"
        override val careerAppliedSuccessMessage = "تم تسجيل طلب التقديم في متتبع الردود"
        override val careerNoMatchesEmpty = "لا توجد عروض مطابقة لتخصصك وخبرتك حالياً — سيتم التحديث تلقائياً"
        override val careerNoApplicationsEmpty = "لا توجد طلبات مسجلة بعد. قدّم على إحدى الفرص المطابقة."
        override val careerStatusSent = "تم الإرسال"
        override val careerStatusInReview = "قيد المراجعة"
        override val careerStatusInterview = "مقابلة"
        override val careerReplyPreviewHeader = "معاينة الرد"
        override val careerAiSuggestionHeader = "اقتراح المسار الذكي"
        override val careerSentDatePrefix = "تاريخ الإرسال"
        override val careerLocalReplyPlaceholder = "تم تسجيل طلبك بنجاح مع السيرة الذاتية المخصّصة ورسالة التغطية. بانتظار رد مسؤول التوظيف."
        override val careerLocalSuggestionPlaceholder = "احتفظ بنسخ رقمية من شهادات H2S و ATEX وتأكد من جاهزيتك للمناوبة 28/28."
        override val monthNames = listOf(
            "جانفي", "فيفري", "مارس", "أفريل", "ماي", "جوان",
            "جويلية", "أوت", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
        )
        override val hijriMonthNames = listOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الثاني", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
        )
        override val weekdayShort = listOf("إث", "ثل", "أر", "خم", "جم", "سب", "أح")
        override val weekdayLetter = listOf("ن", "ث", "ر", "خ", "ج", "س", "ح")
    }

    private object French : AppStrings {
        override val appTitle = "OilShift Rotation"
        override val appSubtitle = "Tous les cycles de rotation • Secteur Pétrolier"
        override val creditsBanner = "Préparé par : Limane Bachir — Application dédiée aux travailleurs du secteur pétrolier"
        override val creditsTitle = "À propos"
        override val creditsAuthor = "Limane Bachir"
        override val navCalendar = "Calendrier"
        override val navHolidays = "Fêtes"
        override val navAlarms = "Réveils"
        override val navCareer = "Emploi IA"
        override val navSettings = "Paramètres"
        override val welcomeTitle = "Bienvenue sur OilShift"
        override val welcomeSubtitle = "Configurez votre cycle (28x28, 21x30, 14x14, 42x21 ou personnalisé) pour suivre vos rotations, fêtes et réveils hors ligne."
        override val firstNameLabel = "Prénom"
        override val lastNameLabel = "Nom"
        override val workStartLabel = "Début du travail (rotation actuelle)"
        override val workEndLabel = "Date de début de congé / Relève"
        override val preferredLanguageLabel = "Langue préférée"
        override val rotationCardTitle = "Système de rotation"
        override val rotationPresetsLabel = "Cycles rapides"
        override val workDaysLabel = "Jours de travail"
        override val calculatedCycleFormat = "Cycle : %1\$d j Travail / %2\$d j Congé"
        override val leaveDaysLabel = "Jours de congé"
        override val startUsingApp = "Démarrer mon calendrier"
        override val validationNameRequired = "Veuillez saisir votre prénom et nom"
        override val validationDateOrder = "La date de fin doit être après la date de début"
        override val greetingMorning = "Bonjour"
        override val greetingAfternoon = "Bon après-midi"
        override val greetingEvening = "Bonsoir"
        override val statusInWork = "En Mission (Travail)"
        override val statusInLeave = "En Congé (Repos)"
        override val dayOfFormat = "Jour %1\$d sur %2\$d"
        override val daysUntilReleve = "%d jours avant la relève"
        override val releveTomorrow = "Relève demain !"
        override val releveToday = "Jour de relève !"
        override val nextReleveDateLabel = "Prochaine relève"
        override val workShortCode = "Trav."
        override val leaveShortCode = "Repos"
        override val workLegend = "Travail (T)"
        override val leaveLegend = "Congé (C)"
        override val religiousLegend = "Religieux"
        override val nationalLegend = "National"
        override val todayButton = "Aujourd'hui"
        override val selectYear = "Choisir l'année"
        override val conflictCheckerTitle = "Vérificateur des Fêtes Majeures"
        override val conflictCheckerSubtitle = "Serez-vous en mission ou en congé lors des prochaines fêtes ?"
        override val onDutyBadge = "AU TRAVAIL"
        override val onLeaveBadge = "EN CONGÉ"
        override val noUpcomingMajorHolidays = "Aucune grande fête programmée prochainement"
        override val dayDetailsTitle = "Détails du jour"
        override val workDayNumber = "Jour de Travail n°%1\$d sur %2\$d"
        override val leaveDayNumber = "Jour de Congé n°%1\$d sur %2\$d"
        override val holidaysOnThisDay = "Jours fériés & fêtes"
        override val notesAndAppointments = "Notes & Rendez-vous"
        override val noNotesForDay = "Aucune note ou rendez-vous ce jour"
        override val addNoteOrAppointment = "Ajouter note / RDV"
        override val editNoteTitle = "Modifier note / RDV"
        override val noteTitleLabel = "Titre du rendez-vous ou note"
        override val noteDetailsLabel = "Détails supplémentaires (optionnel)"
        override val reminderTimeLabel = "Heure du rappel"
        override val smartAlertsHeader = "Rappels automatiques multi-étapes"
        override val alert10DaysLabel = "Alerte 10 jours avant"
        override val alert2DaysLabel = "Alerte 2 jours avant"
        override val alertDayOfLabel = "Alarme le jour même"
        override val countdownRemainingFormat = "Dans %d jours"
        override val countdownToday = "Aujourd'hui !"
        override val countdownTomorrow = "Demain (1 jour)"
        override val countdownPassedFormat = "Passé il y a %d j"
        override val saveAction = "Enregistrer"
        override val cancelAction = "Annuler"
        override val deleteAction = "Supprimer"
        override val editAction = "Modifier"
        override val activeAlertsTitle = "Alertes de rendez-vous actives"
        override val alertStage10Days = "Rappel J-10"
        override val alertStage2Days = "Rappel J-2"
        override val alertStageToday = "Rendez-vous aujourd'hui !"
        override val snoozeAction = "Répéter (5m)"
        override val dismissAction = "Ignorer"
        override val ringingNowTitle = "Alarme active !"
        override val stopAlarmAction = "Arrêter la sonnerie"
        override val testBellAction = "Tester la sonnerie"
        override val holidaysHeaderTitle = "Gestion des Fêtes & Jours Fériés"
        override val holidaysHeaderSubtitle = "Ajustez les dates lunaires (±1 jour) ou ajoutez vos événements familiaux"
        override val filterAll = "Tous"
        override val filterNational = "National"
        override val filterReligious = "Religieux"
        override val filterCustom = "Famille"
        override val addCustomEvent = "Nouvel événement"
        override val editHolidayTitle = "Modifier l'événement"
        override val holidayNameLabel = "Nom de la fête"
        override val holidayDateLabel = "Date"
        override val holidayTypeLabel = "Catégorie"
        override val shiftDateHint = "Ajustement rapide (±1 jour lunaire) :"
        override val plusOneDay = "+1 jour"
        override val minusOneDay = "-1 jour"
        override val restoreDefaultHolidays = "Restaurer les fêtes par défaut"
        override val alarmsHeaderTitle = "Réveil Chantier & Travail"
        override val alarmsHeaderSubtitle = "Réveils intelligents synchronisés automatiquement avec vos jours de mission"
        override val addAlarmButton = "Nouveau réveil"
        override val editAlarmTitle = "Configurer le réveil"
        override val alarmLabelHint = "Libellé (ex : Réveil chantier 05h30)"
        override val workShiftOnlyLabel = "Jours de travail uniquement"
        override val workShiftOnlyDesc = "Désactivé automatiquement pendant vos jours de congé"
        override val repeatDaysLabel = "Jours de répétition"
        override val alarmToneLabel = "Sonnerie intégrée"
        override val toneRigBell = "Cloche Chantier"
        override val toneRadarPulse = "Impulsion Radar"
        override val toneWarmChime = "Carillon Doux"
        override val testSoundButton = "Tester"
        override val stopSoundButton = "Arrêter"
        override val activeOnWorkDays = "Jours Travail seul."
        override val activeEveryCycle = "Tout le cycle"
        override val pausedOnLeaveHint = "Vous êtes en congé — les réveils « Travail uniquement » sont en pause"
        override val noAlarmsEmpty = "Aucun réveil configuré. Ajoutez votre réveil de chantier."
        override val settingsTitle = "Paramètres & Profil"
        override val profileSection = "Profil & Cycle de rotation"
        override val editProfileButton = "Modifier le profil et les dates"
        override val appearanceSection = "Apparence"
        override val darkModeLabel = "Mode Sombre (idéal quart de nuit)"
        override val darkModeDesc = "Palette douce anti-fatigue pour les équipes de nuit"
        override val languageSection = "Langue / اللغة / Language"
        override val calendarTypeSection = "Type de calendrier"
        override val calendarGregorian = "Grégorien"
        override val calendarHijri = "Hégirien"
        override val hijriEraSuffix = "H"
        override val scheduleExportSection = "Exporter / Partager le planning (6 mois)"
        override val export6MonthButton = "Voir et partager les 6 prochains mois"
        override val export6MonthDesc = "Résumé clair de vos prochaines rotations Travail / Congé"
        override val schedulePreviewTitle = "Planning des 6 prochains mois"
        override val shareScheduleAction = "Partager le résumé"
        override val notificationPermTitle = "Notifications système"
        override val notificationPermDesc = "Autoriser les notifications pour les rappels et réveils"
        override val enableNotificationsAction = "Activer"
        override val notificationsEnabledBadge = "Activées"
        override val offlineReadyBadge = "100% Hors-ligne"
        override val careerServerSection = "Serveur Carrière IA (Job Finder)"
        override val careerServerLabel = "URL du serveur"
        override val careerServerHint = "https://votre-serveur-job-finder.com"
        override val careerServerSaveAction = "Enregistrer l'URL"
        override val careerServerSavedMsg = "URL du serveur enregistrée"
        override val careerServerOfflineNote = "Laissez vide pour utiliser le mode aperçu hors ligne avec des offres réalistes."
        override val gmailOAuthSection = "Compte Google / Gmail (OAuth)"
        override val gmailOAuthDesc = "Autorisez Gmail en lecture (gmail.readonly) et envoi (gmail.send) pour postuler automatiquement avec votre CV PDF."
        override val gmailConnectedBadge = "Gmail connecté"
        override val gmailNotConnectedBadge = "Non connecté"
        override val gmailScopesLabel = "Portées : gmail.readonly • gmail.send"
        override val gmailConnectAction = "Se connecter avec Google (Gmail)"
        override val gmailReconnectAction = "Reconnecter / Actualiser les droits"
        override val gmailDisconnectAction = "Déconnecter"
        override val gmailConnectedToast = "Compte Gmail connecté (lecture + envoi)"
        override val gmailDisconnectedToast = "Compte Google déconnecté"
        override val gmailAuthFailedPrefix = "Échec de connexion Google"
        override val careerHeroTitle = "Carrière IA"
        override val careerHeroBadge = "Agent Carrière Pétrole & Gaz"
        override val careerHeroSubtitle = "Notre agent IA analyse les offres de forage du Golfe et du monde, adapte votre CV à chaque poste, envoie les candidatures et suit les réponses."
        override val careerHeroFeature1 = "Scan intelligent des offres Golfe & Monde (28/28)"
        override val careerHeroFeature2 = "CV et lettre de motivation adaptés par entreprise"
        override val careerHeroFeature3 = "Suivi des candidatures et suggestions de relance"
        override val careerHeroCta = "Commencer"
        override val careerWizardTitle = "Profil Professionnel IA"
        override val careerWizardSubtitle = "Renseignez votre parcours et vos compétences terrain pour lancer la recherche."
        override val careerFullNameLabel = "Nom complet"
        override val careerEmailLabel = "Adresse e-mail (Outlook / Gmail)"
        override val careerEmailPlaceholder = "nom@outlook.com / nom@gmail.com"
        override val careerLinkedInLabel = "URL du profil LinkedIn (optionnel)"
        override val careerLinkedInPlaceholder = "https://linkedin.com/in/votre-profil"
        override val careerSpecialtyLabel = "Poste / Spécialité"
        override val careerSpecialtyPlaceholder = "Ex : Foreur, HSE, Mécanicien, Opérateur Production..."
        override val careerBrowseRolesAction = "Parcourir les métiers"
        override val careerRolePickerTitle = "Choisir un poste / spécialité"
        override val careerRoleSearchHint = "Rechercher (Driller, HSE, Mechanic...)"
        override val careerNoRolesFound = "Aucun résultat — saisissez votre poste librement."
        override val careerDeptDrilling = "Forage & Équipe Rig"
        override val careerDeptElectrical = "Électricité & Automatisation"
        override val careerDeptMechanical = "Mécanique & Maintenance"
        override val careerDeptHse = "HSE & Sécurité"
        override val careerDeptProduction = "Production & Réservoir"
        override val careerDeptLogistics = "Logistique & Support"
        override val careerExperienceLabel = "Années d'expérience"
        override val careerSkillsHeader = "Compétences & Certifications"
        override val careerSkillCatSafety = "Sécurité / Certificats généraux"
        override val careerSkillCatOperations = "Opérations terrain"
        override val careerSkillCatTechnical = "Technique"
        override val careerCustomSkillLabel = "Ajouter une compétence"
        override val careerCustomSkillHint = "Ex : CompEx, IWCF Level 4..."
        override val careerAddSkillAction = "Ajouter"
        override val careerRegionHeader = "Zone cible"
        override val careerRegionAlgeria = "Algérie"
        override val careerRegionGulf = "Golfe"
        override val careerRegionWorldwide = "Monde"
        override val careerRegionAll = "Tous"
        override val careerCvHeader = "CV (Curriculum Vitae)"
        override val careerUploadCvButton = "Importer un CV (PDF / TXT)"
        override val careerCvAttachedFormat = "Fichier joint : %s"
        override val careerCvPasteLabel = "Ou collez le texte de votre CV"
        override val careerCvPastePlaceholder = "Résumé de l'expérience, rigs, certifications..."
        override val careerNotesLabel = "Notes & préférences IA"
        override val careerNotesPlaceholder = "Ex : rotation 28/28 uniquement, salaire min., pays exclus..."
        override val careerLaunchCta = "Lancer la recherche"
        override val careerSearchingLabel = "Recherche et matching en cours..."
        override val careerValidationHint = "Ajoutez votre email et spécialité pour un matching optimal."
        override val careerResetProfileAction = "Réinitialiser le profil"
        override val careerProfileSavedToast = "Profil enregistré avec succès"
        override val careerEditProfileAction = "Modifier profil"
        override val careerRefreshAction = "Actualiser"
        override val careerOfflinePreviewBadge = "Mode aperçu hors ligne"
        override val careerLiveServerBadge = "Connecté au serveur"
        override val careerLiveAutoUpdatedBadge = "En ligne · Mis à jour auto."
        override val careerLastUpdatedPrefix = "Dernière MAJ"
        override val careerOpenJobLink = "Ouvrir l'offre"
        override val careerServerFallbackNotice = "Réseau ou serveur indisponible — affichage de l'aperçu local."
        override val careerTabMatches = "Offres"
        override val careerTabCvs = "CV Adaptés"
        override val careerTabTracker = "Suivi"
        override val careerMatchLabel = "Match"
        override val careerViewCvAndApply = "Voir CV & Postuler"
        override val careerAppliedBadge = "Envoyée"
        override val careerSourcePrefix = "Source"
        override val careerTailoredBulletsHeader = "Points clés CV adaptés"
        override val careerCoverLetterHeader = "Lettre de motivation (EN)"
        override val careerCopyAction = "Copier"
        override val careerShareAction = "Partager"
        override val careerDownloadAction = "Enregistrer"
        override val careerApplyNowAction = "Postuler"
        override val careerSendViaEmailAction = "Envoyer par e-mail"
        override val careerOpenAndApplyAction = "Copier & Ouvrir l'offre"
        override val careerMarkAsAppliedAction = "Marquer comme envoyée"
        override val careerCandidateHeaderLabel = "Coordonnées sur le CV"
        override val careerCoverCopiedOpeningToast = "Lettre copiée ! Ouverture de l'offre..."
        override val careerOpeningEmailToast = "Ouverture de votre application e-mail..."
        override val careerNoEmailAppToast = "Aucune app e-mail — lettre copiée dans le presse-papiers"
        override val careerNoApplyTargetToast = "Lettre de motivation copiée dans le presse-papiers"
        override val careerCvPdfHeader = "CV PDF enregistré (pièce jointe)"
        override val careerSelectCvPdfAction = "Choisir et enregistrer mon CV (PDF)"
        override val careerChangeCvPdfAction = "Changer"
        override val careerRemoveCvPdfAction = "Supprimer"
        override val careerCvPdfSavedToast = "CV PDF enregistré pour vos candidatures"
        override val careerCvPdfRemovedToast = "CV PDF supprimé"
        override val careerCvPdfRequiredToast = "Veuillez d'abord sélectionner votre CV (PDF)"
        override val careerRecipientEmailLabel = "E-mail de l'entreprise / recruteur"
        override val careerRecipientEmailPlaceholder = "hr@company.com"
        override val careerRecipientEmailRequiredToast = "Veuillez saisir un e-mail valide"
        override val careerSendAutoGmailAction = "Envoyer CV + lettre via Gmail"
        override val careerSendingGmailLabel = "Envoi via Gmail..."
        override val careerGmailSentSuccessToast = "Candidature envoyée via Gmail et marquée comme envoyée !"
        override val careerGmailSendFailedPrefix = "Échec de l'envoi Gmail"
        override val careerGmailTokenExpiredToast = "Session Google expirée — veuillez réautoriser"
        override val careerCopiedMessage = "Copié dans le presse-papiers"
        override val careerSavedMessage = "Fichier enregistré"
        override val careerAppliedSuccessMessage = "Candidature ajoutée au suivi"
        override val careerNoMatchesEmpty = "Aucune offre ne correspond exactement à votre poste et expérience pour le moment — mise à jour automatique."
        override val careerNoApplicationsEmpty = "Aucune candidature suivie pour le moment."
        override val careerStatusSent = "Envoyée"
        override val careerStatusInReview = "En révision"
        override val careerStatusInterview = "Entretien"
        override val careerReplyPreviewHeader = "Aperçu de la réponse"
        override val careerAiSuggestionHeader = "Suggestion IA"
        override val careerSentDatePrefix = "Envoyée le"
        override val careerLocalReplyPlaceholder = "Votre candidature avec CV adapté et lettre a été enregistrée. En attente du retour RH."
        override val careerLocalSuggestionPlaceholder = "Gardez vos certificats H2S et ATEX prêts pour une mobilisation 28/28."
        override val monthNames = listOf(
            "Janvier", "Février", "Mars", "Avril", "Mai", "Juin",
            "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre"
        )
        override val hijriMonthNames = listOf(
            "Mouharram", "Safar", "Rabia al-Awwal", "Rabia al-Thani",
            "Joumada al-Oula", "Joumada al-Thania", "Rajab", "Chaabane",
            "Ramadan", "Chawwal", "Dhou al-Qi'da", "Dhou al-Hijja"
        )
        override val weekdayShort = listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim")
        override val weekdayLetter = listOf("L", "M", "M", "J", "V", "S", "D")
    }

    private object English : AppStrings {
        override val appTitle = "OilShift Rotation"
        override val appSubtitle = "Flexible Oil & Gas Rotational Schedules"
        override val creditsBanner = "Prepared by: Limane Bachir — Dedicated to Oil & Gas rotational shift workers"
        override val creditsTitle = "About OilShift"
        override val creditsAuthor = "Limane Bachir"
        override val navCalendar = "Calendar"
        override val navHolidays = "Holidays"
        override val navAlarms = "Alarms"
        override val navCareer = "Career AI"
        override val navSettings = "Settings"
        override val welcomeTitle = "Welcome to OilShift"
        override val welcomeSubtitle = "Set any oilfield rotation (28x28, 21x30, 14x14, 42x21, or custom) to track work & leave cycles, holidays, and rig alarms offline."
        override val firstNameLabel = "First Name"
        override val lastNameLabel = "Last Name"
        override val workStartLabel = "Work Shift Start Date"
        override val workEndLabel = "Leave Start / Relève Date"
        override val preferredLanguageLabel = "Preferred Language"
        override val rotationCardTitle = "Rotation Cycle"
        override val rotationPresetsLabel = "Quick Presets"
        override val workDaysLabel = "Work Days"
        override val calculatedCycleFormat = "Cycle: %1\$d Days Work / %2\$d Days Off"
        override val leaveDaysLabel = "Leave Days"
        override val startUsingApp = "Start My Schedule"
        override val validationNameRequired = "Please enter your first and last name"
        override val validationDateOrder = "End date must be after start date"
        override val greetingMorning = "Good Morning"
        override val greetingAfternoon = "Good Afternoon"
        override val greetingEvening = "Good Evening"
        override val statusInWork = "On Duty (Work Shift)"
        override val statusInLeave = "On Leave (Rest)"
        override val dayOfFormat = "Day %1\$d of %2\$d"
        override val daysUntilReleve = "%d days left until Relève"
        override val releveTomorrow = "Rotation (Relève) tomorrow!"
        override val releveToday = "Changeover day!"
        override val nextReleveDateLabel = "Next Rotation (Relève)"
        override val workShortCode = "Work"
        override val leaveShortCode = "Rest"
        override val workLegend = "Work"
        override val leaveLegend = "Leave"
        override val religiousLegend = "Religious"
        override val nationalLegend = "National"
        override val todayButton = "Today"
        override val selectYear = "Select Year"
        override val conflictCheckerTitle = "Holiday Conflict Checker"
        override val conflictCheckerSubtitle = "Check whether you'll be on duty or on leave for major holidays"
        override val onDutyBadge = "ON DUTY"
        override val onLeaveBadge = "ON LEAVE"
        override val noUpcomingMajorHolidays = "No upcoming major holidays scheduled"
        override val dayDetailsTitle = "Day Details"
        override val workDayNumber = "Work Day #%1\$d of %2\$d"
        override val leaveDayNumber = "Leave Day #%1\$d of %2\$d"
        override val holidaysOnThisDay = "Holidays on this date"
        override val notesAndAppointments = "Notes & Appointments"
        override val noNotesForDay = "No personal notes or appointments for this date"
        override val addNoteOrAppointment = "Add Note / Appointment"
        override val editNoteTitle = "Edit Note / Appointment"
        override val noteTitleLabel = "Appointment or Note Title"
        override val noteDetailsLabel = "Additional Details (optional)"
        override val reminderTimeLabel = "Alert Time"
        override val smartAlertsHeader = "Automated Multi-Stage Alerts"
        override val alert10DaysLabel = "Alert 10 days before"
        override val alert2DaysLabel = "Alert 2 days before"
        override val alertDayOfLabel = "Ring alarm on event day"
        override val countdownRemainingFormat = "%d days remaining"
        override val countdownToday = "Today!"
        override val countdownTomorrow = "Tomorrow (1 day left)"
        override val countdownPassedFormat = "%d days ago"
        override val saveAction = "Save"
        override val cancelAction = "Cancel"
        override val deleteAction = "Delete"
        override val editAction = "Edit"
        override val activeAlertsTitle = "Active Appointment Alerts"
        override val alertStage10Days = "10-Day Advance Alert"
        override val alertStage2Days = "2-Day Advance Alert"
        override val alertStageToday = "Happening Today!"
        override val snoozeAction = "Snooze (5m)"
        override val dismissAction = "Dismiss"
        override val ringingNowTitle = "Alert Ringing Now!"
        override val stopAlarmAction = "Stop Alarm"
        override val testBellAction = "Test Chime"
        override val holidaysHeaderTitle = "Holidays Manager"
        override val holidaysHeaderSubtitle = "Adjust lunar dates (±1 day) or add custom family events"
        override val filterAll = "All"
        override val filterNational = "National"
        override val filterReligious = "Religious"
        override val filterCustom = "Custom"
        override val addCustomEvent = "Add Event"
        override val editHolidayTitle = "Edit Holiday"
        override val holidayNameLabel = "Event Name"
        override val holidayDateLabel = "Date"
        override val holidayTypeLabel = "Category"
        override val shiftDateHint = "Quick adjust (±1 day for lunar sighting):"
        override val plusOneDay = "+1 Day"
        override val minusOneDay = "-1 Day"
        override val restoreDefaultHolidays = "Restore Default Holidays"
        override val alarmsHeaderTitle = "Work Wake-Up Alarms"
        override val alarmsHeaderSubtitle = "Smart alarms that automatically respect your 28x28 work shift"
        override val addAlarmButton = "Add Alarm"
        override val editAlarmTitle = "Configure Alarm"
        override val alarmLabelHint = "Label (e.g., Rig Shift Wake-Up)"
        override val workShiftOnlyLabel = "Only during Work Shift days"
        override val workShiftOnlyDesc = "Automatically silenced while you are on leave"
        override val repeatDaysLabel = "Repeat Days"
        override val alarmToneLabel = "Built-in Ringtone"
        override val toneRigBell = "Rig Wake Bell"
        override val toneRadarPulse = "Radar Pulse"
        override val toneWarmChime = "Dawn Chime"
        override val testSoundButton = "Test"
        override val stopSoundButton = "Stop"
        override val activeOnWorkDays = "Work Shift Only"
        override val activeEveryCycle = "Every Cycle"
        override val pausedOnLeaveHint = "You are currently on leave — Work-only alarms are paused automatically"
        override val noAlarmsEmpty = "No alarms yet. Add a daily wake-up alarm for your shift."
        override val settingsTitle = "Settings & Profile"
        override val profileSection = "Worker Profile & Rotation"
        override val editProfileButton = "Edit Profile & Shift Dates"
        override val appearanceSection = "Appearance"
        override val darkModeLabel = "Dark Mode (ideal for night shifts)"
        override val darkModeDesc = "Low-glare deep petroleum palette for rig environments"
        override val languageSection = "Language / اللغة / Langue"
        override val calendarTypeSection = "Calendar Type"
        override val calendarGregorian = "Gregorian"
        override val calendarHijri = "Hijri"
        override val hijriEraSuffix = "AH"
        override val scheduleExportSection = "Export / Share 6-Month Schedule"
        override val export6MonthButton = "View & Share 6-Month Rotation"
        override val export6MonthDesc = "Clean summary of upcoming Work and Leave periods"
        override val schedulePreviewTitle = "Upcoming 6-Month Schedule"
        override val shareScheduleAction = "Share / Print Summary"
        override val notificationPermTitle = "System Notifications"
        override val notificationPermDesc = "Enable notifications for shift alarms and multi-stage reminders"
        override val enableNotificationsAction = "Enable"
        override val notificationsEnabledBadge = "Enabled"
        override val offlineReadyBadge = "100% Offline Ready"
        override val careerServerSection = "RigCareer AI Server"
        override val careerServerLabel = "Server URL"
        override val careerServerHint = "https://your-job-finder-server.com"
        override val careerServerSaveAction = "Save URL"
        override val careerServerSavedMsg = "Server URL saved"
        override val careerServerOfflineNote = "Leave blank to run RigCareer AI in offline preview mode with realistic drilling jobs."
        override val gmailOAuthSection = "Google / Gmail Account (OAuth)"
        override val gmailOAuthDesc = "Grant Gmail read (gmail.readonly) and send (gmail.send) permissions to automatically email your tailored CV PDF."
        override val gmailConnectedBadge = "Gmail Connected"
        override val gmailNotConnectedBadge = "Not Connected"
        override val gmailScopesLabel = "Scopes: gmail.readonly • gmail.send"
        override val gmailConnectAction = "Sign in with Google (Gmail)"
        override val gmailReconnectAction = "Reconnect / Refresh Scopes"
        override val gmailDisconnectAction = "Disconnect"
        override val gmailConnectedToast = "Gmail connected with read & send permissions"
        override val gmailDisconnectedToast = "Google account disconnected"
        override val gmailAuthFailedPrefix = "Google sign-in failed"
        override val careerHeroTitle = "RigCareer AI"
        override val careerHeroBadge = "Oil & Gas Career Agent"
        override val careerHeroSubtitle = "The AI agent scans Gulf & Worldwide drilling jobs, tailors your CV for every role, sends applications, and tracks recruiter replies automatically."
        override val careerHeroFeature1 = "Scans Gulf & Worldwide drilling openings (28/28)"
        override val careerHeroFeature2 = "Tailors CV bullets & Cover Letter per operator"
        override val careerHeroFeature3 = "Tracks replies with smart AI follow-up tips"
        override val careerHeroCta = "Start Now"
        override val careerWizardTitle = "Smart Profile Wizard"
        override val careerWizardSubtitle = "Enter your rig background and skills so the agent can match and tailor roles for you."
        override val careerFullNameLabel = "Full Name"
        override val careerEmailLabel = "Email Address (Outlook / Gmail)"
        override val careerEmailPlaceholder = "name@outlook.com / name@gmail.com"
        override val careerLinkedInLabel = "LinkedIn Profile URL"
        override val careerLinkedInPlaceholder = "https://linkedin.com/in/your-profile"
        override val careerSpecialtyLabel = "Job Title / Specialty"
        override val careerSpecialtyPlaceholder = "e.g., Driller, HSE Officer, Rig Mechanic, Production Operator..."
        override val careerBrowseRolesAction = "Browse Roles"
        override val careerRolePickerTitle = "Select Role / Specialty"
        override val careerRoleSearchHint = "Search roles (Driller, HSE, Mechanic...)"
        override val careerNoRolesFound = "No preset matched — you can type any specialty freely."
        override val careerDeptDrilling = "Drilling & Rig Crew"
        override val careerDeptElectrical = "Electrical & Automation"
        override val careerDeptMechanical = "Mechanical & Maintenance"
        override val careerDeptHse = "HSE & Safety"
        override val careerDeptProduction = "Production & Reservoir"
        override val careerDeptLogistics = "Logistics & Support"
        override val careerExperienceLabel = "Years of Experience"
        override val careerSkillsHeader = "Multi-Discipline Skills & Certifications"
        override val careerSkillCatSafety = "General / Safety Certs"
        override val careerSkillCatOperations = "Operations"
        override val careerSkillCatTechnical = "Technical"
        override val careerCustomSkillLabel = "Add custom skill"
        override val careerCustomSkillHint = "e.g., CompEx, SAP PM, Well Testing..."
        override val careerAddSkillAction = "Add"
        override val careerRegionHeader = "Target Region"
        override val careerRegionAlgeria = "Algeria"
        override val careerRegionGulf = "Gulf"
        override val careerRegionWorldwide = "Worldwide"
        override val careerRegionAll = "All"
        override val careerCvHeader = "Resume / CV"
        override val careerUploadCvButton = "Upload CV (PDF / TXT)"
        override val careerCvAttachedFormat = "Attached: %s"
        override val careerCvPasteLabel = "Or paste your CV text"
        override val careerCvPastePlaceholder = "Summary, rig HP ratings, electrical systems, certifications..."
        override val careerNotesLabel = "Notes & AI Preferences"
        override val careerNotesPlaceholder = "e.g., 28/28 rotation only, minimum salary, excluded countries..."
        override val careerLaunchCta = "Launch AI Hunt"
        override val careerSearchingLabel = "Scanning rigs & tailoring matches..."
        override val careerValidationHint = "Add your email and specialty for sharper job matching."
        override val careerResetProfileAction = "Reset Saved Profile"
        override val careerProfileSavedToast = "Profile saved successfully"
        override val careerEditProfileAction = "Edit Profile"
        override val careerRefreshAction = "Refresh"
        override val careerOfflinePreviewBadge = "Offline Preview Mode"
        override val careerLiveServerBadge = "Live Server Connected"
        override val careerLiveAutoUpdatedBadge = "Live · Auto-updated"
        override val careerLastUpdatedPrefix = "Updated"
        override val careerOpenJobLink = "Open Job"
        override val careerServerFallbackNotice = "Network or server unreachable — showing local preview matches."
        override val careerTabMatches = "Matches"
        override val careerTabCvs = "Tailored CVs"
        override val careerTabTracker = "Tracker"
        override val careerMatchLabel = "Match"
        override val careerViewCvAndApply = "View CV & Apply"
        override val careerAppliedBadge = "Applied"
        override val careerSourcePrefix = "Source"
        override val careerTailoredBulletsHeader = "Tailored CV Bullets"
        override val careerCoverLetterHeader = "English Cover Letter"
        override val careerCopyAction = "Copy"
        override val careerShareAction = "Share"
        override val careerDownloadAction = "Download"
        override val careerApplyNowAction = "Apply Now"
        override val careerSendViaEmailAction = "Apply via Email (Outlook / Gmail)"
        override val careerOpenAndApplyAction = "Copy Letter & Open Job"
        override val careerMarkAsAppliedAction = "Mark as Applied"
        override val careerCandidateHeaderLabel = "CV Contact Header"
        override val careerCoverCopiedOpeningToast = "Cover letter copied! Opening job page..."
        override val careerOpeningEmailToast = "Opening your email app..."
        override val careerNoEmailAppToast = "No email app found — cover letter copied"
        override val careerNoApplyTargetToast = "Cover letter copied to clipboard"
        override val careerCvPdfHeader = "Saved CV PDF Attachment"
        override val careerSelectCvPdfAction = "Select & Save CV (PDF)"
        override val careerChangeCvPdfAction = "Change"
        override val careerRemoveCvPdfAction = "Remove"
        override val careerCvPdfSavedToast = "CV PDF saved for automatic Gmail applications"
        override val careerCvPdfRemovedToast = "Saved CV PDF removed"
        override val careerCvPdfRequiredToast = "Please select and save your CV PDF first"
        override val careerRecipientEmailLabel = "Company / Recruiter Email"
        override val careerRecipientEmailPlaceholder = "hr@company.com"
        override val careerRecipientEmailRequiredToast = "Please enter or paste a valid company email"
        override val careerSendAutoGmailAction = "Send Application with CV via Gmail"
        override val careerSendingGmailLabel = "Sending via Gmail..."
        override val careerGmailSentSuccessToast = "Application & CV sent via Gmail! Marked as Applied."
        override val careerGmailSendFailedPrefix = "Gmail send failed"
        override val careerGmailTokenExpiredToast = "Google session expired — please re-authorize"
        override val careerCopiedMessage = "Copied to clipboard"
        override val careerSavedMessage = "File saved successfully"
        override val careerAppliedSuccessMessage = "Application logged in Tracker"
        override val careerNoMatchesEmpty = "No jobs currently match your exact specialty and experience — updates automatically."
        override val careerNoApplicationsEmpty = "No applications tracked yet. Apply to a matched role first."
        override val careerStatusSent = "Sent"
        override val careerStatusInReview = "In Review"
        override val careerStatusInterview = "Interview"
        override val careerReplyPreviewHeader = "Email Reply Preview"
        override val careerAiSuggestionHeader = "AI Suggestion"
        override val careerSentDatePrefix = "Sent"
        override val careerLocalReplyPlaceholder = "Application submitted with your tailored CV and cover letter. Awaiting recruiter response."
        override val careerLocalSuggestionPlaceholder = "Keep H2S, ATEX, and IWCF documents ready for quick 28/28 mobilization."
        override val monthNames = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        override val hijriMonthNames = listOf(
            "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
            "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban",
            "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
        )
        override val weekdayShort = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        override val weekdayLetter = listOf("M", "T", "W", "T", "F", "S", "S")
    }
}
