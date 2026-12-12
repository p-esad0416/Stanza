package com.hannah.eaglyric.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hannah.eaglyric.model.AdminSession
import com.hannah.eaglyric.ui.theme.EaglyricColors

@Composable
fun AdminAccessSheetContent(
    firebaseConfigured: Boolean,
    adminSession: AdminSession,
    isBusy: Boolean,
    isSyncing: Boolean,
    pendingUploadCount: Int,
    failedUploadCount: Int,
    authError: String?,
    onSignIn: (email: String, password: String) -> Unit,
    onRecheckRole: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onClearError: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        when {
            !firebaseConfigured -> {
                Text(
                    text = "Cloud Songbook Setup",
                    style = MaterialTheme.typography.headlineMedium,
                    color = EaglyricColors.InkCharcoal,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "This build is currently running offline-first. Connect a Firebase project to let admins publish songs to every device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EaglyricColors.InkMuted
                )

                HairlineCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = EaglyricColors.CanvasWarm,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SetupStepRow(
                            number = "1",
                            title = "Add google-services.json",
                            detail = "Register com.hannah.eaglyric in Firebase Console and drop google-services.json into app/."
                        )
                        SetupStepRow(
                            number = "2",
                            title = "Enable Email/Password Auth",
                            detail = "Create your admin account in Firebase Authentication → Users."
                        )
                        SetupStepRow(
                            number = "3",
                            title = "Allowlist your Admin UID",
                            detail = "Publish firestore.rules and create a document at admins/{your_uid} in Cloud Firestore."
                        )
                    }
                }
            }

            !adminSession.isSignedIn -> {
                var email by rememberSaveable { mutableStateOf("") }
                var password by rememberSaveable { mutableStateOf("") }
                var showPassword by rememberSaveable { mutableStateOf(false) }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Admin Sign-In",
                        style = MaterialTheme.typography.headlineMedium,
                        color = EaglyricColors.InkCharcoal,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Sign in to publish, edit, or remove songs across all devices. Worship leaders don't need an account to receive updates.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EaglyricColors.InkMuted
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            if (authError != null) onClearError()
                        },
                        enabled = !isBusy,
                        label = { Text("Admin email") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = EaglyricColors.SurfaceWhite,
                            unfocusedContainerColor = EaglyricColors.SurfaceWhite,
                            focusedBorderColor = EaglyricColors.InkCharcoal,
                            unfocusedBorderColor = EaglyricColors.BorderHairline,
                            focusedTextColor = EaglyricColors.InkCharcoal,
                            unfocusedTextColor = EaglyricColors.InkCharcoal,
                            focusedLabelColor = EaglyricColors.InkCharcoal,
                            unfocusedLabelColor = EaglyricColors.InkMuted
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = "Admin email" }
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            if (authError != null) onClearError()
                        },
                        enabled = !isBusy,
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = if (showPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = if (showPassword) "Hide password" else "Show password",
                                    tint = EaglyricColors.InkMuted
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                onSignIn(email, password)
                            }
                        ),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = EaglyricColors.SurfaceWhite,
                            unfocusedContainerColor = EaglyricColors.SurfaceWhite,
                            focusedBorderColor = EaglyricColors.InkCharcoal,
                            unfocusedBorderColor = EaglyricColors.BorderHairline,
                            focusedTextColor = EaglyricColors.InkCharcoal,
                            unfocusedTextColor = EaglyricColors.InkCharcoal,
                            focusedLabelColor = EaglyricColors.InkCharcoal,
                            unfocusedLabelColor = EaglyricColors.InkMuted
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = "Admin password" }
                    )
                }

                AnimatedVisibility(visible = !authError.isNullOrBlank()) {
                    Text(
                        text = authError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = EaglyricColors.DangerInk,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }

                PrimaryInkButton(
                    text = if (isBusy) "Signing in..." else "Sign In as Admin",
                    enabled = !isBusy,
                    onClick = {
                        focusManager.clearFocus()
                        onSignIn(email, password)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            else -> {
                var copiedUid by rememberSaveable { mutableStateOf(false) }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (adminSession.isAdmin) "Admin Publishing Active" else "Admin Role Pending",
                        style = MaterialTheme.typography.headlineMedium,
                        color = EaglyricColors.InkCharcoal,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = if (adminSession.isAdmin) {
                            "New songs and edits marked for publishing are pushed to the shared songbook."
                        } else {
                            "Signed in, but this account isn't listed in Firestore's admins allowlist yet."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = EaglyricColors.InkMuted
                    )
                }

                HairlineCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = EaglyricColors.CanvasWarm,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (adminSession.isAdmin) EaglyricColors.ReadyInk else EaglyricColors.JoyfulInk
                                    )
                            )
                            Text(
                                text = adminSession.email ?: "Signed-in account",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = EaglyricColors.InkCharcoal
                            )
                        }

                        if (adminSession.isAdmin) {
                            val queueSummary = when {
                                failedUploadCount > 0 -> "$failedUploadCount upload failed · Tap sync to retry"
                                pendingUploadCount > 0 -> "$pendingUploadCount song change waiting to push"
                                else -> "All published songs are synced with Firestore"
                            }
                            Text(
                                text = queueSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (failedUploadCount > 0) EaglyricColors.DangerInk else EaglyricColors.InkSecondary
                            )
                        } else if (!adminSession.uid.isNullOrBlank()) {
                            Text(
                                text = "In Firebase Console → Firestore Database, create collection admins with document ID:",
                                style = MaterialTheme.typography.bodySmall,
                                color = EaglyricColors.InkSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = adminSession.uid,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp
                                    ),
                                    color = EaglyricColors.InkCharcoal,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Surface(
                                    onClick = {
                                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                                        clipboard?.setPrimaryClip(
                                            ClipData.newPlainText("Admin UID", adminSession.uid)
                                        )
                                        copiedUid = true
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    color = EaglyricColors.SurfaceWhite,
                                    border = BorderStroke(1.dp, EaglyricColors.BorderStrong)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (copiedUid) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                                            contentDescription = null,
                                            tint = EaglyricColors.InkCharcoal,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (copiedUid) "Copied" else "Copy UID",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EaglyricColors.InkCharcoal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (adminSession.isAdmin) {
                    PrimaryInkButton(
                        text = if (isSyncing) "Syncing..." else "Sync Published Songs Now",
                        enabled = !isSyncing,
                        onClick = onSyncNow,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    PrimaryInkButton(
                        text = if (isBusy) "Checking..." else "Re-check Admin Access",
                        enabled = !isBusy,
                        onClick = onRecheckRole,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                SecondaryHairlineButton(
                    text = "Sign Out",
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SetupStepRow(
    number: String,
    title: String,
    detail: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(EaglyricColors.SurfaceWhite),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = EaglyricColors.InkCharcoal
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = EaglyricColors.InkCharcoal
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = EaglyricColors.InkSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
