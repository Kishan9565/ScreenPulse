package com.screenpulse.presentation.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.screenpulse.core.designsystem.components.ScreenPulseCard
import com.screenpulse.core.designsystem.components.ScreenPulseTopBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Privacy") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                PrivacyPoint(
                    title = "Local Data",
                    description = "Your usage data stays on this device. ScreenPulse does not upload your personal activity to any servers or cloud services."
                )
            }
            item {
                PrivacyPoint(
                    title = "No Accounts",
                    description = "We don't require you to sign up or provide any personal information like email or phone number to use ScreenPulse."
                )
            }
            item {
                PrivacyPoint(
                    title = "Permissions",
                    description = "We only request permissions absolutely necessary for digital wellbeing features, such as Usage Access to track app time and Overlay to show the timer."
                )
            }
            item {
                PrivacyPoint(
                    title = "Data Control",
                    description = "You are in full control. You can export your data to a CSV file or delete it permanently at any time from the settings."
                )
            }
            item {
                PrivacyPoint(
                    title = "Privacy-First",
                    description = "ScreenPulse does not read your messages, listen to your microphone, or access your camera, contacts, or photos."
                )
            }
            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }
}

@Composable
fun PrivacyPoint(title: String, description: String) {
    ScreenPulseCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
