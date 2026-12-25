package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.WorkHistory
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CareerProfileStore
import com.example.i18n.AppStrings
import com.example.model.CareerDepartment
import com.example.model.CareerProfile
import com.example.model.CareerRolePresets
import com.example.model.CareerSkillCategory
import com.example.model.CareerSkillPresets
import com.example.model.CareerStep
import com.example.model.TargetRegion
import com.example.ui.CareerUiState
import com.example.ui.CareerViewModel
import com.example.ui.theme.LocalShiftColors
import com.example.ui.theme.SolarAmber

@Composable
fun RigCareerScreen(
    careerState: CareerUiState,
    workerFullName: String,
    serverUrl: String,
    strings: AppStrings,
    viewModel: CareerViewModel,
    modifier: Modifier = Modifier
) {
    val screenContext = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.attachStore(CareerProfileStore(screenContext), serverUrl)
    }

    LaunchedEffect(workerFullName) {
        viewModel.prefillNameIfBlank(workerFullName)
    }

    if (careerState.step != CareerStep.WELCOME) {
        BackHandler {
            val prev = when (careerState.step) {
                CareerStep.COMMAND_CENTER -> CareerStep.WIZARD
                CareerStep.WIZARD -> if (careerState.isProfileSaved) CareerStep.COMMAND_CENTER else CareerStep.WELCOME
                CareerStep.WELCOME -> CareerStep.WELCOME
            }
            viewModel.goToStep(prev)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Crossfade(
            targetState = careerState.step,
            label = "rigcareer_step_crossfade",
            modifier = Modifier.fillMaxSize()
        ) { step ->
            when (step) {
                CareerStep.WELCOME -> HeroWelcomeStep(
                    strings = strings,
                    serverUrlConfigured = serverUrl.isNotBlank(),
                    onStartClick = { viewModel.goToStep(CareerStep.WIZARD) }
                )

                CareerStep.WIZARD -> ProfileWizardStep(
                    profile = careerState.profile,
                    isLoading = careerState.isLoading,
                    isProfileSaved = careerState.isProfileSaved,
                    strings = strings,
                    onBack = {
                        viewModel.goToStep(
                            if (careerState.isProfileSaved) CareerStep.COMMAND_CENTER else CareerStep.WELCOME
                        )
                    },
                    onFullNameChange = viewModel::updateFullName,
                    onEmailChange = viewModel::updateEmail,
                    onLinkedInUrlChange = viewModel::updateLinkedInUrl,
                    onSpecialtyChange = viewModel::updateSpecialty,
                    onYearsChange = viewModel::updateYearsExperience,
                    onToggleSkill = viewModel::toggleSkill,
                    onAddCustomSkill = viewModel::addCustomSkill,
                    onRegionSelect = viewModel::setTargetRegion,
                    onCvImport = viewModel::updateCvImport,
                    onCvRawTextChange = viewModel::updateCvRawText,
                    onNotesChange = viewModel::updateNotes,
                    onLaunch = {
                        Toast.makeText(screenContext, strings.careerProfileSavedToast, Toast.LENGTH_SHORT).show()
                        viewModel.launchSearch(serverUrl)
                    },
                    onReset = viewModel::resetProfile
                )

                CareerStep.COMMAND_CENTER -> RigCareerCommandCenter(
                    state = careerState,
                    serverUrl = serverUrl,
                    strings = strings,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun HeroWelcomeStep(
    strings: AppStrings,
    serverUrlConfigured: Boolean,
    onStartClick: () -> Unit
) {
    val shiftColors = LocalShiftColors.current

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, shiftColors.workAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        shiftColors.heroGradientStart,
                                        shiftColors.heroGradientEnd
                                    )
                                )
                            )
                            .padding(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = SolarAmber.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = SolarAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = strings.careerHeroBadge,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFFDE68A),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                SolarAmber.copy(alpha = 0.35f),
                                                shiftColors.leaveAccent.copy(alpha = 0.15f)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RocketLaunch,
                                    contentDescription = strings.careerHeroTitle,
                                    tint = SolarAmber,
                                    modifier = Modifier.size(38.dp)
                                )
                            }

                            Text(
                                text = strings.careerHeroTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = strings.careerHeroSubtitle,
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color(0xFFCBD5E1),
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(4.dp))

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HeroFeatureRow(
                                    icon = Icons.Outlined.Public,
                                    text = strings.careerHeroFeature1,
                                    accent = shiftColors.todayRing
                                )
                                HeroFeatureRow(
                                    icon = Icons.Filled.Description,
                                    text = strings.careerHeroFeature2,
                                    accent = SolarAmber
                                )
                                HeroFeatureRow(
                                    icon = Icons.Filled.TrackChanges,
                                    text = strings.careerHeroFeature3,
                                    accent = shiftColors.leaveAccent
                                )
                            }

                            Spacer(Modifier.height(8.dp))

                            Button(
                                onClick = onStartClick,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SolarAmber,
                                    contentColor = Color(0xFF0B1120)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("career_start_now_button")
                            ) {
                                Text(
                                    text = strings.careerHeroCta,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = shiftColors.leaveAccent.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = if (serverUrlConfigured) {
                                        strings.careerLiveServerBadge
                                    } else {
                                        strings.careerLiveAutoUpdatedBadge
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFA7F3D0),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroFeatureRow(
    icon: ImageVector,
    text: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFF1F5F9),
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileWizardStep(
    profile: CareerProfile,
    isLoading: Boolean,
    isProfileSaved: Boolean,
    strings: AppStrings,
    onBack: () -> Unit,
    onFullNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onLinkedInUrlChange: (String) -> Unit,
    onSpecialtyChange: (String) -> Unit,
    onYearsChange: (String) -> Unit,
    onToggleSkill: (String) -> Unit,
    onAddCustomSkill: (String) -> Unit,
    onRegionSelect: (TargetRegion) -> Unit,
    onCvImport: (String, String) -> Unit,
    onCvRawTextChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onLaunch: () -> Unit,
    onReset: () -> Unit
) {
    val context = LocalContext.current
    val shiftColors = LocalShiftColors.current
    var showRolePicker by remember { mutableStateOf(false) }
    var customSkillDraft by remember { mutableStateOf("") }

    val presetSkillsSet = remember { CareerSkillPresets.defaultSkills.toSet() }
    val customSelectedSkills = remember(profile.selectedSkills) {
        profile.selectedSkills.filter { it !in presetSkillsSet }.sorted()
    }

    val cvPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveDocumentName(context, uri)
            val textContent = readTextDocumentIfPlain(context, uri, fileName)
            onCvImport(fileName, textContent)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("career_wizard_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.cancelAction
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.careerWizardTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = strings.careerWizardSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Core identity & searchable role selector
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
                        OutlinedTextField(
                            value = profile.fullName,
                            onValueChange = onFullNameChange,
                            label = { Text(strings.careerFullNameLabel) },
                            leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("career_fullname_input")
                        )
                        OutlinedTextField(
                            value = profile.email,
                            onValueChange = onEmailChange,
                            label = { Text(strings.careerEmailLabel) },
                            placeholder = { Text(strings.careerEmailPlaceholder) },
                            leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("career_email_input")
                        )
                        OutlinedTextField(
                            value = profile.linkedInUrl,
                            onValueChange = onLinkedInUrlChange,
                            label = { Text(strings.careerLinkedInLabel) },
                            placeholder = { Text(strings.careerLinkedInPlaceholder) },
                            leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("career_linkedin_input")
                        )
                        OutlinedTextField(
                            value = profile.specialty,
                            onValueChange = onSpecialtyChange,
                            label = { Text(strings.careerSpecialtyLabel) },
                            placeholder = { Text(strings.careerSpecialtyPlaceholder) },
                            leadingIcon = { Icon(Icons.Outlined.Engineering, contentDescription = null) },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showRolePicker = true },
                                    modifier = Modifier.testTag("career_role_picker_icon")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDropDown,
                                        contentDescription = strings.careerBrowseRolesAction
                                    )
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("career_specialty_input")
                        )
                        FilledTonalButton(
                            onClick = { showRolePicker = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("career_browse_roles_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(strings.careerBrowseRolesAction)
                        }
                        OutlinedTextField(
                            value = profile.yearsExperience,
                            onValueChange = onYearsChange,
                            label = { Text(strings.careerExperienceLabel) },
                            leadingIcon = { Icon(Icons.Outlined.WorkHistory, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("career_experience_input")
                        )
                    }
                }
            }

            // Categorized Multi-Discipline Skill Chips + Custom Skill Entry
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
                            text = strings.careerSkillsHeader,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        CareerSkillPresets.categorizedSkills.forEach { group ->
                            val categoryTitle = when (group.category) {
                                CareerSkillCategory.SAFETY_CERTS -> strings.careerSkillCatSafety
                                CareerSkillCategory.OPERATIONS -> strings.careerSkillCatOperations
                                CareerSkillCategory.TECHNICAL -> strings.careerSkillCatTechnical
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = categoryTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = shiftColors.workAccent,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    group.skills.forEach { skill ->
                                        val selected = skill in profile.selectedSkills
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onToggleSkill(skill) },
                                            label = {
                                                Text(
                                                    text = skill,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            modifier = Modifier.testTag(
                                                "career_skill_${skill.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        if (customSelectedSkills.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                customSelectedSkills.forEach { customSkill ->
                                    FilterChip(
                                        selected = true,
                                        onClick = { onToggleSkill(customSkill) },
                                        label = {
                                            Text(
                                                text = customSkill,
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = strings.deleteAction,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = shiftColors.leaveAccent,
                                            selectedLabelColor = Color(0xFF06281E),
                                            selectedTrailingIconColor = Color(0xFF06281E)
                                        )
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = shiftColors.subtleDivider)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customSkillDraft,
                                onValueChange = { customSkillDraft = it },
                                label = { Text(strings.careerCustomSkillLabel) },
                                placeholder = { Text(strings.careerCustomSkillHint) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("career_custom_skill_input")
                            )
                            Button(
                                onClick = {
                                    if (customSkillDraft.isNotBlank()) {
                                        onAddCustomSkill(customSkillDraft)
                                        customSkillDraft = ""
                                    }
                                },
                                enabled = customSkillDraft.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("career_add_custom_skill_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = strings.careerAddSkillAction,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(strings.careerAddSkillAction)
                            }
                        }
                    }
                }
            }

            // Target Region Chips (2x2 clean grid: Algeria, Gulf, Worldwide, All)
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Public,
                                contentDescription = null,
                                tint = shiftColors.todayRing,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.careerRegionHeader,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        val regionRows = listOf(
                            listOf(
                                TargetRegion.ALGERIA to strings.careerRegionAlgeria,
                                TargetRegion.GULF to strings.careerRegionGulf
                            ),
                            listOf(
                                TargetRegion.WORLDWIDE to strings.careerRegionWorldwide,
                                TargetRegion.ALL to strings.careerRegionAll
                            )
                        )

                        regionRows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { (region, label) ->
                                    val selected = profile.targetRegion == region
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onRegionSelect(region) },
                                        label = {
                                            Text(
                                                text = label,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = shiftColors.leaveAccent,
                                            selectedLabelColor = Color(0xFF06281E)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("career_region_${region.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // CV Upload (zero-permission SAF) + Paste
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
                            text = strings.careerCvHeader,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(
                            onClick = {
                                cvPickerLauncher.launch(arrayOf("application/pdf", "text/plain"))
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("career_upload_cv_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.UploadFile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(strings.careerUploadCvButton)
                        }

                        if (profile.cvFileName.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = shiftColors.leaveFill,
                                border = BorderStroke(1.dp, shiftColors.leaveBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = shiftColors.leaveAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = String.format(strings.careerCvAttachedFormat, profile.cvFileName),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = shiftColors.leaveContent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = profile.cvRawText,
                            onValueChange = onCvRawTextChange,
                            label = { Text(strings.careerCvPasteLabel) },
                            placeholder = { Text(strings.careerCvPastePlaceholder) },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("career_cv_paste_input")
                        )

                        OutlinedTextField(
                            value = profile.notesAndPreferences,
                            onValueChange = onNotesChange,
                            label = { Text(strings.careerNotesLabel) },
                            placeholder = { Text(strings.careerNotesPlaceholder) },
                            leadingIcon = { Icon(Icons.Outlined.Notes, contentDescription = null) },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("career_notes_input")
                        )
                    }
                }
            }

            item {
                Text(
                    text = strings.careerValidationHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onLaunch,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SolarAmber,
                        contentColor = Color(0xFF0B1120)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("career_launch_hunt_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = Color(0xFF0B1120)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings.careerSearchingLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.RocketLaunch,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.careerLaunchCta,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                if (isProfileSaved) {
                    Spacer(Modifier.height(6.dp))
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        TextButton(
                            onClick = onReset,
                            enabled = !isLoading,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("career_reset_profile_button")
                        ) {
                            Text(
                                text = strings.careerResetProfileAction,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showRolePicker) {
        SearchableRolePickerDialog(
            strings = strings,
            currentSpecialty = profile.specialty,
            onDismiss = { showRolePicker = false },
            onRoleSelected = { chosen ->
                onSpecialtyChange(chosen)
                showRolePicker = false
            }
        )
    }
}

@Composable
private fun SearchableRolePickerDialog(
    strings: AppStrings,
    currentSpecialty: String,
    onDismiss: () -> Unit,
    onRoleSelected: (String) -> Unit
) {
    val shiftColors = LocalShiftColors.current
    var query by remember { mutableStateOf("") }

    val filteredGroups = remember(query, strings) {
        val q = query.trim().lowercase()
        CareerRolePresets.departmentGroups.mapNotNull { group ->
            val deptTitle = departmentLabel(group.department, strings)
            val matchingRoles = if (q.isEmpty()) {
                group.roles
            } else {
                group.roles.filter { role ->
                    role.lowercase().contains(q) || deptTitle.lowercase().contains(q)
                }
            }
            if (matchingRoles.isEmpty()) null else deptTitle to matchingRoles
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = {
            Text(
                text = strings.careerRolePickerTitle,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.careerRoleSearchHint) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = strings.cancelAction)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("career_role_search_input")
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (filteredGroups.isEmpty()) {
                        item {
                            Text(
                                text = strings.careerNoRolesFound,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    } else {
                        filteredGroups.forEach { (deptTitle, roles) ->
                            item(key = "dept_$deptTitle") {
                                Text(
                                    text = deptTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = shiftColors.workAccent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                )
                            }
                            items(roles, key = { "${deptTitle}_$it" }) { role ->
                                val isCurrent = role.equals(currentSpecialty.trim(), ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isCurrent) {
                                        shiftColors.workFill
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    },
                                    border = if (isCurrent) {
                                        BorderStroke(1.dp, shiftColors.workBorder)
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onRoleSelected(role) }
                                ) {
                                    Text(
                                        text = role,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isCurrent) {
                                            shiftColors.workContent
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(strings.cancelAction)
            }
        }
    )
}

private fun departmentLabel(dept: CareerDepartment, strings: AppStrings): String = when (dept) {
    CareerDepartment.DRILLING_CREW -> strings.careerDeptDrilling
    CareerDepartment.ELECTRICAL_AUTOMATION -> strings.careerDeptElectrical
    CareerDepartment.MECHANICAL_MAINTENANCE -> strings.careerDeptMechanical
    CareerDepartment.HSE_SAFETY -> strings.careerDeptHse
    CareerDepartment.PRODUCTION_RESERVOIR -> strings.careerDeptProduction
    CareerDepartment.LOGISTICS_SUPPORT -> strings.careerDeptLogistics
}

private fun resolveDocumentName(context: Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
    }.getOrNull().orEmpty().ifBlank { "resume.pdf" }
}

private fun readTextDocumentIfPlain(context: Context, uri: Uri, fileName: String): String {
    val mime = context.contentResolver.getType(uri).orEmpty()
    val looksText = mime.startsWith("text/") || fileName.lowercase().endsWith(".txt")
    if (!looksText) return ""
    return runCatching {
        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
            reader.readText().take(8_000)
        }.orEmpty()
    }.getOrDefault("")
}
