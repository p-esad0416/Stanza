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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperadminScreen(onBack: () -> Unit, onNavigateToAuditLogs: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as EaglyricApplication
    val scope = rememberCoroutineScope()
    var adminAccounts by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var contributeCounts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var superadminUids by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isLoading by remember { mutableStateOf(true) }
    var showAddForm by rememberSaveable { mutableStateOf(false) }
    var newEmail by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var showNewPassword by rememberSaveable { mutableStateOf(false) }
    var newName by rememberSaveable { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }
    var addStatus by remember { mutableStateOf("") }
    var addStatusError by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<Map<String, Any>?>(null) }

    fun reload() {
        scope.launch {
            isLoading = true
            adminAccounts = app.container.repository.fetchAdminAccounts()
            contributeCounts = app.container.repository.fetchContributeCounts()
            val sa = mutableSetOf<String>()
            adminAccounts.forEach { acc ->
                val uid = acc["uid"] as? String ?: return@forEach
                if (app.container.repository.fetchIsSuperAdmin(uid)) sa.add(uid)
            }
            superadminUids = sa
            isLoading = false
        }
    }

    LaunchedEffect(Unit) { reload() }

    if (editingAccount != null) {
        AccountEditSheet(
            account = editingAccount!!,
            contributeCounts = contributeCounts,
            isSuperAdmin = superadminUids.contains(editingAccount!!["uid"] as? String ?: ""),
            onDismiss = { editingAccount = null },
            onSaved = { editingAccount = null; reload() },
            repository = app.container.repository
        )
    }

    Scaffold(
        containerColor = EaglyricColors.CanvasWarm,
        topBar = {
            TopAppBar(
                title = { Text("Superadmin", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium), color = EaglyricColors.InkCharcoal, modifier = Modifier.semantics { heading() }) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Back", tint = EaglyricColors.InkCharcoal) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = EaglyricColors.SurfaceWhite, scrolledContainerColor = EaglyricColors.SurfaceWhite)
            )
        }
    ) { innerPadding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
            item { SettingsSectionLabel(text = "ACCOUNTS") }
            item {
                SettingsCard {
                    SettingsRow(
                        icon = { Icon(imageVector = Icons.Outlined.Add, contentDescription = null, tint = EaglyricColors.InkCharcoal, modifier = Modifier.size(20.dp)) },
                        label = "Add account", sublabel = "Create a new admin account",
                        onClick = { showAddForm = !showAddForm }
                    )
                    AnimatedVisibility(visible = showAddForm, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalDivider(color = EaglyricColors.BorderHairline)
                            OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Display name") }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), shape = RoundedCornerShape(8.dp), colors = saTextFieldColors(), modifier = Modifier.fillMaxWidth(), enabled = !isBusy)
                            OutlinedTextField(value = newEmail, onValueChange = { newEmail = it }, label = { Text("Email") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next), shape = RoundedCornerShape(8.dp), colors = saTextFieldColors(), modifier = Modifier.fillMaxWidth(), enabled = !isBusy)
                            OutlinedTextField(value = newPassword, onValueChange = { newPassword = it }, label = { Text("Password") }, singleLine = true,
                                visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = { IconButton(onClick = { showNewPassword = !showNewPassword }) { Icon(imageVector = if (showNewPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, contentDescription = null, tint = EaglyricColors.InkMuted) } },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done), shape = RoundedCornerShape(8.dp), colors = saTextFieldColors(), modifier = Modifier.fillMaxWidth(), enabled = !isBusy)
                            if (addStatus.isNotBlank()) Text(text = addStatus, style = MaterialTheme.typography.bodySmall, color = if (addStatusError) EaglyricColors.DangerInk else EaglyricColors.ReadyInk)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SecondaryHairlineButton(text = "Cancel", onClick = { showAddForm = false; newEmail = ""; newPassword = ""; newName = ""; addStatus = "" }, modifier = Modifier.weight(1f))
                                PrimaryInkButton(text = if (isBusy) "Creating..." else "Create & Grant", enabled = !isBusy && newEmail.isNotBlank() && newPassword.isNotBlank(), onClick = {
                                    scope.launch {
                                        isBusy = true; addStatus = ""
                                        val cr = app.container.repository.createUserAccount(newEmail.trim(), newPassword)
                                        if (cr.isFailure) { addStatus = cr.exceptionOrNull()?.message ?: "Failed"; addStatusError = true; isBusy = false; return@launch }
                                        val uid = cr.getOrNull() ?: ""
                                        val gr = app.container.repository.grantAdminRole(uid, newEmail.trim())
                                        if (gr.isFailure) { addStatus = gr.exceptionOrNull()?.message ?: "Failed to grant role"; addStatusError = true; isBusy = false; return@launch }
                                        if (newName.isNotBlank()) app.container.repository.updateAdminName(uid, newName.trim())
                                        addStatus = "Account created"; addStatusError = false
                                        newEmail = ""; newPassword = ""; newName = ""; showAddForm = false; reload(); isBusy = false
                                    }
                                }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(8.dp)) }
            if (isLoading) {
                item { Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { Text("Loading accounts...", style = MaterialTheme.typography.bodyMedium, color = EaglyricColors.InkMuted) } }
            } else {
                items(adminAccounts, key = { it["uid"] as? String ?: it.toString() }) { account ->
                    val uid = account["uid"] as? String ?: ""
                    val name = (account["name"] as? String)?.takeIf { it.isNotBlank() } ?: (account["email"] as? String)?.substringBefore("@") ?: "Unknown"
                    val email = account["email"] as? String ?: ""
                    val songCount = contributeCounts[uid] ?: 0
                    val isSA = superadminUids.contains(uid)
                    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(EaglyricColors.SurfaceWhite).padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(text = name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = EaglyricColors.InkCharcoal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (isSA) Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(EaglyricColors.JoyfulBg).border(1.dp, EaglyricColors.JoyfulBorder, RoundedCornerShape(4.dp)).padding(horizontal = 5.dp, vertical = 1.dp)) { Text(text = "Superadmin", style = MaterialTheme.typography.labelSmall, color = EaglyricColors.JoyfulInk) }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (email.isNotBlank()) Text(text = email, style = MaterialTheme.typography.labelSmall, color = EaglyricColors.InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                    if (songCount > 0) Text(text = "· $songCount songs", style = MaterialTheme.typography.labelSmall, color = EaglyricColors.InkMuted)
                                }
                            }
                            Surface(onClick = { editingAccount = account }, shape = RoundedCornerShape(8.dp), color = EaglyricColors.SurfaceMuted) { Icon(imageVector = Icons.Outlined.Edit, contentDescription = "Edit $name", tint = EaglyricColors.InkCharcoal, modifier = Modifier.padding(8.dp).size(16.dp)) }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
            item { Spacer(modifier = Modifier.height(8.dp)) }
            item { SettingsSectionLabel(text = "LOGS") }
            item {
                SettingsCard {
                    SettingsRow(icon = { Icon(imageVector = Icons.Outlined.History, contentDescription = null, tint = EaglyricColors.InkCharcoal, modifier = Modifier.size(20.dp)) }, label = "Audit logs", sublabel = "View all publish, edit, and delete events", onClick = onNavigateToAuditLogs)
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountEditSheet(
    account: Map<String, Any>,
    contributeCounts: Map<String, Int>,
    isSuperAdmin: Boolean,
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
    var showRevokeConfirm by rememberSaveable { mutableStateOf(false) }
    var isSuperAdminLocal by remember { mutableStateOf(isSuperAdmin) }
    var resetCooldown by remember { mutableIntStateOf(0) }
    LaunchedEffect(resetCooldown) { if (resetCooldown > 0) { delay(1000); resetCooldown-- } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = EaglyricColors.SurfaceWhite) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = "Edit Account", style = MaterialTheme.typography.headlineMedium, color = EaglyricColors.InkCharcoal)
                IconButton(onClick = onDismiss) { Icon(imageVector = Icons.Outlined.Close, contentDescription = "Close", tint = EaglyricColors.InkMuted) }
            }
            if (email.isNotBlank()) Text(text = email, style = MaterialTheme.typography.bodySmall, color = EaglyricColors.InkMuted, modifier = Modifier.padding(bottom = 16.dp))
            if (songCount > 0) {
                Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(EaglyricColors.SurfaceMuted).padding(horizontal = 12.dp, vertical = 8.dp)) { Text(text = "$songCount songs contributed", style = MaterialTheme.typography.labelMedium, color = EaglyricColors.InkSecondary) }
                Spacer(modifier = Modifier.height(16.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("Display name") }, singleLine = true, shape = RoundedCornerShape(8.dp), colors = saTextFieldColors(), modifier = Modifier.weight(1f), enabled = !isBusy)
                PrimaryInkButton(text = if (isBusy) "..." else "Save", enabled = !isBusy && editName.trim().isNotBlank(), onClick = {
                    scope.launch {
                        isBusy = true
                        val result = repository.updateAdminName(uid, editName.trim())
                        statusIsError = result.isFailure
                        statusMessage = if (result.isSuccess) "Name saved" else result.exceptionOrNull()?.message ?: "Failed"
                        isBusy = false
                        if (result.isSuccess) onSaved()
                    }
                }, modifier = Modifier.padding(top = 6.dp))
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "ROLE", style = MaterialTheme.typography.labelSmall, color = EaglyricColors.InkMuted, modifier = Modifier.padding(bottom = 8.dp))
            Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(EaglyricColors.ReadyBg).border(1.dp, EaglyricColors.ReadyBorder, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = "Admin", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = EaglyricColors.ReadyInk)
                Text(text = "Active", style = MaterialTheme.typography.labelSmall, color = EaglyricColors.ReadyInk)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (isSuperAdminLocal) EaglyricColors.JoyfulBg else EaglyricColors.SurfaceMuted).border(1.dp, if (isSuperAdminLocal) EaglyricColors.JoyfulBorder else EaglyricColors.BorderHairline, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(text = "Superadmin", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = if (isSuperAdminLocal) EaglyricColors.JoyfulInk else EaglyricColors.InkCharcoal)
                    Text(text = if (isSuperAdminLocal) "Full system access" else "No superadmin access", style = MaterialTheme.typography.labelSmall, color = EaglyricColors.InkMuted)
                }
                Switch(checked = isSuperAdminLocal, onCheckedChange = { checked ->
                    scope.launch {
                        isBusy = true
                        val result = if (checked) repository.grantSuperadminRole(uid, email) else repository.revokeSuperadminRole(uid)
                        statusIsError = result.isFailure
                        statusMessage = if (result.isSuccess) if (checked) "Superadmin granted" else "Superadmin revoked" else result.exceptionOrNull()?.message ?: "Failed"
                        if (result.isSuccess) isSuperAdminLocal = checked
                        isBusy = false
                    }
                }, enabled = !isBusy, colors = SwitchDefaults.colors(checkedThumbColor = EaglyricColors.SurfaceWhite, checkedTrackColor = EaglyricColors.JoyfulInk, uncheckedThumbColor = EaglyricColors.InkCharcoal, uncheckedTrackColor = EaglyricColors.SurfaceMuted, uncheckedBorderColor = EaglyricColors.BorderStrong))
            }
            Spacer(modifier = Modifier.height(16.dp))
            if (statusMessage.isNotBlank()) {
                Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (statusIsError) EaglyricColors.DangerBg else EaglyricColors.ReadyBg).border(1.dp, if (statusIsError) EaglyricColors.DangerBorder else EaglyricColors.ReadyBorder, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) { Text(text = statusMessage, style = MaterialTheme.typography.bodySmall, color = if (statusIsError) EaglyricColors.DangerInk else EaglyricColors.ReadyInk) }
                Spacer(modifier = Modifier.height(12.dp))
            }
            if (email.isNotBlank()) {
                SecondaryHairlineButton(
                    text = when { resetCooldown > 0 -> "Email sent — retry in ${resetCooldown}s"; isBusy -> "Sending..."; else -> "Send password reset" },
                    enabled = !isBusy && resetCooldown == 0,
                    onClick = {
                        scope.launch {
                            isBusy = true
                            val result = repository.sendPasswordResetEmail(email)
                            statusIsError = result.isFailure
                            statusMessage = if (result.isSuccess) "Password reset email sent to $email" else result.exceptionOrNull()?.message ?: "Failed"
                            isBusy = false
                            if (result.isSuccess) resetCooldown = 60
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (!showRevokeConfirm) {
                SecondaryHairlineButton(text = "Revoke admin access", contentColor = EaglyricColors.DangerInk, onClick = { showRevokeConfirm = true }, modifier = Modifier.fillMaxWidth())
            } else {
                Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(EaglyricColors.DangerBg).border(1.dp, EaglyricColors.DangerBorder, RoundedCornerShape(8.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Remove admin access for $email? They will lose the ability to publish or edit songs.", style = MaterialTheme.typography.bodySmall, color = EaglyricColors.DangerInk)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryHairlineButton(text = "Cancel", onClick = { showRevokeConfirm = false }, modifier = Modifier.weight(1f))
                        PrimaryInkButton(text = if (isBusy) "Revoking..." else "Confirm", enabled = !isBusy, onClick = {
                            scope.launch {
                                isBusy = true
                                val result = repository.revokeAdminRole(uid)
                                statusIsError = result.isFailure
                                statusMessage = if (result.isSuccess) "Admin access revoked" else result.exceptionOrNull()?.message ?: "Failed"
                                isBusy = false
                                if (result.isSuccess) onSaved()
                            }
                        }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditLogsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as EaglyricApplication
    var logs by remember { mutableStateOf<List<FirestoreSyncDataSource.AuditLogEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { logs = app.container.repository.fetchAuditLogs(); isLoading = false }
    Scaffold(
        containerColor = EaglyricColors.CanvasWarm,
        topBar = { TopAppBar(title = { Text("Audit Logs", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium), color = EaglyricColors.InkCharcoal, modifier = Modifier.semantics { heading() }) }, navigationIcon = { IconButton(onClick = onBack) { Icon(imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Back", tint = EaglyricColors.InkCharcoal) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = EaglyricColors.SurfaceWhite)) }
    ) { innerPadding ->
        when {
            isLoading -> Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) { Text("Loading logs...", style = MaterialTheme.typography.bodyMedium, color = EaglyricColors.InkMuted) }
            logs.isEmpty() -> Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) { Text("No audit logs yet.", style = MaterialTheme.typography.bodyMedium, color = EaglyricColors.InkMuted) }
            else -> LazyColumn(modifier = Modifier.fillMaxSize().padding(innerPadding), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(logs) { log ->
                    val (bbg, bink, bborder) = when (log.action) { "CREATE" -> Triple(EaglyricColors.ReadyBg, EaglyricColors.ReadyInk, EaglyricColors.ReadyBorder); "UPDATE" -> Triple(EaglyricColors.JoyfulBg, EaglyricColors.JoyfulInk, EaglyricColors.JoyfulBorder); else -> Triple(EaglyricColors.DangerBg, EaglyricColors.DangerInk, EaglyricColors.DangerBorder) }
                    val dateStr = remember(log.timestamp) { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(log.timestamp.toDate()) }
                    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(EaglyricColors.SurfaceWhite).padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(bbg).border(1.dp, bborder, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) { Text(text = log.action, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = bink) }
                            Text(text = log.songTitle.ifBlank { "Unknown song" }, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = EaglyricColors.InkCharcoal, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        }
                        Text(text = "by ${log.performedByEmail.ifBlank { log.performedBy }}  .  $dateStr", style = MaterialTheme.typography.labelSmall, color = EaglyricColors.InkMuted)
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun saTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = EaglyricColors.SurfaceWhite, unfocusedContainerColor = EaglyricColors.SurfaceWhite,
    focusedBorderColor = EaglyricColors.InkCharcoal, unfocusedBorderColor = EaglyricColors.BorderHairline,
    focusedTextColor = EaglyricColors.InkCharcoal, unfocusedTextColor = EaglyricColors.InkCharcoal,
    focusedLabelColor = EaglyricColors.InkCharcoal, unfocusedLabelColor = EaglyricColors.InkMuted
)
