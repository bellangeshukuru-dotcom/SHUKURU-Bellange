package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun TimeEarningScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val jobName by viewModel.jobName.collectAsState()
    val hourlyRate by viewModel.hourlyRate.collectAsState()
    val isRunning by viewModel.isRunning.collectAsState()
    val elapsedSeconds by viewModel.elapsedSeconds.collectAsState()
    val elapsedEarnings by viewModel.elapsedEarnings.collectAsState()
    val sessions by viewModel.allSessions.collectAsState()
    val stats by viewModel.stats.collectAsState()

    val availableBalance by viewModel.availableBalance.collectAsState()
    val goals by viewModel.allGoals.collectAsState()
    val apiUserId by viewModel.apiUserId.collectAsState()
    val apiKey by viewModel.apiKey.collectAsState()
    val payoutEngine by viewModel.payoutEngine.collectAsState()
    val momoSubscriptionKey by viewModel.momoSubscriptionKey.collectAsState()
    val momoApiUser by viewModel.momoApiUser.collectAsState()
    val momoApiKey by viewModel.momoApiKey.collectAsState()
    val momoTargetEnv by viewModel.momoTargetEnv.collectAsState()
    val payoutStatus by viewModel.payoutStatus.collectAsState()
    val transactions by viewModel.allTransactions.collectAsState()
    val isSimulationMode by viewModel.isSimulationMode.collectAsState()

    val isAutoPayoutEnabled by viewModel.isAutoPayoutEnabled.collectAsState()
    val autoPayoutRecipient by viewModel.autoPayoutRecipient.collectAsState()
    val autoPayoutCarrier by viewModel.autoPayoutCarrier.collectAsState()

    var payoutGateway by remember { mutableStateOf("Momo") } // Default to "Momo" for instant access
    var payoutRecipient by remember { mutableStateOf("+250795967985") }
    var payoutAmountInput by remember { mutableStateOf("5000") }
    var payoutCountry by remember { mutableStateOf("Rwanda") } // Default country to "Rwanda"
    var selectedRwandaCarrier by remember { mutableStateOf("MTN MoMo") } // "MTN MoMo", "Airtel Money"
    var apiConfigExpanded by remember { mutableStateOf(false) }

    var customUserIdInput by remember { mutableStateOf(apiUserId) }
    var customApiKeyInput by remember { mutableStateOf(apiKey) }

    var customMomoSubKeyInput by remember { mutableStateOf(momoSubscriptionKey) }
    var customMomoApiUserInput by remember { mutableStateOf(momoApiUser) }
    var customMomoApiKeyInput by remember { mutableStateOf(momoApiKey) }
    var customMomoTargetEnvInput by remember { mutableStateOf(momoTargetEnv) }

    // Keep custom inputs sync'd with current model values
    LaunchedEffect(apiUserId, apiKey, momoSubscriptionKey, momoApiUser, momoApiKey, momoTargetEnv) {
        customUserIdInput = apiUserId
        customApiKeyInput = apiKey
        customMomoSubKeyInput = momoSubscriptionKey
        customMomoApiUserInput = momoApiUser
        customMomoApiKeyInput = momoApiKey
        customMomoTargetEnvInput = momoTargetEnv
    }

    var wageInput by remember { mutableStateOf(String.format(Locale.US, "%.0f", hourlyRate * 1310.0)) }
    var showClearConfirm by remember { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current

    // Observe hourlyRate changes to synchronize wageInput field
    LaunchedEffect(hourlyRate) {
        val currentRwf = hourlyRate * 1310.0
        val parsedInput = wageInput.toDoubleOrNull() ?: 0.0
        if (Math.abs(parsedInput - currentRwf) > 1.0) {
            wageInput = String.format(Locale.US, "%.0f", currentRwf)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .fillMaxHeight()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 40.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Screen Header Section
            item {
                HeaderComponent()
            }

            // Global Statistics Card Group
            item {
                StatsPanelComponent(stats = stats)
            }

            // Core Active Tracker Panel
            item {
                ActiveFocusControlPanel(
                    jobName = jobName,
                    hourlyRate = hourlyRate,
                    isRunning = isRunning,
                    elapsedSeconds = elapsedSeconds,
                    elapsedEarnings = elapsedEarnings,
                    onJobNameChange = { viewModel.updateJobName(it) },
                    wageInput = wageInput,
                    onWageInputChange = {
                        wageInput = it
                        val parsedRwf = it.toDoubleOrNull()
                        if (parsedRwf != null && parsedRwf >= 0) {
                            viewModel.updateHourlyRate(parsedRwf / 1310.0)
                        }
                    },
                    onPresetSelected = { presetRate ->
                        viewModel.updateHourlyRate(presetRate)
                        wageInput = String.format(Locale.US, "%.0f", presetRate * 1310.0)
                        keyboardController?.hide()
                    },
                    onPlayPause = {
                        if (isRunning) {
                            viewModel.pauseSession()
                        } else {
                            viewModel.startSession()
                        }
                    },
                    onReset = {
                        viewModel.resetSession()
                    },
                    onSave = {
                        viewModel.saveSession()
                        keyboardController?.hide()
                    }
                )
            }

            // Interactive Buy Target Goals Component
            item {
                ShoppingGoalsComponent(
                    availableBalance = availableBalance,
                    goals = goals,
                    onAddGoal = { name, cost -> viewModel.insertGoal(name, cost) },
                    onPurchaseGoal = { goal, rec, country, pMethod ->
                        viewModel.purchaseGoal(goal, rec, country, pMethod)
                    },
                    onDeleteGoal = { id -> viewModel.deleteGoal(id) },
                    onClearAllGoals = { viewModel.clearAllGoals() },
                    defaultRecipient = payoutRecipient,
                    defaultCountry = payoutCountry,
                    selectedCarrier = selectedRwandaCarrier
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }

            // Physical Real Chimoney Cashout Panel
            item {
                PayoutPanelComponent(
                    availableBalance = availableBalance,
                    onAddFunds = { viewModel.addCustomFunds(it) },
                    payoutGateway = payoutGateway,
                    onGatewayChange = { payoutGateway = it },
                    payoutRecipient = payoutRecipient,
                    onRecipientChange = { payoutRecipient = it },
                    payoutAmountInput = payoutAmountInput,
                    onAmountChange = { payoutAmountInput = it },
                    payoutCountry = payoutCountry,
                    onCountryChange = { payoutCountry = it },
                    selectedRwandaCarrier = selectedRwandaCarrier,
                    onRwandaCarrierChange = { selectedRwandaCarrier = it },
                    isAutoPayoutEnabled = isAutoPayoutEnabled,
                    autoPayoutRecipient = autoPayoutRecipient,
                    autoPayoutCarrier = autoPayoutCarrier,
                    onToggleAutoPayout = { viewModel.toggleAutoPayout(it) },
                    onUpdateAutoPayoutSettings = { rec, carrier -> viewModel.updateAutoPayoutSettings(rec, carrier) },
                    payoutStatus = payoutStatus,
                    isSimulationMode = isSimulationMode,
                    onToggleSimulationMode = { viewModel.toggleSimulationMode(it) },
                    onInitiatePayout = {
                        val rwfAmt = payoutAmountInput.toDoubleOrNull() ?: 0.0
                        val amtUSD = rwfAmt / 1310.0
                        val carrierCode = if (selectedRwandaCarrier == "MTN MoMo") "MTN" else "Airtel"
                        viewModel.requestPayout(
                            type = payoutGateway,
                            recipient = payoutRecipient,
                            amountUSD = amtUSD,
                            country = payoutCountry,
                            paymentMethod = if (payoutCountry.trim().equals("Rwanda", ignoreCase = true) && payoutGateway == "Momo") carrierCode else "momo"
                        )
                    },
                    onResetStatus = { viewModel.resetPayoutStatus() },
                    apiConfigExpanded = apiConfigExpanded,
                    onToggleConfig = { apiConfigExpanded = !apiConfigExpanded },
                    apiUserId = customUserIdInput,
                    onUserIdChange = { customUserIdInput = it },
                    apiKey = customApiKeyInput,
                    onApiKeyChange = { customApiKeyInput = it },
                    onSaveCredentials = {
                        viewModel.updateCredentials(customUserIdInput, customApiKeyInput)
                        keyboardController?.hide()
                    },
                    payoutEngine = payoutEngine,
                    onEngineChange = { viewModel.updatePayoutEngine(it) },
                    momoSubscriptionKey = customMomoSubKeyInput,
                    onMomoSubKeyChange = { customMomoSubKeyInput = it },
                    momoApiUser = customMomoApiUserInput,
                    onMomoApiUserChange = { customMomoApiUserInput = it },
                    momoApiKey = customMomoApiKeyInput,
                    onMomoApiKeyChange = { customMomoApiKeyInput = it },
                    momoTargetEnv = customMomoTargetEnvInput,
                    onMomoTargetEnvChange = { customMomoTargetEnvInput = it },
                    onSaveMomoCredentials = {
                        viewModel.updateMomoCredentials(
                            subscriptionKey = customMomoSubKeyInput,
                            apiUser = customMomoApiUserInput,
                            apiKey = customMomoApiKeyInput,
                            targetEnv = customMomoTargetEnvInput
                        )
                        keyboardController?.hide()
                    }
                )
            }

            // Real Cashout Payout Logs List Section
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Payouts Icon",
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Payouts History",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        )
                    }

                    if (transactions.isNotEmpty()) {
                        TextButton(
                            onClick = { viewModel.deleteTransactionHistory() },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.testTag("clear_payouts_button")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Clear Payouts", Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear")
                        }
                    }
                }
            }

            if (transactions.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = "No payouts initiated yet. Gain coins from sessions and cash out above!",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp).fillMaxWidth()
                        )
                    }
                }
            } else {
                items(
                    items = transactions,
                    key = { "txn_${it.id}" }
                ) { txn ->
                    PayoutTransactionItemRow(txn = txn)
                }
            }

            // History Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "History Icon",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sessions List",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        )
                    }

                    if (sessions.isNotEmpty()) {
                        TextButton(
                            onClick = { showClearConfirm = true },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.testTag("clear_all_button")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Clear All", Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear")
                        }
                    }
                }
            }

            // Dynamic list of completed sessions
            if (sessions.isEmpty()) {
                item {
                    EmptyHistoryPlaceholder()
                }
            } else {
                items(
                    items = sessions,
                    key = { it.id }
                ) { session ->
                    SessionItemRow(
                        session = session,
                        onDelete = { viewModel.deleteSession(session.id) }
                    )
                }
            }
        }

        // Standard Dismiss Dialog
        if (showClearConfirm) {
            AlertDialog(
                onDismissRequest = { showClearConfirm = false },
                title = { Text("Clear All History?") },
                text = { Text("Do you want to permanently delete all your earnings history?") },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        onClick = {
                            viewModel.clearAllHistory()
                            showClearConfirm = false
                        }
                    ) {
                        Text("Clear All")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearConfirm = false }) {
                        Text("Cancel")
                    }
                },
                modifier = Modifier.testTag("clear_confirm_dialog")
            )
        }
    }
}

