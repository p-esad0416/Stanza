package com.hannah.eaglyric.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hannah.eaglyric.EaglyricApplication
import com.hannah.eaglyric.data.remote.FirestoreSyncDataSource
import com.hannah.eaglyric.ui.components.PrimaryInkButton
import com.hannah.eaglyric.ui.components.SecondaryHairlineButton
import com.hannah.eaglyric.ui.theme.EaglyricColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

// ---------------------------------------------------------------------------
// SuperadminScreen
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperadminScreen(
    onBack: () -> Unit,
    onNavigateToAuditLogs: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as EaglyricApplication
    val scope = rememberCoroutineScope()

    var adminAccounts by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var contributeCounts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var isLoading by remember { mutableStateOf(true) }
    var statusMessage by remember { mutableStateOf("") }
    var statusIsError by remember { mutableStateOf(false) }

    // Add account form state
    var showAddForm by rememberSaveable { mutableStateOf(false) }
    var newEmail by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var showNewPassword by rememberSaveable { mutableStateOf(false) }
    var newName by rememberSaveable { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }

    // Edit sheet state
    var editingAccount by remember { mutableStateOf<Map<String, Any>?>(null) }

    fun reload() {
        scope.launch {
            isLoading = true
            adminAccounts = app.container.repository.fetchAdminAccounts()
            contributeCounts = app.container.repository.fetchContributeCounts()
            isLoading = false
        }
    }

    LaunchedEffect(Unit) { reload() }

    if (editingAccount != null) {
        AccountEditSheet(
            account = editingAccount!!,
            contributeCounts = contributeCounts,
            onDismiss = { editingAccount = null },
            onSaved = {
                editingAccount = null
                reload()
            },
            repository = app.container.repository
        )
    }

    Scaffold(
        containerColor = EaglyricColors.CanvasWarm,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Superadmin",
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {

            // ── ACCOUNTS section ─────────────────────────────────────────────
            item { SettingsSectionLabel(text = "ACCOUNTS") }

            item {
                SettingsCard {
                    // Add account toggle row
                    SettingsRow(
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = EaglyricColors.InkCharcoal,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        label = "Add account",
                        sublabel = "Create a new admin account",
                        onClick = { showAddForm = !showAddForm }
                    )

                    // Expandable add account form
                    AnimatedVisibility(
                        visible = showAddForm,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(color = EaglyricColors.BorderHairline, modifier = Modifier.padding(bottom = 4.dp))
                            OutlinedTextField(
                                value = newName,
                                onValueChange = { newName = it },
                                label = { Text("Display name") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                shape = RoundedCornerShape(8.dp),
                                colors = superadminTextFieldColors(),
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !isBusy
                            )
                            OutlinedTextField(
                                value = newEmail,
                                onValueChange = { newEmail = it },
                                label = { Text("Email") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                                shape = RoundedCornerShape(8.dp),
                                colors = superadminTextFieldColors(),
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !isBusy
                            )
                            OutlinedTextField(
                                value = newPassword,
                                onValueChange = { newPassword = it },
                                label = { Text("Password") },
                                singleLine = true,
                                visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showNewPassword = !showNewPassword }) {
                                        Icon(
                                            imageVector = if (showNewPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = null,
                                            tint = EaglyricColors.InkMuted
                                        )
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                                shape = RoundedCornerShape(8.dp),
                                colors = superadminTextFieldColors(),
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !isBusy
                            )
                            if (statusMessage.isNotBlank()) {
                                Text(
                                    text = statusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (statusIsError) EaglyricColors.DangerInk else EaglyricColors.ReadyInk
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SecondaryHairlineButton(
                                    text = "Cancel",
                                    onClick = {
                                        showAddForm = false
                                        newEmail = ""; newPassword = ""; newName = ""
                                        statusMessage = ""
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                PrimaryInkButton(
                                    text = if (isBusy) "Creating…" else "Create & Grant",
                                    enabled = !isBusy && newEmail.isNotBlank() && newPassword.isNotBlank(),
                                    onClick = {
                                        scope.launch {
                                            isBusy = true
                                            statusMessage = ""
                                            // Create Firebase Auth account
                                            val createResult = app.container.repository.createUserAccount(newEmail.trim(), newPassword)
                                            if (createResult.isFailure) {
                                                statusMessage = createResult.exceptionOrNull()?.message ?: "Account creation failed"
                                                statusIsError = true
                                                isBusy = false
                                                return@launch
                                            }
                                            val uid = createResult.getOrNull() ?: ""
                                            // Grant admin role
                                            val grantResult = app.container.repository.grantAdminRole(uid, newEmail.trim())
                                            if (grantResult.isFailure) {
                                                statusMessage = grantResult.exceptionOrNull()?.message ?: "Failed to grant role"
                                                statusIsError = true
                                                isBusy = false
                                                return@launch
                                            }
                                            // Save name if provided
                                            if (newName.isNotBlank()) {
                                                app.container.repository.updateAdminName(uid, newName.trim())
                                            }
                                            statusMessage = "Account created and admin role granted"
                                            statusIsError = false
                                            newEmail = ""; newPassword = ""; newName = ""
                                            showAddForm = false
                                            reload()
                                            isBusy = false
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }

            if (isLoading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("Loading accounts…", style = MaterialTheme.typography.bodyMedium, color = EaglyricColors.InkMuted)
                    }
                }
            } else {
                items(adminAccounts, key = { it["uid"] as? String ?: it.toString() }) { account ->
                    val uid = account["uid"] as? String ?: ""
                    val name = (account["name"] as? String)?.takeIf { it.isNotBlank() }
                        ?: (account["email"] as? String)?.substringBefore('@')
                        ?: "Unknown"
                    val email = account["email"] as? String ?: ""
                    val songCount = contributeCounts[uid] ?: 0

                    SettingsCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Avatar circle with initials
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(EaglyricColors.SurfaceMuted)
                                    .border(1.dp, EaglyricColors.BorderStrong, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = name.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = EaglyricColors.InkCharcoal
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = EaglyricColors.InkCharcoal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (email.isNotBlank()) {
                                        Text(
                                            text = email,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EaglyricColors.InkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                    if (songCount > 0) {
                                        Text(
                                            text = "· $songCount songs",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EaglyricColors.InkMuted
                                        )
                                    }
                                }
                            }
                            // Edit button
                            Surface(
                                onClick = { editingAccount = account },
                                shape = RoundedCornerShape(8.dp),
                                color = EaglyricColors.SurfaceMuted
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit ${name}",
                                    tint = EaglyricColors.InkCharcoal,
                                    modifier = Modifier.padding(8.dp).size(16.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }

            // ── LOGS section ─────────────────────────────────────────────────
            item { SettingsSectionLabel(text = "LOGS") }
            item {
                SettingsCard {
                    SettingsRow(
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                tint = EaglyricColors.InkCharcoal,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        label = "Audit logs",
                        sublabel = "View all publish, edit, and delete events",
                        onClick = onNavigateToAuditLogs
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

// ---------------------------------------------------------------------------
// Account Edit Sheet
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountEditSheet(
    account: Map<String, Any>,
    contributeCounts: Map<String, Int>,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    repository: com.hannah.eaglyric.data.repository.WorshipRepository
) {
    val uid = account["uid"] as? String ?: ""
    val email = account["email"] as? String ?: ""
    val currentName = (account["name"] as? String).orEmpty()
    val songCount = contributeCounts[uid] ?: 0
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var editName by rememberSaveable { mutableStateOf(currentName) }
    var isBusy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("") }
    var statusIsError by remember { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = EaglyricColors.SurfaceWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Edit Account",
                        style = MaterialTheme.typography.headlineMedium,
                        color = EaglyricColors.InkCharcoal
                    )
                    if (email.isNotBlank()) {
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodySmall,
                            color = EaglyricColors.InkMuted
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Outlined.Close, contentDescription = "Close", tint = EaglyricColors.InkMuted)
                }
            }

            // Song count info
            if (songCount > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(EaglyricColors.SurfaceMuted)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "$songCount songs contributed",
                        style = MaterialTheme.typography.labelMedium,
                        color = EaglyricColors.InkSecondary
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Display name
            OutlinedTextField(
                value = editName,
                onValueChange = { editName = it },
                label = { Text("Display name") },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                colors = superadminTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
                enabled = !isBusy
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Role section
            Text(
                text = "ROLE",
                style = MaterialTheme.typography.labelSmall,
                color = EaglyricColors.InkMuted,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Admin role indicator (always admin if in the list)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(EaglyricColors.ReadyBg)
                    .border(1.dp, EaglyricColors.ReadyBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Admin", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = EaglyricColors.ReadyInk)
                Text(text = "Current role", style = MaterialTheme.typography.labelSmall, color = EaglyricColors.ReadyInk)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Actions
            if (statusMessage.isNotBlank()) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (statusIsError) EaglyricColors.DangerInk else EaglyricColors.ReadyInk,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            PrimaryInkButton(
                text = if (isBusy) "Saving…" else "Save name",
                enabled = !isBusy && editName != currentName,
                onClick = {
                    scope.launch {
                        isBusy = true
                        val result = repository.updateAdminName(uid, editName.trim())
                        statusIsError = result.isFailure
                        statusMessage = if (result.isSuccess) "Name updated" else result.exceptionOrNull()?.message ?: "Failed"
                        isBusy = false
                        if (result.isSuccess) onSaved()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (email.isNotBlank()) {
                SecondaryHairlineButton(
                    text = "Send password reset",
                    onClick = {
                        scope.launch {
                            isBusy = true
                            val result = repository.sendPasswordResetEmail(email)
                            statusIsError = result.isFailure
                            statusMessage = if (result.isSuccess) "Reset email sent" else result.exceptionOrNull()?.message ?: "Failed"
                            isBusy = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (!showDeleteConfirm) {
                SecondaryHairlineButton(
                    text = "Revoke admin access",
                    contentColor = EaglyricColors.DangerInk,
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(EaglyricColors.DangerBg)
                        .border(1.dp, EaglyricColors.DangerBorder, RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Remove admin access for $email? They will lose the ability to publish or edit songs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = EaglyricColors.DangerInk
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryHairlineButton(
                            text = "Cancel",
                            onClick = { showDeleteConfirm = false },
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryInkButton(
                            text = if (isBusy) "Revoking…" else "Confirm revoke",
                            enabled = !isBusy,
                            onClick = {
                                scope.launch {
                                    isBusy = true
                                    val result = repository.revokeAdminRole(uid)
                                    statusIsError = result.isFailure
                                    statusMessage = if (result.isSuccess) "Admin access revoked" else result.exceptionOrNull()?.message ?: "Failed"
                                    isBusy = false
                                    if (result.isSuccess) onSaved()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// AuditLogsScreen
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditLogsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as EaglyricApplication

    var logs by remember { mutableStateOf<List<FirestoreSyncDataSource.AuditLogEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        logs = app.container.repository.fetchAuditLogs()
        isLoading = false
    }

    Scaffold(
        containerColor = EaglyricColors.CanvasWarm,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Audit Logs",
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
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Loading logs…", style = MaterialTheme.typography.bodyMedium, color = EaglyricColors.InkMuted)
            }
        } else if (logs.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("No audit logs yet.", style = MaterialTheme.typography.bodyMedium, color = EaglyricColors.InkMuted)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(logs) { log ->
                    AuditLogCard(log)
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun AuditLogCard(log: FirestoreSyncDataSource.AuditLogEntry) {
    val (badgeBg, badgeInk, badgeBorder) = when (log.action) {
        "CREATE" -> Triple(EaglyricColors.ReadyBg, EaglyricColors.ReadyInk, EaglyricColors.ReadyBorder)
        "UPDATE" -> Triple(EaglyricColors.JoyfulBg, EaglyricColors.JoyfulInk, EaglyricColors.JoyfulBorder)
        else     -> Triple(EaglyricColors.DangerBg, EaglyricColors.DangerInk, EaglyricColors.DangerBorder)
    }
    val dateStr = remember(log.timestamp) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(log.timestamp.toDate())
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(EaglyricColors.SurfaceWhite)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(badgeBg)
                    .border(1.dp, badgeBorder, RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(text = log.action, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = badgeInk)
            }
            Text(
                text = log.songTitle.ifBlank { "Unknown song" },
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = EaglyricColors.InkCharcoal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        Text(
            text = "by ${log.performedByEmail.ifBlank { log.performedBy }}  ·  $dateStr",
            style = MaterialTheme.typography.labelSmall,
            color = EaglyricColors.InkMuted
        )
    }
}

// ---------------------------------------------------------------------------
// Shared helpers
// ---------------------------------------------------------------------------

@Composable
private fun superadminTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = EaglyricColors.SurfaceWhite,
    unfocusedContainerColor = EaglyricColors.SurfaceWhite,
    focusedBorderColor = EaglyricColors.InkCharcoal,
    unfocusedBorderColor = EaglyricColors.BorderHairline,
    focusedTextColor = EaglyricColors.InkCharcoal,
    unfocusedTextColor = EaglyricColors.InkCharcoal,
    focusedLabelColor = EaglyricColors.InkCharcoal,
    unfocusedLabelColor = EaglyricColors.InkMuted
)
