package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.GmailAuthManager
import com.example.data.GmailAuthOutcome
import com.example.data.GmailUnauthorizedException
import com.example.data.SavedCvPdf
import com.example.i18n.AppStrings
import com.example.model.ApplicationRecord
import com.example.model.ApplicationStatus
import com.example.model.CareerInnerTab
import com.example.model.CareerProfile
import com.example.model.CareerStep
import com.example.model.CareerTextFormatter
import com.example.model.JobMatch
import com.example.model.isJobBoardName
import com.example.ui.CareerUiState
import com.example.ui.CareerViewModel
import com.example.ui.theme.LocalShiftColors
import com.example.ui.theme.SolarAmber
import kotlinx.coroutines.launch

@Composable
fun RigCareerCommandCenter(
    state: CareerUiState,
    serverUrl: String,
    strings: AppStrings,
    viewModel: CareerViewModel
) {
    val shiftColors = LocalShiftColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    val gmailAuthManager = remember(context) { GmailAuthManager(context) }
    var pendingDownloadContent by remember { mutableStateOf("") }
    var pendingGmailSend by remember { mutableStateOf<PendingGmailSend?>(null) }

    val saveDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null && pendingDownloadContent.isNotEmpty()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(pendingDownloadContent.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                Toast.makeText(context, strings.careerSavedMessage, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val cvPdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.saveCvPdfFromUri(context, uri) { result ->
                if (result.isSuccess) {
                    Toast.makeText(context, strings.careerCvPdfSavedToast, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(
                        context,
                        result.exceptionOrNull()?.message ?: strings.careerCvPdfRequiredToast,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    fun executeGmailSend(accessToken: String, pending: PendingGmailSend) {
        viewModel.sendApplicationViaGmail(
            context = context,
            authManager = gmailAuthManager,
            accessToken = accessToken,
            job = pending.job,
            recipientEmail = pending.recipientEmail,
            subject = pending.subject,
            coverLetterBody = pending.body,
            replyPlaceholder = strings.careerLocalReplyPlaceholder,
            suggestionPlaceholder = strings.careerLocalSuggestionPlaceholder
        ) { sendResult ->
            when {
                sendResult.isSuccess -> {
                    Toast.makeText(context, strings.careerGmailSentSuccessToast, Toast.LENGTH_LONG).show()
                }
                sendResult.exceptionOrNull() is GmailUnauthorizedException -> {
                    Toast.makeText(context, strings.careerGmailTokenExpiredToast, Toast.LENGTH_LONG).show()
                }
                else -> {
                    val detail = sendResult.exceptionOrNull()?.message.orEmpty()
                    Toast.makeText(
                        context,
                        "${strings.careerGmailSendFailedPrefix}: $detail",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    val gmailAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        val pending = pendingGmailSend
        pendingGmailSend = null
        if (activityResult.resultCode == Activity.RESULT_OK) {
            when (val outcome = gmailAuthManager.parseAuthorizationResultFromIntent(activityResult.data)) {
                is GmailAuthOutcome.Authorized -> {
                    viewModel.onGmailAuthorized(gmailAuthManager, outcome.accessToken, outcome.grantedScopes)
                    if (pending != null) {
                        executeGmailSend(outcome.accessToken, pending)
                    }
                }
                is GmailAuthOutcome.Failed -> {
                    Toast.makeText(
                        context,
                        "${strings.gmailAuthFailedPrefix}: ${outcome.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
                is GmailAuthOutcome.NeedsResolution -> Unit
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // Header Card
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, shiftColors.subtleDivider),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.careerHeroTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = listOf(
                                    state.profile.fullName.ifBlank { strings.careerWizardTitle },
                                    state.profile.specialty,
                                    state.profile.yearsExperience.takeIf { it.isNotBlank() }?.let { "$it+" }
                                ).filterNotNull().filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.refreshFromServer(serverUrl) },
                                enabled = !state.isLoading,
                                modifier = Modifier.testTag("career_refresh_button")
                            ) {
                                if (state.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = strings.careerRefreshAction,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(
                                onClick = { viewModel.goToStep(CareerStep.WIZARD) },
                                modifier = Modifier.testTag("career_edit_profile_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = strings.careerEditProfileAction,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    val isLive = state.lastSyncedWithServer && !state.isOfflinePreview
                    val statusBadgeLabel = when {
                        isLive && state.isLiveGitHubFeed -> strings.careerLiveAutoUpdatedBadge
                        isLive -> strings.careerLiveServerBadge
                        else -> strings.careerOfflinePreviewBadge
                    }
                    val formattedUpdatedAt = remember(state.lastUpdatedAt) {
                        formatUpdatedTimestamp(state.lastUpdatedAt)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isLive) shiftColors.leaveFill else shiftColors.workFill,
                                border = BorderStroke(
                                    1.dp,
                                    if (isLive) shiftColors.leaveBorder else shiftColors.workBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isLive) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                                        contentDescription = null,
                                        tint = if (isLive) shiftColors.leaveAccent else shiftColors.workAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = statusBadgeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isLive) shiftColors.leaveContent else shiftColors.workContent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (isLive && formattedUpdatedAt != null) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = "${strings.careerLastUpdatedPrefix}: $formattedUpdatedAt",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (state.errorMessage != null) {
                            Text(
                                text = strings.careerServerFallbackNotice,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 3 Inner Tabs
            val tabs = listOf(
                CareerInnerTab.MATCHES to strings.careerTabMatches,
                CareerInnerTab.CVS to strings.careerTabCvs,
                CareerInnerTab.TRACKER to strings.careerTabTracker
            )
            val selectedIndex = tabs.indexOfFirst { it.first == state.innerTab }.coerceAtLeast(0)

            TabRow(
                selectedTabIndex = selectedIndex,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                tabs.forEach { (tab, label) ->
                    Tab(
                        selected = state.innerTab == tab,
                        onClick = { viewModel.selectInnerTab(tab) },
                        text = {
                            Text(
                                text = label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (state.innerTab == tab) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier.testTag("career_inner_tab_${tab.name.lowercase()}")
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            when (state.innerTab) {
                CareerInnerTab.MATCHES -> MatchesTabContent(
                    matches = state.matches,
                    appliedJobIds = state.appliedJobIds,
                    specialty = state.profile.specialty,
                    yearsExperience = state.profile.yearsExperience,
                    strings = strings,
                    onEditProfile = { viewModel.goToStep(CareerStep.WIZARD) },
                    onViewCvAndApply = { jobId -> viewModel.openTailoredCvForJob(jobId) }
                )

                CareerInnerTab.CVS -> TailoredCvsTabContent(
                    matches = state.matches,
                    selectedJob = state.selectedJobForCv,
                    profile = state.profile,
                    appliedJobIds = state.appliedJobIds,
                    savedCvPdf = state.savedCvPdf,
                    isSendingGmail = state.isSendingGmail,
                    jobEmailOverrides = state.jobEmailOverrides,
                    strings = strings,
                    onSelectJob = viewModel::selectJobForCv,
                    onRecipientEmailChange = viewModel::updateJobRecipientEmail,
                    onPickCvPdf = { cvPdfPickerLauncher.launch(arrayOf("application/pdf")) },
                    onRemoveCvPdf = {
                        viewModel.clearSavedCv(context)
                        Toast.makeText(context, strings.careerCvPdfRemovedToast, Toast.LENGTH_SHORT).show()
                    },
                    onSendAutoGmail = { job, recipientEmail, subject, body ->
                        val cleanedEmail = CareerTextFormatter.extractEmailAddress(recipientEmail)
                        if (cleanedEmail.isBlank()) {
                            Toast.makeText(context, strings.careerRecipientEmailRequiredToast, Toast.LENGTH_LONG).show()
                            return@TailoredCvsTabContent
                        }
                        if (state.savedCvPdf == null) {
                            Toast.makeText(context, strings.careerCvPdfRequiredToast, Toast.LENGTH_LONG).show()
                            return@TailoredCvsTabContent
                        }
                        val pending = PendingGmailSend(job, cleanedEmail, subject, body)
                        val cachedToken = gmailAuthManager.getCachedAccessToken()
                        if (!cachedToken.isNullOrBlank()) {
                            executeGmailSend(cachedToken, pending)
                        } else {
                            coroutineScope.launch {
                                when (val outcome = gmailAuthManager.requestAuthorization()) {
                                    is GmailAuthOutcome.Authorized -> {
                                        viewModel.onGmailAuthorized(
                                            gmailAuthManager,
                                            outcome.accessToken,
                                            outcome.grantedScopes
                                        )
                                        executeGmailSend(outcome.accessToken, pending)
                                    }
                                    is GmailAuthOutcome.NeedsResolution -> {
                                        pendingGmailSend = pending
                                        val senderRequest = IntentSenderRequest.Builder(
                                            outcome.pendingIntent.intentSender
                                        ).build()
                                        gmailAuthLauncher.launch(senderRequest)
                                    }
                                    is GmailAuthOutcome.Failed -> {
                                        Toast.makeText(
                                            context,
                                            "${strings.gmailAuthFailedPrefix}: ${outcome.message}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                        }
                    },
                    onCopy = { text ->
                        clipboard.setText(AnnotatedString(text))
                        Toast.makeText(context, strings.careerCopiedMessage, Toast.LENGTH_SHORT).show()
                    },
                    onShare = { subject, text ->
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, subject)
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(intent, strings.careerShareAction))
                    },
                    onDownload = { filename, text ->
                        pendingDownloadContent = text
                        saveDocumentLauncher.launch(filename)
                    },
                    onApplyViaEmail = { _, recruiterEmail, subject, body ->
                        val mailtoString = CareerTextFormatter.buildMailtoUriString(
                            recruiterEmail = recruiterEmail,
                            subject = subject,
                            body = body
                        )
                        val emailIntent = Intent(Intent.ACTION_SENDTO, Uri.parse(mailtoString)).apply {
                            putExtra(Intent.EXTRA_EMAIL, arrayOf(recruiterEmail))
                            putExtra(Intent.EXTRA_SUBJECT, subject)
                            putExtra(Intent.EXTRA_TEXT, body)
                        }
                        val opened = runCatching { context.startActivity(emailIntent) }.isSuccess
                        if (opened) {
                            Toast.makeText(context, strings.careerOpeningEmailToast, Toast.LENGTH_SHORT).show()
                        } else {
                            clipboard.setText(AnnotatedString(body))
                            Toast.makeText(context, strings.careerNoEmailAppToast, Toast.LENGTH_LONG).show()
                        }
                    },
                    onCopyAndOpenExternal = { url, coverLetter ->
                        clipboard.setText(AnnotatedString(coverLetter))
                        Toast.makeText(context, strings.careerCoverCopiedOpeningToast, Toast.LENGTH_SHORT).show()
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    },
                    onCopyOnly = { coverLetter ->
                        clipboard.setText(AnnotatedString(coverLetter))
                        Toast.makeText(context, strings.careerNoApplyTargetToast, Toast.LENGTH_SHORT).show()
                    },
                    onMarkApplied = { job ->
                        viewModel.applyToJob(
                            job = job,
                            replyPlaceholder = strings.careerLocalReplyPlaceholder,
                            suggestionPlaceholder = strings.careerLocalSuggestionPlaceholder
                        )
                        Toast.makeText(context, strings.careerAppliedSuccessMessage, Toast.LENGTH_SHORT).show()
                    }
                )

                CareerInnerTab.TRACKER -> TrackerTabContent(
                    applications = state.applications,
                    strings = strings
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MatchesTabContent(
    matches: List<JobMatch>,
    appliedJobIds: Set<String>,
    specialty: String,
    yearsExperience: String,
    strings: AppStrings,
    onEditProfile: () -> Unit,
    onViewCvAndApply: (String) -> Unit
) {
    val shiftColors = LocalShiftColors.current

    if (matches.isEmpty()) {
        StrictMatchesEmptyStateCard(
            message = strings.careerNoMatchesEmpty,
            specialty = specialty,
            yearsExperience = yearsExperience,
            editProfileLabel = strings.careerEditProfileAction,
            onEditProfile = onEditProfile
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        itemsIndexed(matches, key = { index, job -> "${job.id}_$index" }) { _, job ->
            val isApplied = job.id in appliedJobIds
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, shiftColors.subtleDivider),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("career_job_card_${job.id}")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        MatchScoreRing(score = job.matchScore)

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = job.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = job.company,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = shiftColors.workAccent
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = job.location,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (job.summary.isNotBlank()) {
                        Text(
                            text = job.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CompactPill(
                            text = job.rotation,
                            bg = shiftColors.leaveFill,
                            fg = shiftColors.leaveContent,
                            icon = Icons.Filled.Schedule
                        )
                        CompactPill(
                            text = "${strings.careerSourcePrefix}: ${job.source}",
                            bg = shiftColors.customFill,
                            fg = shiftColors.customBadge
                        )
                        job.tags.take(3).forEach { tag ->
                            CompactPill(
                                text = tag,
                                bg = MaterialTheme.colorScheme.surfaceVariant,
                                fg = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val context = LocalContext.current
                        Text(
                            text = job.salaryRange,
                            style = MaterialTheme.typography.labelMedium,
                            color = shiftColors.leaveAccent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        val validUrl = job.applyUrl.trim().takeIf {
                            it.startsWith("https://", ignoreCase = true) ||
                                it.startsWith("http://", ignoreCase = true)
                        }
                        if (validUrl != null) {
                            IconButton(
                                onClick = {
                                    runCatching {
                                        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(validUrl))
                                        context.startActivity(viewIntent)
                                    }
                                },
                                modifier = Modifier.testTag("career_open_url_${job.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.OpenInNew,
                                    contentDescription = strings.careerOpenJobLink,
                                    tint = shiftColors.todayRing
                                )
                            }
                        }
                        Button(
                            onClick = { onViewCvAndApply(job.id) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isApplied) shiftColors.leaveAccent else SolarAmber,
                                contentColor = Color(0xFF0B1120)
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("career_view_cv_${job.id}")
                        ) {
                            Icon(
                                imageVector = if (isApplied) Icons.Filled.CheckCircle else Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isApplied) strings.careerAppliedBadge else strings.careerViewCvAndApply,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

private data class PendingGmailSend(
    val job: JobMatch,
    val recipientEmail: String,
    val subject: String,
    val body: String
)

@Composable
private fun TailoredCvsTabContent(
    matches: List<JobMatch>,
    selectedJob: JobMatch?,
    profile: CareerProfile,
    appliedJobIds: Set<String>,
    savedCvPdf: SavedCvPdf?,
    isSendingGmail: Boolean,
    jobEmailOverrides: Map<String, String>,
    strings: AppStrings,
    onSelectJob: (String) -> Unit,
    onRecipientEmailChange: (String, String) -> Unit,
    onPickCvPdf: () -> Unit,
    onRemoveCvPdf: () -> Unit,
    onSendAutoGmail: (JobMatch, String, String, String) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String, String) -> Unit,
    onDownload: (String, String) -> Unit,
    onApplyViaEmail: (JobMatch, String, String, String) -> Unit,
    onCopyAndOpenExternal: (String, String) -> Unit,
    onCopyOnly: (String) -> Unit,
    onMarkApplied: (JobMatch) -> Unit
) {
    val shiftColors = LocalShiftColors.current

    if (selectedJob == null) {
        EmptyStateCard(text = strings.careerNoMatchesEmpty)
        return
    }

    val isApplied = selectedJob.id in appliedJobIds
    val candidateName = profile.fullName.ifBlank { "OilShift Candidate" }
    val cvContactHeader = remember(candidateName, profile.email, profile.linkedInUrl) {
        CareerTextFormatter.buildCvContactHeader(
            candidateName = candidateName,
            email = profile.email,
            linkedInUrl = profile.linkedInUrl
        )
    }
    val finalCoverLetter = remember(selectedJob.coverLetter, profile.email, profile.linkedInUrl) {
        CareerTextFormatter.appendContactSignature(
            coverLetter = selectedJob.coverLetter,
            email = profile.email,
            linkedInUrl = profile.linkedInUrl
        )
    }
    val detectedRecruiterEmail = remember(selectedJob) {
        CareerTextFormatter.resolveRecruiterEmail(selectedJob)
    }
    val recipientEmailDraft = jobEmailOverrides[selectedJob.id] ?: detectedRecruiterEmail
    val validRecipientEmail = remember(recipientEmailDraft) {
        CareerTextFormatter.extractEmailAddress(recipientEmailDraft)
    }
    val emailSubject = remember(selectedJob, candidateName) {
        if (isJobBoardName(selectedJob.company)) {
            "Application: ${selectedJob.title} - $candidateName"
        } else {
            "Application: ${selectedJob.title} at ${selectedJob.company} - $candidateName"
        }
    }
    val validExternalUrl = remember(selectedJob.applyUrl) {
        selectedJob.applyUrl.trim().takeIf {
            it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("http://", ignoreCase = true)
        }
    }
    val combinedDoc = remember(selectedJob, cvContactHeader, finalCoverLetter) {
        buildString {
            if (cvContactHeader.isNotBlank()) {
                appendLine(cvContactHeader)
                appendLine()
            }
            appendLine("${selectedJob.title} — ${selectedJob.company}")
            appendLine("${selectedJob.location} | ${selectedJob.rotation}")
            appendLine()
            appendLine("TAILORED CV BULLETS:")
            selectedJob.tailoredBullets.forEach { appendLine("• $it") }
            appendLine()
            appendLine("COVER LETTER:")
            appendLine(finalCoverLetter)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                matches.forEach { job ->
                    val selected = job.id == selectedJob.id
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectJob(job.id) },
                        label = { Text(job.company, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("career_cv_chip_${job.id}")
                    )
                }
            }
        }

        // Tailored Bullets Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, shiftColors.subtleDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${selectedJob.company} • ${selectedJob.title}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = shiftColors.workAccent
                    )
                    if (cvContactHeader.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = strings.careerCandidateHeaderLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = cvContactHeader,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = strings.careerTailoredBulletsHeader,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            selectedJob.tailoredBullets.forEach { bullet ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "•",
                                        color = SolarAmber,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = bullet,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Cover Letter Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, shiftColors.subtleDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.careerCoverLetterHeader,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = finalCoverLetter,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Gmail Auto-Apply Card: Saved CV PDF + editable Company Email + Auto Send Button
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, shiftColors.subtleDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.careerCvPdfHeader,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    if (savedCvPdf != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = shiftColors.leaveFill,
                            border = BorderStroke(1.dp, shiftColors.leaveBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AttachFile,
                                    contentDescription = null,
                                    tint = shiftColors.leaveAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = savedCvPdf.fileName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = shiftColors.leaveContent,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = savedCvPdf.formattedSize(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = shiftColors.leaveContent.copy(alpha = 0.85f)
                                    )
                                }
                                OutlinedButton(
                                    onClick = onPickCvPdf,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("career_change_cv_pdf_button")
                                ) {
                                    Text(strings.careerChangeCvPdfAction, style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(
                                    onClick = onRemoveCvPdf,
                                    modifier = Modifier.testTag("career_remove_cv_pdf_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = strings.careerRemoveCvPdfAction,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onPickCvPdf,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("career_pick_cv_pdf_button")
                        ) {
                            Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.careerSelectCvPdfAction)
                        }
                    }

                    OutlinedTextField(
                        value = recipientEmailDraft,
                        onValueChange = { onRecipientEmailChange(selectedJob.id, it) },
                        label = { Text(strings.careerRecipientEmailLabel) },
                        placeholder = { Text(strings.careerRecipientEmailPlaceholder) },
                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("career_recipient_email_input")
                    )

                    Button(
                        onClick = {
                            onSendAutoGmail(selectedJob, recipientEmailDraft, emailSubject, finalCoverLetter)
                        },
                        enabled = !isSendingGmail,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = shiftColors.leaveAccent,
                            contentColor = Color(0xFF06281E)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("career_send_auto_gmail_button")
                    ) {
                        if (isSendingGmail) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF06281E)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.careerSendingGmailLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.careerSendAutoGmailAction,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Copy / Share / Download actions + External / Manual Apply + Mark as Applied
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onCopy(combinedDoc) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("career_cv_copy_button")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.careerCopyAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { onShare("${selectedJob.company} - ${selectedJob.title}", combinedDoc) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("career_cv_share_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.careerShareAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        val safeCompany = selectedJob.company.lowercase().replace(Regex("[^a-z0-9]+"), "_")
                        onDownload("cv_cover_${safeCompany}.txt", combinedDoc)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("career_cv_download_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.careerDownloadAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    if (validRecipientEmail.isNotBlank()) {
                        onApplyViaEmail(selectedJob, validRecipientEmail, emailSubject, finalCoverLetter)
                    } else if (validExternalUrl != null) {
                        onCopyAndOpenExternal(validExternalUrl, finalCoverLetter)
                    } else {
                        onCopyOnly(finalCoverLetter)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SolarAmber,
                    contentColor = Color(0xFF0B1120)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("career_apply_now_button")
            ) {
                Icon(
                    imageVector = when {
                        validRecipientEmail.isNotBlank() -> Icons.Outlined.Email
                        validExternalUrl != null -> Icons.Filled.OpenInNew
                        else -> Icons.Filled.ContentCopy
                    },
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when {
                        validRecipientEmail.isNotBlank() -> strings.careerSendViaEmailAction
                        validExternalUrl != null -> strings.careerOpenAndApplyAction
                        else -> strings.careerCopyAction
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(8.dp))
            if (isApplied) {
                Button(
                    onClick = {},
                    enabled = false,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        disabledContainerColor = shiftColors.leaveFill,
                        disabledContentColor = shiftColors.leaveContent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("career_mark_applied_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.careerAppliedBadge,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                OutlinedButton(
                    onClick = { onMarkApplied(selectedJob) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, shiftColors.leaveBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("career_mark_applied_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = shiftColors.leaveAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.careerMarkAsAppliedAction,
                        color = shiftColors.leaveContent,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun TrackerTabContent(
    applications: List<ApplicationRecord>,
    strings: AppStrings
) {
    val shiftColors = LocalShiftColors.current

    if (applications.isEmpty()) {
        EmptyStateCard(text = strings.careerNoApplicationsEmpty)
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(applications, key = { it.id }) { record ->
            val (badgeBg, badgeBorder, badgeFg, badgeLabel) = when (record.status) {
                ApplicationStatus.INTERVIEW -> Quad(
                    shiftColors.leaveFill,
                    shiftColors.leaveBorder,
                    shiftColors.leaveContent,
                    strings.careerStatusInterview
                )
                ApplicationStatus.IN_REVIEW -> Quad(
                    shiftColors.workFill,
                    shiftColors.workBorder,
                    shiftColors.workContent,
                    strings.careerStatusInReview
                )
                ApplicationStatus.SENT -> Quad(
                    shiftColors.customFill,
                    shiftColors.customBadge.copy(alpha = 0.5f),
                    shiftColors.customBadge,
                    strings.careerStatusSent
                )
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, shiftColors.subtleDivider),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("career_tracker_card_${record.id}")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = record.roleTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = listOf(record.company, record.location).filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = shiftColors.workAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${strings.careerSentDatePrefix}: ${record.sentDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = badgeBg,
                            border = BorderStroke(1.dp, badgeBorder)
                        ) {
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeFg,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (record.replyPreview.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Email,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = strings.careerReplyPreviewHeader,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = record.replyPreview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (record.aiSuggestion.isNotBlank()) {
                        HorizontalDivider(color = shiftColors.subtleDivider)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = SolarAmber,
                                modifier = Modifier
                                    .size(16.dp)
                                    .padding(top = 2.dp)
                            )
                            Column {
                                Text(
                                    text = strings.careerAiSuggestionHeader,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SolarAmber,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = record.aiSuggestion,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun MatchScoreRing(score: Int) {
    val shiftColors = LocalShiftColors.current
    val ringColor = when {
        score >= 90 -> shiftColors.leaveAccent
        score >= 80 -> SolarAmber
        else -> shiftColors.todayRing
    }
    val trackColor = shiftColors.subtleDivider
    val sweep = (score.coerceIn(0, 100) / 100f) * 360f

    Box(
        modifier = Modifier.size(58.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = "$score%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = ringColor
            )
        }
    }
}

@Composable
private fun CompactPill(
    text: String,
    bg: Color,
    fg: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(12.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StrictMatchesEmptyStateCard(
    message: String,
    specialty: String,
    yearsExperience: String,
    editProfileLabel: String,
    onEditProfile: () -> Unit
) {
    val shiftColors = LocalShiftColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, shiftColors.subtleDivider),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("career_strict_empty_state")
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = shiftColors.workFill,
                    border = BorderStroke(1.dp, shiftColors.workBorder)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SearchOff,
                        contentDescription = null,
                        tint = shiftColors.workAccent,
                        modifier = Modifier
                            .padding(14.dp)
                            .size(28.dp)
                    )
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                if (specialty.isNotBlank() || yearsExperience.isNotBlank()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (specialty.isNotBlank()) {
                            CompactPill(
                                text = specialty,
                                bg = shiftColors.customFill,
                                fg = shiftColors.customBadge
                            )
                        }
                        if (yearsExperience.isNotBlank()) {
                            CompactPill(
                                text = "$yearsExperience+",
                                bg = shiftColors.leaveFill,
                                fg = shiftColors.leaveContent
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = onEditProfile,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("career_empty_edit_profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = editProfileLabel,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyStateCard(text: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(24.dp)
            )
        }
    }
}

private fun formatUpdatedTimestamp(raw: String?): String? {
    val value = raw?.trim().orEmpty()
    if (value.isEmpty()) return null
    val match = Regex("""^(\d{4}-\d{2}-\d{2})T(\d{2}:\d{2})""").find(value)
    return if (match != null) {
        "${match.groupValues[1]} ${match.groupValues[2]} UTC"
    } else {
        value.take(24)
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