@Composable
fun HeaderComponent() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "Time Earning",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.SansSerif,
                    letterSpacing = (-1).sp,
                    color = MaterialTheme.colorScheme.primary
                )
            )
            Text(
                text = "Turn focus into mock compounds",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            )
        }
        
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .drawBehind {
                    drawCircle(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF34D399), Color(0xFFC084FC))
                        ),
                        radius = size.width / 4f,
                        center = Offset(size.width * 0.75f, size.height * 0.25f)
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "App Logo Accent",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun StatsPanelComponent(stats: StatsState) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stats_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Monetary Stats",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Historical Dashboard",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Total Earned (RWF)",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    )
                    Text(
                        text = String.format(Locale.US, "%,.0f RWF", stats.totalEarned * 1310.0),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                Divider(
                    modifier = Modifier
                        .height(48.dp)
                        .width(1.dp)
                        .align(Alignment.CenterVertically)
                        .padding(horizontal = 8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Focus Duration",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    )
                    Text(
                        text = formatMinutes(stats.totalTimeSeconds),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Efficiency Icon",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Avg Speed: " + String.format(Locale.US, "%,.0f RWF/hr", stats.avgHourlyRate * 1310.0),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Count Icon",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Sessions: ${stats.sessionCount}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun ActiveFocusControlPanel(
    jobName: String,
    hourlyRate: Double,
    isRunning: Boolean,
    elapsedSeconds: Long,
    elapsedEarnings: Double,
    onJobNameChange: (String) -> Unit,
    wageInput: String,
    onWageInputChange: (String) -> Unit,
    onPresetSelected: (Double) -> Unit,
    onPlayPause: () -> Unit,
    onReset: () -> Unit,
    onSave: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("action_focus_panel"),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "ACTIVE ACCUMULATOR",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    letterSpacing = 1.sp
                ),
                modifier = Modifier.padding(bottom = 16.dp)
            )

            VisualDynamicTickingArc(
                isRunning = isRunning,
                elapsedSeconds = elapsedSeconds,
                elapsedEarnings = elapsedEarnings
            )

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = jobName,
                onValueChange = onJobNameChange,
                label = { Text("Focus Job Target") },
                placeholder = { Text("What task are you executing?") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Work target",
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("job_name_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = wageInput,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*$"))) {
                        onWageInputChange(input)
                    }
                },
                label = { Text("Hourly Wage Rate (RWF/hr)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Wage rate icon",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wage_rate_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.secondary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Presets:",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                )

                val presets = listOf(15.0, 50.0, 100.0, 2340.0)
                presets.forEach { rate ->
                    val isSelected = Math.abs(hourlyRate - rate) < 0.01
                    val baseColor = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant
                    val textColor = if (isSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(baseColor)
                            .clickable { onPresetSelected(rate) }
                            .testTag("preset_rate_${rate.toInt()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        val textStr = if (rate >= 2340.0) "851 RWF/s" else if (rate == 100.0) "131k/h" else if (rate == 50.0) "65.5k/h" else "19.6k/h"
                        Text(
                            text = textStr,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onReset,
                    enabled = elapsedSeconds > 0,
                    modifier = Modifier
                        .size(54.dp)
                        .background(
                            color = if (elapsedSeconds > 0) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            shape = CircleShape
                        )
                        .testTag("reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset focus timer",
                        tint = if (elapsedSeconds > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = if (isRunning) {
                                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                                } else {
                                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.8f))
                                }
                            )
                        )
                        .clickable { onPlayPause() }
                        .padding(4.dp)
                        .testTag("play_pause_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isRunning) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .height(24.dp)
                                    .background(MaterialTheme.colorScheme.onPrimary, RoundedCornerShape(2.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .height(24.dp)
                                    .background(MaterialTheme.colorScheme.onPrimary, RoundedCornerShape(2.dp))
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Start Focus",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onSave,
                    enabled = elapsedSeconds > 0,
                    modifier = Modifier
                        .size(54.dp)
                        .background(
                            color = if (elapsedSeconds > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            shape = CircleShape
                        )
                        .testTag("save_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Save completed session",
                        tint = if (elapsedSeconds > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                }
            }
        }
    }
}

@Composable
fun VisualDynamicTickingArc(
    isRunning: Boolean,
    elapsedSeconds: Long,
    elapsedEarnings: Double
) {
    val infiniteTransition = rememberInfiniteTransition(label = "arc_rotation")
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle_rotation"
    )

    val currentRotation = if (isRunning) rotationAngle else 0f
    val arcPrimaryColor = MaterialTheme.colorScheme.primary
    val arcSecondaryColor = MaterialTheme.colorScheme.secondary

    Box(
        modifier = Modifier
            .size(190.dp)
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 8.dp.toPx()
            val diameterOffset = strokeWidth / 2f

            drawCircle(
                color = arcPrimaryColor.copy(alpha = 0.08f),
                radius = (size.minDimension / 2f) - diameterOffset,
                style = Stroke(width = strokeWidth)
            )

            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(arcPrimaryColor, arcSecondaryColor, arcPrimaryColor),
                    center = center
                ),
                startAngle = -90f + currentRotation,
                sweepAngle = if (elapsedSeconds > 0) Math.min(360f, (elapsedSeconds % 60) * 6f) else 15f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(0.85f)
        ) {
            Text(
                text = formatDuration(elapsedSeconds),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                ),
                modifier = Modifier.padding(bottom = 2.dp)
            )

            Text(
                text = String.format(Locale.US, "%,.2f RWF", elapsedEarnings * 1310.0),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 28.sp,
                    color = arcPrimaryColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "accumulated",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    fontWeight = FontWeight.Medium
                )
            )
        }
    }
}

