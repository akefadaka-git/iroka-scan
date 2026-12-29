package com.iroka.scan.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.iroka.scan.account.AccountProfile
import com.iroka.scan.account.AccountStore

@Composable
fun AccountGateScreen(
    store: AccountStore,
    onBack: () -> Unit,
    onMessage: (String) -> Unit,
) {
    var profile by remember { mutableStateOf(store.currentProfile()) }
    var mode by rememberSaveable { mutableStateOf(if (store.hasAccount()) "login" else "register") }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf(profile?.email.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmNewPassword by remember { mutableStateOf("") }
    var editing by rememberSaveable { mutableStateOf(false) }
    var changingPassword by rememberSaveable { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹  Workspace") }
            Spacer(Modifier.weight(1f))
            Text("LOCAL ACCOUNT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }

        if (profile == null) {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                        Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.padding(14.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Text(if (mode == "register") "Create your IROKA profile" else "Welcome back", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Your account is stored on this device. Sign-in works offline; no account data is sent to a server.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!store.hasAccount()) {
                            FilterChip(selected = mode == "register", onClick = { mode = "register"; message = null }, label = { Text("Register") })
                        }
                        FilterChip(selected = mode == "login", onClick = { mode = "login"; message = null }, label = { Text("Login") })
                    }
                    if (mode == "register") {
                        OutlinedTextField(value = displayName, onValueChange = { displayName = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Display name") })
                    }
                    OutlinedTextField(value = email, onValueChange = { email = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Email address") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                    OutlinedTextField(value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Passphrase") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                    if (mode == "register") {
                        OutlinedTextField(value = confirmPassword, onValueChange = { confirmPassword = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Confirm passphrase") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                        Text("Use at least 8 characters. Keep your passphrase safe; remote recovery is not enabled.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        TextButton(onClick = { message = "Offline account recovery is not available. Change your passphrase after signing in; remote email recovery is not configured." }) { Text("Need help signing in?") }
                    }
                    message?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    Button(onClick = {
                        val result = if (mode == "register") {
                            if (password != confirmPassword) {
                                message = "The passphrases do not match."
                                null
                            } else store.register(displayName, email, password.toCharArray())
                        } else store.login(email, password.toCharArray())
                        result?.onSuccess {
                            profile = it
                            displayName = it.displayName
                            email = it.email
                            password = ""
                            confirmPassword = ""
                            message = null
                        }?.onFailure { message = it.message ?: "The account operation could not be completed." }
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (mode == "register") "Create local account" else "Sign in") }
                }
            }
            ElevatedCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Protected local credentials", fontWeight = FontWeight.SemiBold)
                        Text("Credential records are encrypted with an Android Keystore key; passphrases are verified using salted PBKDF2 hashes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            ProfilePanel(
                profile = profile!!,
                editing = editing,
                displayName = displayName.ifBlank { profile!!.displayName },
                email = email.ifBlank { profile!!.email },
                onDisplayName = { displayName = it },
                onEmail = { email = it },
                onEdit = {
                    displayName = profile!!.displayName
                    email = profile!!.email
                    editing = true
                    changingPassword = false
                    message = null
                },
                onSave = {
                    store.updateProfile(displayName, email)
                        .onSuccess { profile = it; editing = false; message = "Profile updated on this device." }
                        .onFailure { message = it.message }
                },
                onCancel = { editing = false; message = null },
                onChangePassword = { changingPassword = !changingPassword; editing = false; message = null },
                onLogout = {
                    store.logout().onSuccess {
                        profile = null
                        mode = "login"
                        password = ""
                        message = null
                        onMessage("You have signed out of this device.")
                    }.onFailure { message = it.message }
                },
            )
            if (changingPassword) {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Change passphrase", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = currentPassword, onValueChange = { currentPassword = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Current passphrase") }, visualTransformation = PasswordVisualTransformation())
                        OutlinedTextField(value = newPassword, onValueChange = { newPassword = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("New passphrase (8+ characters)") }, visualTransformation = PasswordVisualTransformation())
                        OutlinedTextField(value = confirmNewPassword, onValueChange = { confirmNewPassword = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Confirm new passphrase") }, visualTransformation = PasswordVisualTransformation())
                        Button(onClick = {
                            if (newPassword != confirmNewPassword) {
                                message = "The new passphrases do not match."
                            } else {
                                store.changePassword(currentPassword.toCharArray(), newPassword.toCharArray())
                                    .onSuccess { currentPassword = ""; newPassword = ""; confirmNewPassword = ""; changingPassword = false; message = "Passphrase changed." }
                                    .onFailure { message = it.message }
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Update passphrase") }
                    }
                }
            }
            message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
        }
    }
}

@Composable
private fun ProfilePanel(
    profile: AccountProfile,
    editing: Boolean,
    displayName: String,
    email: String,
    onDisplayName: (String) -> Unit,
    onEmail: (String) -> Unit,
    onEdit: () -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    onChangePassword: () -> Unit,
    onLogout: () -> Unit,
) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                Text(
                    profile.displayName.take(1).uppercase(),
                    modifier = Modifier.padding(18.dp),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text("Your profile", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (editing) {
                OutlinedTextField(value = displayName, onValueChange = onDisplayName, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Display name") })
                OutlinedTextField(value = email, onValueChange = onEmail, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Email address") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onSave, modifier = Modifier.weight(1f)) { Text("Save profile") }
                    OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("Cancel") }
                }
            } else {
                Text(profile.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(profile.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Local profile · stored on this device", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = onEdit, modifier = Modifier.fillMaxWidth()) { Text("Edit profile") }
            }
            OutlinedButton(onClick = onChangePassword, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Lock, contentDescription = null)
                Text("  Change passphrase")
            }
            TextButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("Sign out") }
        }
    }
}
