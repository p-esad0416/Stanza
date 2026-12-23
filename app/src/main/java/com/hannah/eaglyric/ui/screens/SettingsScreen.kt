package com.hannah.eaglyric.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import com.hannah.eaglyric.ui.HomeUiState
import com.hannah.eaglyric.ui.components.PrimaryInkButton
import com.hannah.eaglyric.ui.components.SecondaryHairlineButton
import com.hannah.eaglyric.ui.theme.EaglyricColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: HomeUiState,
    adminAuthBusy: Boolean,
    adminAuthError: String?,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onThemeButtonPositioned: (Offset) -> Unit,
    onToggleAutoUpdate: () -> Unit,
    onAdminSignIn: (String, String) -> Unit,
    onAdminRecheckRole: () -> Unit,
    onAdminSignOut: () -> Unit,
    onClearAdminError: () -> Unit,
    onAdminSendReset: (String) -> Unit,
    onNavigateToSuperadmin: () -> Unit
) {
    val context = LocalContext.current

    Scaffold(
        containerColor = EaglyricColors.CanvasWarm,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                        color = EaglyricColors.InkCharcoal,
                        modifier = Modifier.semantics { heading() }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Back",
                            tint = EaglyricColors.InkCharcoal
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EaglyricColors.SurfaceWhite,
                    scrolledContainerColor = EaglyricColors.SurfaceWhite
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // ── APPEARANCE ──────────────────────────────────────────────────────
            item {
                SettingsSectionLabel(text = "APPEARANCE")
            }
            item {
                SettingsCard {
                    SettingsRow(
                        icon = {
                            Icon(
                                imageVector = if (uiState.isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = null,
                                tint = EaglyricColors.InkCharcoal,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        label = if (uiState.isDarkTheme) "Light mode" else "Dark mode",
                        sublabel = if (uiState.isDarkTheme) "Currently dark" else "Currently light",
                        trailingContent = {
                            Box(
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    val pos = coords.positionInRoot()
                                    onThemeButtonPositioned(
                                        Offset(
                                            x = pos.x + coords.size.width / 2f,
                                            y = pos.y + coords.size.height / 2f
                                        )
                                    )
                                }
                            ) {
                                Switch(
                                    checked = uiState.isDarkTheme,
                                    onCheckedChange = { onToggleTheme() },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = EaglyricColors.SurfaceWhite,
                                        checkedTrackColor = EaglyricColors.InkCharcoal,
                                        uncheckedThumbColor = EaglyricColors.InkCharcoal,
                                        uncheckedTrackColor = EaglyricColors.SurfaceMuted,
                                        uncheckedBorderColor = EaglyricColors.BorderStrong
                                    )
                                )
                            }
                        },
                        onClick = onToggleTheme
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }

            // ── ACCOUNT ─────────────────────────────────────────────────────────
            item {
                SettingsSectionLabel(text = "ACCOUNT")
            }
            item {
                AccountSection(
                    uiState = uiState,
                    adminAuthBusy = adminAuthBusy,
                    adminAuthError = adminAuthError,
                    onAdminSignIn = onAdminSignIn,
                    onAdminRecheckRole = onAdminRecheckRole,
                    onAdminSignOut = onAdminSignOut,
                    onClearAdminError = onClearAdminError,
                    onAdminSendReset = onAdminSendReset
                )
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }

            // ── APP ─────────────────────────────────────────────────────────────
            item {
                SettingsSectionLabel(text = "APP")
            }
            item {
                SettingsCard {
                    SettingsRow(
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.SystemUpdateAlt,
                                contentDescription = null,
                                tint = EaglyricColors.InkCharcoal,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        label = "Auto-update",
                        sublabel = if (uiState.autoUpdateEnabled) "Updates install automatically" else "Updates disabled",
                        trailingContent = {
                            Switch(
                                checked = uiState.autoUpdateEnabled,
                                onCheckedChange = { onToggleAutoUpdate() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = EaglyricColors.SurfaceWhite,
                                    checkedTrackColor = EaglyricColors.InkCharcoal,
                                    uncheckedThumbColor = EaglyricColors.InkCharcoal,
                                    uncheckedTrackColor = EaglyricColors.SurfaceMuted,
                                    uncheckedBorderColor = EaglyricColors.BorderStrong
                                )
                            )
                        },
                        onClick = onToggleAutoUpdate
                    )
                    HorizontalDivider(color = EaglyricColors.BorderHairline)
                    SettingsRow(
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                tint = EaglyricColors.InkCharcoal,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        label = "Share app",
                        sublabel = "Share the download link",
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "https://github.com/p-esad0416/Stanza/releases/latest")
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Stanza"))
                        }
                    )
                    HorizontalDivider(color = EaglyricColors.BorderHairline)
                    val pkgInfo = remember(context) {
                        context.packageManager.getPackageInfo(context.packageName, 0)
                    }
                    SettingsRow(
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = EaglyricColors.InkCharcoal,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        label = "Stanza v${pkgInfo.versionName}",
                        sublabel = "Build ${PackageInfoCompat.getLongVersionCode(pkgInfo)}",
                        trailingContent = { /* non-tappable, no arrow */ },
                        onClick = {}
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }

            // ── SUPERADMIN ───────────────────────────────────────────────────────
            if (uiState.isSuperAdmin) {
                item {
                    SettingsSectionLabel(text = "SUPERADMIN")
                }
                item {
                    SettingsCard {
                        SettingsRow(
                            icon = {
                                Icon(
                                    imageVector = Icons.Outlined.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = EaglyricColors.SurfaceWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            iconBg = EaglyricColors.InkCharcoal,
                            label = "Superadmin Panel",
                            sublabel = "Manage accounts, audit logs, stats",
                            onClick = onNavigateToSuperadmin
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Account section — inline expandable form
// ---------------------------------------------------------------------------

@Composable
private fun AccountSection(
    uiState: HomeUiState,
    adminAuthBusy: Boolean,
    adminAuthError: String?,
    onAdminSignIn: (String, String) -> Unit,
    onAdminRecheckRole: () -> Unit,
    onAdminSignOut: () -> Unit,
    onClearAdminError: () -> Unit,
    onAdminSendReset: (String) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    SettingsCard {
        SettingsRow(
            icon = {
                Icon(
                    imageVector = Icons.Outlined.AdminPanelSettings,
                    contentDescription = null,
                    tint = if (uiState.adminSession.isAdmin) EaglyricColors.SurfaceWhite else EaglyricColors.InkCharcoal,
                    modifier = Modifier.size(20.dp)
                )
            },
            iconBg = if (uiState.adminSession.isAdmin) EaglyricColors.InkCharcoal else null,
            label = when {
                uiState.adminSession.isSignedIn -> uiState.adminSession.email ?: "Signed in"
                else -> "Sign In"
            },
            sublabel = when {
                uiState.adminSession.isAdmin -> "Admin · Publishing active"
                uiState.adminSession.isSignedIn -> "Signed in · pending approval"
                else -> "Tap to manage admin access"
            },
            trailingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = EaglyricColors.InkMuted,
                    modifier = Modifier.size(18.dp)
                )
            },
            onClick = { expanded = !expanded }
        )

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.padding(bottom = 16.dp, start = 4.dp, end = 4.dp)) {
                HorizontalDivider(
                    color = EaglyricColors.BorderHairline,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                if (!uiState.adminSession.isSignedIn) {
                    SignInForm(
                        isBusy = adminAuthBusy,
                        authError = adminAuthError,
                        onSignIn = onAdminSignIn,
                        onClearError = onClearAdminError
                    )
                } else {
                    SignedInInfo(
                        uiState = uiState,
                        isBusy = adminAuthBusy,
                        onRecheckRole = onAdminRecheckRole,
                        onSignOut = onAdminSignOut,
                        onSendReset = onAdminSendReset
                    )
                }
            }
        }
    }
}

@Composable
private fun SignInForm(
    isBusy: Boolean,
    authError: String?,
    onSignIn: (String, String) -> Unit,
    onClearError: () -> Unit
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Sign in to publish, edit, or remove songs across all devices.",
            style = MaterialTheme.typography.bodySmall,
            color = EaglyricColors.InkMuted
        )
        OutlinedTextField(
            value = email,
            onValueChange = { email = it; if (authError != null) onClearError() },
            enabled = !isBusy,
            label = { Text("Admin email") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            shape = RoundedCornerShape(8.dp),
            colors = outlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; if (authError != null) onClearError() },
            enabled = !isBusy,
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (showPassword) "Hide password" else "Show password",
                        tint = EaglyricColors.InkMuted
                    )
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                focusManager.clearFocus()
                onSignIn(email, password)
            }),
            shape = RoundedCornerShape(8.dp),
            colors = outlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        AnimatedVisibility(visible = !authError.isNullOrBlank()) {
            Text(
                text = authError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = EaglyricColors.DangerInk
            )
        }
        PrimaryInkButton(
            text = if (isBusy) "Signing in…" else "Sign In as Admin",
            enabled = !isBusy && email.isNotBlank() && password.isNotBlank(),
            onClick = { focusManager.clearFocus(); onSignIn(email, password) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SignedInInfo(
    uiState: HomeUiState,
    isBusy: Boolean,
    onRecheckRole: () -> Unit,
    onSignOut: () -> Unit,
    onSendReset: (String) -> Unit
) {
    val email = uiState.adminSession.email.orEmpty()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var resetCooldown by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(resetCooldown) {
        if (resetCooldown > 0) { kotlinx.coroutines.delay(1000); resetCooldown-- }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Role badge only — email is already shown in the row label above
        val roleBadgeBg = if (uiState.adminSession.isAdmin) EaglyricColors.ReadyBg else EaglyricColors.JoyfulBg
        val roleBadgeInk = if (uiState.adminSession.isAdmin) EaglyricColors.ReadyInk else EaglyricColors.JoyfulInk
        val roleLabel = if (uiState.adminSession.isAdmin) {
            if (uiState.isSuperAdmin) "Superadmin · Publishing active" else "Admin · Publishing active"
        } else "Signed in · pending approval"
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(roleBadgeBg)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(text = roleLabel, style = MaterialTheme.typography.labelSmall, color = roleBadgeInk)
        }
        if (!uiState.adminSession.isAdmin) {
            SecondaryHairlineButton(
                text = if (isBusy) "Checking…" else "Re-check Admin Access",
                enabled = !isBusy,
                onClick = onRecheckRole,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (email.isNotBlank()) {
            SecondaryHairlineButton(
                text = when {
                    resetCooldown > 0 -> "Email sent — retry in ${resetCooldown}s"
                    isBusy -> "Sending…"
                    else -> "Send Password Reset"
                },
                enabled = !isBusy && resetCooldown == 0,
                onClick = {
                    scope.launch {
                        onSendReset(email)
                        resetCooldown = 60
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
        SecondaryHairlineButton(
            text = "Sign Out",
            contentColor = EaglyricColors.DangerInk,
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ---------------------------------------------------------------------------
// Shared internal composables
// ---------------------------------------------------------------------------

@Composable
internal fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = EaglyricColors.InkMuted,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp, start = 4.dp)
    )
}

@Composable
internal fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(EaglyricColors.SurfaceWhite),
        content = { content() }
    )
}

@Composable
internal fun SettingsRow(
    icon: @Composable () -> Unit,
    label: String,
    sublabel: String,
    iconBg: androidx.compose.ui.graphics.Color? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg ?: EaglyricColors.SurfaceMuted),
            contentAlignment = Alignment.Center
        ) { icon() }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = EaglyricColors.InkCharcoal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sublabel,
                style = MaterialTheme.typography.labelSmall,
                color = EaglyricColors.InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingContent != null) {
            trailingContent()
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = EaglyricColors.InkMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun outlinedTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = EaglyricColors.SurfaceWhite,
    unfocusedContainerColor = EaglyricColors.SurfaceWhite,
    focusedBorderColor = EaglyricColors.InkCharcoal,
    unfocusedBorderColor = EaglyricColors.BorderHairline,
    focusedTextColor = EaglyricColors.InkCharcoal,
    unfocusedTextColor = EaglyricColors.InkCharcoal,
    focusedLabelColor = EaglyricColors.InkCharcoal,
    unfocusedLabelColor = EaglyricColors.InkMuted
)