@Composable
fun SessionItemRow(
    session: FocusSession,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_item_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Added Coins",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = session.jobName,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Duration info",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${formatDuration(session.durationSeconds)} at ${String.format(Locale.US, "%,.0f", session.hourlyRate * 1310.0)} RWF/hr",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    )
                }

                Text(
                    text = formatDate(session.timestamp),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "+" + String.format(Locale.US, "%,.0f RWF", session.totalEarned * 1310.0),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.padding(end = 8.dp)
                )

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("delete_item_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Delete Single Item",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyHistoryPlaceholder() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(MaterialTheme.colorScheme.surface, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Empty History Drawer",
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Ready to value your focus?",
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        )
        Text(
            text = "Your completed focus sessions will accumulate wealth and list here. Set your wage rate and click play above to begin.",
            style = MaterialTheme.typography.labelMedium.copy(
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .padding(top = 4.dp)
        )
    }
}

fun formatDuration(seconds: Long): String {
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
}

fun formatMinutes(seconds: Long): String {
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    return if (hrs > 0) {
        String.format(Locale.US, "%dh %dm", hrs, mins)
    } else {
        String.format(Locale.US, "%dm", mins)
    }
}

fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

@Composable
fun ShoppingGoalsComponent(
    availableBalance: Double,
    goals: List<ShoppingGoal>,
    onAddGoal: (String, Double) -> Unit,
    onPurchaseGoal: (ShoppingGoal, String, String, String) -> Unit,
    onDeleteGoal: (Int) -> Unit,
    onClearAllGoals: () -> Unit,
    defaultRecipient: String,
    defaultCountry: String,
    selectedCarrier: String
) {
    var isAdding by remember { mutableStateOf(false) }
    var goalName by remember { mutableStateOf("") }
    var goalCostInput by remember { mutableStateOf("") }

    // For target payout settings
    var customRecipient by remember { mutableStateOf(defaultRecipient) }
    var customCountry by remember { mutableStateOf(defaultCountry) }
    var carrier by remember { mutableStateOf(selectedCarrier) }

    LaunchedEffect(defaultRecipient, defaultCountry, selectedCarrier) {
        if (customRecipient.isEmpty() || customRecipient == "+250795967985") {
            customRecipient = defaultRecipient
        }
        if (customCountry.isEmpty() || customCountry == "Rwanda") {
            customCountry = defaultCountry
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shopping_goals_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF8B5CF6).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = "Shopping Goals",
                            tint = Color(0xFF7C3AED),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Buy List / Goals",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Convert focus earnings into real-world purchases",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }

                TextButton(
                    onClick = { isAdding = !isAdding },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF7C3AED))
                ) {
                    Icon(
                        imageVector = if (isAdding) Icons.Default.Close else Icons.Default.Add,
                        contentDescription = "Toggle Add Goal",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isAdding) "Close" else "Add Goal", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            }

            if (isAdding) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "What do you want to buy?",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = goalName,
                            onValueChange = { goalName = it },
                            placeholder = { Text("e.g. Internet Broadband bundle, Shoes, Bread") },
                            label = { Text("Item Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = goalCostInput,
                            onValueChange = {
                                if (it.isEmpty() || it.matches(Regex("^\\d*$"))) {
                                    goalCostInput = it
                                }
                            },
                            placeholder = { Text("e.g. 1500") },
                            label = { Text("Cost in RWF") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val costRwf = goalCostInput.toDoubleOrNull() ?: 0.0
                                val costUSD = costRwf / 1310.0
                                if (goalName.trim().isNotEmpty() && costUSD > 0.0) {
                                    onAddGoal(goalName.trim(), costUSD)
                                    goalName = ""
                                    goalCostInput = ""
                                    isAdding = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF7C3AED),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            enabled = goalName.trim().isNotEmpty() && (goalCostInput.toDoubleOrNull() ?: 0.0) > 0.0
                        ) {
                            Text("Create Goal", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Show active goals
            if (goals.isEmpty()) {
                // Presets helper to auto-populate if empty
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF8B5CF6).copy(alpha = 0.05f))
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No goals added yet.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tap below to auto-load default Rwanda preset goals:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onAddGoal("1GB Internet Pack", 0.50) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6).copy(alpha = 0.15f), contentColor = Color(0xFF6D28D9)),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("+ Internet (655 RWF)", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold))
                            }
                            Button(
                                onClick = { onAddGoal("Daily Food Pack", 1.50) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6).copy(alpha = 0.15f), contentColor = Color(0xFF6D28D9)),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("+ Food (1,965 RWF)", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            } else {
                // Goal payout destination customization drawer
                var showDestSettings by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDestSettings = !showDestSettings }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Phone, contentDescription = "MoMo settings", tint = Color(0xFF7C3AED), modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "MoMo Destination: $customRecipient ($carrier)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF7C3AED)
                        )
                    }
                    Text(
                        text = if (showDestSettings) "Hide" else "Change",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = Color(0xFF7C3AED))
                    )
                }

                if (showDestSettings) {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF8B5CF6).copy(alpha = 0.05f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            OutlinedTextField(
                                value = customRecipient,
                                onValueChange = { customRecipient = it },
                                label = { Text("Recipient Phone Number") },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = customCountry,
                                onValueChange = { customCountry = it },
                                label = { Text("Country") },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { carrier = "MTN MoMo" },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (carrier == "MTN MoMo") Color(0xFFFBBF24) else Color.White,
                                        contentColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f).height(32.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("MTN MoMo", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                Button(
                                    onClick = { carrier = "Airtel Money" },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (carrier == "Airtel Money") Color(0xFFDC2626) else Color.White,
                                        contentColor = if (carrier == "Airtel Money") Color.White else Color.Black
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f).height(32.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("Airtel Money", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    goals.forEach { goal ->
                        val isEnough = availableBalance >= goal.costUSD
                        val progress = if (goal.isPurchased) 1.0f else (availableBalance / goal.costUSD).coerceAtMost(1.0).toFloat()
                        val percent = (progress * 100).toInt()

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (goal.isPurchased) Color(0xFFD1FAE5).copy(alpha = 0.3f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                            ),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (goal.isPurchased) Color(0xFF34D399).copy(alpha = 0.4f)
                                else if (isEnough) Color(0xFF8B5CF6).copy(alpha = 0.3f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = goal.name,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Cost: " + String.format(Locale.US, "%,.0f RWF", goal.costUSD * 1310.0) + " (~$" + String.format(Locale.US, "%.2f USD", goal.costUSD) + ")",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                    }
                                    
                                    Box(contentAlignment = Alignment.Center) {
                                        if (goal.isPurchased) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0xFF10B981))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Purchased Status",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(10.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    "BOUGHT VIA MOMO",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )
                                                )
                                            }
                                        } else {
                                            IconButton(
                                                onClick = { onDeleteGoal(goal.id) },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete Goal",
                                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (!goal.isPurchased) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            color = if (isEnough) Color(0xFF10B981) else Color(0xFF8B5CF6),
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "$percent%",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isEnough) Color(0xFF10B981) else Color(0xFF8B5CF6)
                                        )
                                    }

                                    if (isEnough) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = {
                                                val carrierMethod = if (customCountry.trim().equals("Rwanda", ignoreCase = true) && carrier == "MTN MoMo") "MTN" else if (customCountry.trim().equals("Rwanda", ignoreCase = true)) "Airtel" else "momo"
                                                onPurchaseGoal(goal, customRecipient, customCountry, carrierMethod)
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF10B981),
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                            contentPadding = PaddingValues(vertical = 4.dp, horizontal = 12.dp)
                                        ) {
                                            Icon(Icons.Default.Phone, contentDescription = "Buy with MoMo", modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Convert & Buy via MoMo Account",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black)
                                            )
                                        }
                                    } else {
                                        val remaining = goal.costUSD - availableBalance
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = String.format(Locale.US, "Focus to save %,.0f RWF more, then click to cashout!", remaining * 1310.0),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PayoutPanelComponent(
    availableBalance: Double,
    onAddFunds: (Double) -> Unit,
    payoutGateway: String,
    onGatewayChange: (String) -> Unit,
    payoutRecipient: String,
    onRecipientChange: (String) -> Unit,
    payoutAmountInput: String,
    onAmountChange: (String) -> Unit,
    payoutCountry: String,
    onCountryChange: (String) -> Unit,
    selectedRwandaCarrier: String,
    onRwandaCarrierChange: (String) -> Unit,
    isAutoPayoutEnabled: Boolean,
    autoPayoutRecipient: String,
    autoPayoutCarrier: String,
    onToggleAutoPayout: (Boolean) -> Unit,
    onUpdateAutoPayoutSettings: (String, String) -> Unit,
    payoutStatus: PayoutStatus,
    isSimulationMode: Boolean,
    onToggleSimulationMode: (Boolean) -> Unit,
    onInitiatePayout: () -> Unit,
    onResetStatus: () -> Unit,
    apiConfigExpanded: Boolean,
    onToggleConfig: () -> Unit,
    apiUserId: String,
    onUserIdChange: (String) -> Unit,
    apiKey: String,
    onApiKeyChange: (String) -> Unit,
    onSaveCredentials: () -> Unit,
    payoutEngine: String,
    onEngineChange: (String) -> Unit,
    momoSubscriptionKey: String,
    onMomoSubKeyChange: (String) -> Unit,
    momoApiUser: String,
    onMomoApiUserChange: (String) -> Unit,
    momoApiKey: String,
    onMomoApiKeyChange: (String) -> Unit,
    momoTargetEnv: String,
    onMomoTargetEnvChange: (String) -> Unit,
    onSaveMomoCredentials: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payout_panel_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF10B981).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Payouts",
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Real Physical Payouts",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                if (isSimulationMode) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF3B82F6).copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "SIMULATOR ACTIVE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF2563EB)
                            )
                        )
                    }
                }
            }

            // Balanced dynamic live earnings state banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF10B981).copy(alpha = 0.08f))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "AVAILABLE FOR CASHOUT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF047857)
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = String.format(Locale.US, "%,.0f RWF", availableBalance * 1310.0),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF065F46)
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF10B981))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Chimoney Active",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Divider(color = Color(0xFF10B981).copy(alpha = 0.2f))
                Spacer(modifier = Modifier.height(10.dp))
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "TOP UP INSTANT BALANCE FOR TESTING",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF047857),
                            fontSize = 10.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { onAddFunds(10.0) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857)),
                            modifier = Modifier.weight(1f).height(38.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Text("+13,100 RWF", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Button(
                            onClick = { onAddFunds(50.0) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857)),
                            modifier = Modifier.weight(1f).height(38.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Text("+65,500 RWF", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Button(
                            onClick = { onAddFunds(160.0) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                            modifier = Modifier.weight(1.2f).height(38.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Text("+209,600 RWF", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.White)
                        }
                    }
                }
            }

            // Automated Minute-by-Minute Payout section
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth().testTag("auto_payout_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isAutoPayoutEnabled) Color(0xFF10B981).copy(alpha = 0.05f) 
                                     else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                ),
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.dp,
                    color = if (isAutoPayoutEnabled) Color(0xFF10B981) 
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (isAutoPayoutEnabled) Color(0xFF10B981) else Color.Gray)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Minute-by-Minute Autopayout",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (isAutoPayoutEnabled) Color(0xFF047857) else MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Instantly auto-transfers completed minutes of focus directly to MoMo wallets in Rwanda.",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                        
                        Switch(
                            checked = isAutoPayoutEnabled,
                            onCheckedChange = { onToggleAutoPayout(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF10B981),
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.testTag("auto_payout_switch")
                        )
                    }

                    if (isAutoPayoutEnabled) {
                        val activeRec = autoPayoutRecipient
                        val activeCarrier = autoPayoutCarrier

                        Spacer(modifier = Modifier.height(10.dp))
                        Divider(color = Color(0xFF10B981).copy(alpha = 0.2f))
                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Auto-Payout Destination Wallet:",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        
                        // Select target recipient for auto payout
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onUpdateAutoPayoutSettings("+250795967985", "MTN MoMo") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (activeRec == "+250795967985") Color(0xFFFBBF24) else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (activeRec == "+250795967985") Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f).height(38.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (activeRec == "+250795967985") Icons.Default.Check else Icons.Default.Add,
                                        contentDescription = "MTN MoMo",
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("MTN: 0795967985", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp))
                                }
                            }

                            Button(
                                onClick = { onUpdateAutoPayoutSettings("+250733745176", "Airtel Money") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (activeRec == "+250733745176") Color(0xFFDC2626) else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (activeRec == "+250733745176") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f).height(38.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (activeRec == "+250733745176") Icons.Default.Check else Icons.Default.Add,
                                        contentDescription = "Airtel Money",
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Airtel: 0733745176", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF10B981).copy(alpha = 0.1f))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Active Auto Setup",
                                tint = Color(0xFF047857),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Minutes send immediately to $activeRec ($activeCarrier)!",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF065F46)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Select Cashout Method & Gateway:",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                ),
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Segmented interactive selection Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val methods = listOf("Momo" to "Mobile Money", "Chimoney" to "USD Email", "Airtime" to "Phone Airtime")
                methods.forEach { (type, description) ->
                    val isSelected = payoutGateway == type
                    val containerColor = if (isSelected) Color(0xFF10B981) else MaterialTheme.colorScheme.surfaceVariant
                    val contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(containerColor)
                            .clickable { onGatewayChange(type) }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = type,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = contentColor
                            )
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = description,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                color = contentColor.copy(alpha = 0.8f)
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Subtitle explanations for user confidence
            Text(
                text = when (payoutGateway) {
                    "Chimoney" -> "Sends a real physical money payout link directly to the recipient's email address via Chimoney."
                    "Momo" -> "Instantly transfers real funds directly into local mobile money wallets in Rwanda (MTN MoMo, Airtel Money)."
                    "Airtime" -> "Top-up a mobile number instantly with local network communications credit in seconds."
                    else -> ""
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    fontWeight = FontWeight.Normal
                ),
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Specific Carrier selector for Rwanda Momo payouts
            if (payoutGateway == "Momo" && payoutCountry.trim().equals("Rwanda", ignoreCase = true)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.05f))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Rwanda Mobile Carrier Selection:",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("MTN MoMo", "Airtel Money").forEach { carrier ->
                            val isSelected = selectedRwandaCarrier == carrier
                            val carrierBg = if (isSelected) {
                                if (carrier == "MTN MoMo") Color(0xFFFBBF24) else Color(0xFFDC2626) // MTN yellow, Airtel red
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                            val carrierFg = if (isSelected) {
                                if (carrier == "MTN MoMo") Color.Black else Color.White
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(carrierBg)
                                    .clickable { onRwandaCarrierChange(carrier) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Default.Check else Icons.Default.Add,
                                        contentDescription = carrier,
                                        tint = carrierFg,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = carrier,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = carrierFg
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Inputs section
            OutlinedTextField(
                value = payoutRecipient,
                onValueChange = onRecipientChange,
                label = {
                    Text(
                        when (payoutGateway) {
                            "Chimoney" -> "Recipient Contact Email"
                            "Momo" -> {
                                if (payoutCountry.trim().equals("Rwanda", ignoreCase = true)) "Rwanda ($selectedRwandaCarrier) Phone"
                                else "Momo Phone Number"
                            }
                            "Airtime" -> "Phone Number"
                            else -> "Recipient"
                        }
                    )
                },
                placeholder = {
                    Text(
                        when (payoutGateway) {
                            "Chimoney" -> "e.g. you@example.com"
                            "Momo" -> {
                                if (payoutCountry.trim().equals("Rwanda", ignoreCase = true)) "+250795967985"
                                else "+250733745176"
                            }
                            "Airtime" -> {
                                if (payoutCountry.trim().equals("Rwanda", ignoreCase = true)) "+250795967985"
                                else "+250733745176"
                            }
                            else -> ""
                        }
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (payoutGateway == "Chimoney") Icons.Default.Email else Icons.Default.Phone,
                        contentDescription = "Contact Mode",
                        tint = Color(0xFF10B981)
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("payout_recipient_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF10B981),
                    unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )

            // Country prefix help for Rwanda Momo
            if (payoutGateway != "Chimoney" && payoutCountry.trim().equals("Rwanda", ignoreCase = true)) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Phone number needs clear prefix +250",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    )

                    TextButton(
                        onClick = {
                            var clean = payoutRecipient.trim()
                            if (clean.startsWith("0")) {
                                clean = "+250" + clean.substring(1)
                            } else if (clean.isNotEmpty() && !clean.startsWith("+")) {
                                clean = "+250" + clean
                            } else if (clean.isEmpty()) {
                                clean = "+250"
                            }
                            onRecipientChange(clean)
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF10B981)),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text(
                            text = "⚡ Format with +250",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    )
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Quick Send Destination:",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onRecipientChange("+250795967985")
                                    onRwandaCarrierChange("MTN MoMo")
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFBBF24),
                                    contentColor = Color.Black
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.weight(1f).height(30.dp)
                            ) {
                                Text(
                                    "MTN: 0795967985",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Black)
                                )
                            }
                            Button(
                                onClick = {
                                    onRecipientChange("+250733745176")
                                    onRwandaCarrierChange("Airtel Money")
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFDC2626),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.weight(1f).height(30.dp)
                            ) {
                                Text(
                                    "Airtel: 0733745176",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = payoutAmountInput,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*$"))) {
                        onAmountChange(input)
                    }
                },
                label = { Text("Payout Amount (RWF)") },
                placeholder = { Text("0") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "RWF amount",
                        tint = Color(0xFF10B981)
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("payout_amount_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF10B981),
                    unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )

            // Dynamic Conversion Preview for cash RWF
            if (payoutCountry.trim().equals("Rwanda", ignoreCase = true) && (payoutGateway == "Momo" || payoutGateway == "Airtime")) {
                val rwfAmount = payoutAmountInput.toDoubleOrNull() ?: 0.0
                val usdEquivalent = rwfAmount / 1310.0 // market standard rate roughly
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF10B981).copy(alpha = 0.08f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "RWF Cash Conversion Preview",
                            tint = Color(0xFF047857),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (rwfAmount <= 0) "Cash out directly to physical Rwandan Francs (RWF) at ~1,310 RWF per dollar."
                            else String.format(Locale.US, "Estimated payout amount: %,.0f RWF (~$%.2f USD) physical cash!", rwfAmount, usdEquivalent),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF065F46)
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick suggestion presets of cashout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Presets:",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                )

                val suggestions = listOf(1000.0, 5000.0, 10000.0, 50000.0)
                suggestions.forEach { valAmt ->
                    val isApplicable = (availableBalance * 1310.0) >= valAmt
                    val borderCol = if (isApplicable) Color(0xFF10B981) else MaterialTheme.colorScheme.surfaceVariant
                    val textCol = if (isApplicable) Color(0xFF047857) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable(enabled = isApplicable) {
                                onAmountChange(String.format(Locale.US, "%.0f", valAmt))
                            }
                            .drawBehind {
                                drawRoundRect(
                                    color = borderCol,
                                    style = Stroke(width = 1.dp.toPx()),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx())
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val labelText = if (valAmt >= 1000.0) "${(valAmt/1000.0).toInt()}k RWF" else "${valAmt.toInt()} RWF"
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = textCol
                            )
                        )
                    }
                }

                // MAX button
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (availableBalance > 0) Color(0xFFD1FAE5) else MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(enabled = availableBalance > 0) {
                            onAmountChange(String.format(Locale.US, "%.0f", availableBalance * 1310.0))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "MAX",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            color = if (availableBalance > 0) Color(0xFF065F46) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                        )
                    )
                }
            }

            if (payoutGateway != "Chimoney") {
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = payoutCountry,
                    onValueChange = onCountryChange,
                    label = { Text("Country (e.g. Rwanda, Nigeria, Kenya)") },
                    placeholder = { Text("e.g. Rwanda") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Flag Country",
                            tint = Color(0xFF10B981)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("payout_country_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF10B981),
                        unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )

                if (!payoutCountry.trim().equals("Rwanda", ignoreCase = true)) {
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(
                        onClick = { onCountryChange("Rwanda") },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF10B981)),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text(
                            text = "⚡ Set country to Rwanda for local MoMo payouts",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Expandable settings block for custom credentials configuration
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleConfig() }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings icon",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Configure Chimoney credentials",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    )
                }
                Icon(
                    imageVector = if (apiConfigExpanded) Icons.Default.Check else Icons.Default.Add,
                    contentDescription = "Expand toggle",
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    modifier = Modifier.size(16.dp)
                )
            }

            if (apiConfigExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp)
                        .background(
                            color = MaterialTheme.colorScheme.background,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(12.dp)
                ) {


                    // Educational Real-World Payout Integration Guide Banner
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "How to Receive Real Money to Your Phone:",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "1. Sign up on chimoney.io to get your developer keys.\n" +
                                       "2. Add actual funds into your Chimoney dashboard balance.\n" +
                                       "3. Copy-paste your API KEY and USER ID below.\n" +
                                       "4. Start focus sessions to build balance, then disburse real cash!\n\n" +
                                       "⚠️ Note: The default credentials are limit-restricted demo keys. Transactions made with them will show 'FAILED' in the log below with a server error, since they do not hold real funds to distribute to external phone numbers.\n\n" +
                                       "from pay import PayClass\n\n" +
                                       "callPay = PayClass.momopay(\"50000\", \"RWF\", \"1234test\", \"250795967985\", \"donate to payee\")\n\n" +
                                       "if callPay[\"response\"] == 200 or callPay[\"response\"] == 202:\n" +
                                       "     #Verify the transaction\n" +
                                       "     verify = PayClass.verifymomo(callPay[\"ref\"])\n" +
                                       "     if verify[\"status\"] == \"successful\":\n" +
                                       "        print(\"thank you for buying this item!\")\n" +
                                       "     else:\n" +
                                       "        print(\"cannot buy this item\")\n" +
                                       "  api_key_collections = \"32007e4f0b1b4e4d849d3fe3954a19a3\"\n" +
                                       "   disbursements_subkey = \"41b3f178c3d64b929a92e847cce04c8f\"\n" +
                                       "     collections_apiuser = \"3812a78b-942b-41a9-a1e0-5bc17ed90fda\"",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "Core Payout Infrastructure Engine:",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val engines = listOf(
                            "Chimoney" to "Chimoney Global",
                            "DirectMomo" to "Direct MTN MoMo API"
                        )
                        engines.forEach { (eng, name) ->
                            val isSel = payoutEngine == eng
                            val bg = if (isSel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant
                            val tc = if (isSel) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                            
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bg)
                                    .clickable { onEngineChange(eng) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = tc)
                                )
                            }
                        }
                    }

                    if (payoutEngine == "Chimoney") {
                        Text(
                            text = "Modify Chimoney Developer Keys below:",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        OutlinedTextField(
                            value = apiUserId,
                            onValueChange = onUserIdChange,
                            label = { Text("API USER ID") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().testTag("custom_user_id_field"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = onApiKeyChange,
                            label = { Text("API KEY") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().testTag("custom_api_key_field"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = onSaveCredentials,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Save Chimoney Credentials",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    } else {
                        Text(
                            text = "Direct MTN MoMo Developer Sandbox/Production API Credentials:",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        OutlinedTextField(
                            value = momoSubscriptionKey,
                            onValueChange = onMomoSubKeyChange,
                            label = { Text("Ocp-Apim-Subscription-Key") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().testTag("momo_subscription_key_field"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = momoApiUser,
                            onValueChange = onMomoApiUserChange,
                            label = { Text("Direct MoMo API User UUID") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().testTag("momo_api_user_field"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = momoApiKey,
                            onValueChange = onMomoApiKeyChange,
                            label = { Text("Direct MoMo API Key / Secret") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().testTag("momo_api_key_field"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = momoTargetEnv,
                            onValueChange = onMomoTargetEnvChange,
                            label = { Text("Target Environment (sandbox / production)") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().testTag("momo_target_env_field"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = onSaveMomoCredentials,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Save MTN MoMo Credentials",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // Real payouts Status Alerts Banner
            when (payoutStatus) {
                is PayoutStatus.Loading -> {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF10B981)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Authorizing transaction... Connecting with Chimoney global payout hubs.",
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is PayoutStatus.Success -> {
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFD1FAE5))
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Success check",
                                tint = Color(0xFF047857),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Cashout Dispatched Successfully!",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF065F46)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onResetStatus, modifier = Modifier.size(18.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Close Status", tint = Color(0xFF065F46), modifier = Modifier.size(12.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = payoutStatus.message,
                            style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF047857))
                        )
                    }
                }
                is PayoutStatus.Error -> {
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFEE2E2))
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Error clear",
                                tint = Color(0xFFB91C1C),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Cashout Failed",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF991B1B)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onResetStatus, modifier = Modifier.size(18.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Close Status", tint = Color(0xFF991B1B), modifier = Modifier.size(12.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = payoutStatus.errorMsg,
                            style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFB91C1C))
                        )
                    }
                }
                PayoutStatus.Idle -> { /* do nothing */ }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action trigger button
            val parsedAmt = payoutAmountInput.toDoubleOrNull() ?: 0.0
            val isEnabled = payoutRecipient.isNotBlank() &&
                    parsedAmt > 0 &&
                    (parsedAmt / 1310.0) <= availableBalance &&
                    payoutStatus !is PayoutStatus.Loading

            Button(
                onClick = onInitiatePayout,
                enabled = isEnabled,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF10B981),
                    contentColor = Color.White,
                    disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("initiate_payout_button")
            ) {
                Text(
                    text = if (payoutStatus is PayoutStatus.Loading) "Processing Cashout..." else "Confirm & Disburse Payout",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
fun PayoutTransactionItemRow(txn: PayoutTransaction) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payout_item_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isSuccess = txn.status == "SUCCESS"
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (isSuccess) Color(0xFFD1FAE5) else Color(0xFFFEE2E2)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSuccess) Icons.Default.Check else Icons.Default.Close,
                    contentDescription = txn.status,
                    tint = if (isSuccess) Color(0xFF047857) else Color(0xFFB91C1C),
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "${txn.type} Cashout",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                
                Text(
                    text = "To: ${txn.recipient}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (txn.errorDetails != null) {
                    Text(
                        text = "Error: ${txn.errorDetails}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            color = Color(0xFFB91C1C)
                        )
                    )
                }

                Text(
                    text = formatDate(txn.timestamp),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Text(
                text = "-" + String.format(Locale.US, "%,.0f RWF", txn.amountUSD * 1310.0),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isSuccess) Color(0xFF047857) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                ),
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}
