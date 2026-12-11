package com.creatorstats.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.creatorstats.app.BuildConfig
import com.creatorstats.app.ui.SettingsViewModel
import com.creatorstats.app.ui.components.*
import com.creatorstats.app.ui.theme.CsColors

@Composable
fun SettingsScreen(onBack: () -> Unit, vm: SettingsViewModel = viewModel()) {
    val savedKey by vm.userKey.collectAsStateWithLifecycle()
    val demo by vm.demoMode.collectAsStateWithLifecycle()
    var text by remember(savedKey) { mutableStateOf(savedKey) }
    var visible by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val pad = rememberPagePadding()

    ResponsiveBox {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Settings", style = MaterialTheme.typography.titleMedium)
            }

            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = pad, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AppCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Data source", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            ModeChip(demo)
                        }
                        Text(
                            when {
                                !demo && savedKey.isBlank() -> "Using the API key built into this app."
                                !demo -> "Using the API key you saved on this device."
                                else -> "No API key found. The app shows sample data so you can explore every screen."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = CsColors.TextMuted
                        )
                    }
                }

                AppCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("YouTube Data API key", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = text,
                            onValueChange = { text = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text("Paste your API key") },
                            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                            shape = MaterialTheme.shapes.medium,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CsColors.Red,
                                unfocusedBorderColor = CsColors.Outline,
                                cursorColor = CsColors.Red
                            ),
                            trailingIcon = {
                                TextButton(onClick = { visible = !visible }) { Text(if (visible) "Hide" else "Show") }
                            }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    vm.saveKey(text)
                                    focus.clearFocus()
                                    Toast.makeText(context, "API key saved", Toast.LENGTH_SHORT).show()
                                },
                                enabled = text.trim() != savedKey
                            ) { Text("Save") }
                            if (savedKey.isNotBlank()) {
                                OutlinedButton(onClick = {
                                    vm.saveKey("")
                                    text = ""
                                    Toast.makeText(context, "API key removed", Toast.LENGTH_SHORT).show()
                                }) { Text("Remove") }
                            }
                        }
                        Text(
                            "Your key is stored only on this device and is sent only to googleapis.com.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CsColors.TextMuted
                        )
                    }
                }

                AppCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("How to get a free key", style = MaterialTheme.typography.titleMedium)
                        listOf(
                            "Open console.cloud.google.com and create a project.",
                            "Go to APIs & Services > Library and enable \"YouTube Data API v3\".",
                            "Go to Credentials > Create credentials > API key.",
                            "Paste the key above and tap Save."
                        ).forEachIndexed { i, step ->
                            Text("${i + 1}. $step", style = MaterialTheme.typography.bodyMedium, color = CsColors.TextMuted)
                        }
                        Spacer(Modifier.height(2.dp))
                        TextButton(onClick = {
                            openUrl(context, "https://console.cloud.google.com/apis/library/youtube.googleapis.com")
                        }) { Text("Open Google Cloud Console") }
                        Text(
                            "The free quota is 10,000 units per day. A channel search costs 100 units, " +
                                "most other requests cost 1.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CsColors.TextMuted
                        )
                    }
                }

                Text(
                    "CreatorStats ${BuildConfig.VERSION_NAME}\nNot affiliated with or endorsed by YouTube or Google.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CsColors.TextMuted,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
            }
        }
    }
}
