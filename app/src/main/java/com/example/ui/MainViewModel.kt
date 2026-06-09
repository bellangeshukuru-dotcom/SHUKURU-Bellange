package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class StatsState(
    val totalTimeSeconds: Long = 0L,
    val totalEarned: Double = 0.0,
    val avgHourlyRate: Double = 0.0,
    val sessionCount: Int = 0
)

sealed class PayoutStatus {
    object Idle : PayoutStatus()
    object Loading : PayoutStatus()
    data class Success(val message: String) : PayoutStatus()
    data class Error(val errorMsg: String) : PayoutStatus()
}

class MainViewModel(private val repository: FocusSessionRepository) : ViewModel() {

    // Chimoney credentials state flows
    private val _apiUserId = MutableStateFlow("3812a78b-942b-41a9-a1e0-5bc17ed90fda")
    val apiUserId: StateFlow<String> = _apiUserId.asStateFlow()

    private val _apiKey = MutableStateFlow("41b3f178c3d64b929a92e847cce04c8f")
    val apiKey: StateFlow<String> = _apiKey.asStateFlow()

    // Direct MTN MoMo credentials state flows
    private val _payoutEngine = MutableStateFlow("DirectMomo") // Default to Direct MTN MoMo per user request
    val payoutEngine: StateFlow<String> = _payoutEngine.asStateFlow()

    private val _momoSubscriptionKey = MutableStateFlow(
        try { com.example.BuildConfig.MOMO_SUBSCRIPTION_KEY } catch (e: Throwable) { "8dccfaf23e1845dd9639fe4255eaf362" }
    )
    val momoSubscriptionKey: StateFlow<String> = _momoSubscriptionKey.asStateFlow()

    private val _momoApiUser = MutableStateFlow(
        try { com.example.BuildConfig.MOMO_API_USER_UUID } catch (e: Throwable) { "af37a9b6-71c0-4e8e-8d35-35d3db8a7bc0" }
    )
    val momoApiUser: StateFlow<String> = _momoApiUser.asStateFlow()

    private val _momoApiKey = MutableStateFlow(
        try { com.example.BuildConfig.MOMO_API_KEY_SECRET } catch (e: Throwable) { "bed431971f784cfebd0c8b0b272f3a1b" }
    )
    val momoApiKey: StateFlow<String> = _momoApiKey.asStateFlow()

    private val _momoTargetEnv = MutableStateFlow(
        try { com.example.BuildConfig.MOMO_TARGET_ENVIRONMENT } catch (e: Throwable) { "sandbox" }
    )
    val momoTargetEnv: StateFlow<String> = _momoTargetEnv.asStateFlow()

    fun updatePayoutEngine(engine: String) {
        _payoutEngine.value = engine
    }

    fun updateMomoCredentials(subscriptionKey: String, apiUser: String, apiKey: String, targetEnv: String) {
        _momoSubscriptionKey.value = subscriptionKey
        _momoApiUser.value = apiUser
        _momoApiKey.value = apiKey
        _momoTargetEnv.value = targetEnv
    }

    private val _isSimulationMode = MutableStateFlow(false)
    val isSimulationMode: StateFlow<Boolean> = _isSimulationMode.asStateFlow()

    fun toggleSimulationMode(enabled: Boolean) {
        _isSimulationMode.value = false
    }

    private val _payoutStatus = MutableStateFlow<PayoutStatus>(PayoutStatus.Idle)
    val payoutStatus: StateFlow<PayoutStatus> = _payoutStatus.asStateFlow()

    // Timer and active session states
    private val _jobName = MutableStateFlow("Productive Focus")
    val jobName: StateFlow<String> = _jobName.asStateFlow()

    // Auto payout configuration states
    private val _isAutoPayoutEnabled = MutableStateFlow(false)
    val isAutoPayoutEnabled: StateFlow<Boolean> = _isAutoPayoutEnabled.asStateFlow()

    private val _autoPayoutRecipient = MutableStateFlow("+250795967985")
    val autoPayoutRecipient: StateFlow<String> = _autoPayoutRecipient.asStateFlow()

    private val _autoPayoutCarrier = MutableStateFlow("MTN MoMo")
    val autoPayoutCarrier: StateFlow<String> = _autoPayoutCarrier.asStateFlow()

    fun toggleAutoPayout(enabled: Boolean) {
        _isAutoPayoutEnabled.value = enabled
    }

    fun updateAutoPayoutSettings(recipient: String, carrier: String) {
        _autoPayoutRecipient.value = recipient
        _autoPayoutCarrier.value = carrier
    }

    private fun deductOneMinute() {
        if (accumulatedTimeMs >= 60000L) {
            accumulatedTimeMs -= 60000L
        } else {
            val needed = 60000L - accumulatedTimeMs
            accumulatedTimeMs = 0L
            sessionStartTimeMs += needed
        }
    }

    private fun deductSpentTime(secondsToDeduct: Long) {
        val msToDeduct = secondsToDeduct * 1000L
        if (accumulatedTimeMs >= msToDeduct) {
            accumulatedTimeMs -= msToDeduct
        } else {
            val needed = msToDeduct - accumulatedTimeMs
            accumulatedTimeMs = 0L
            sessionStartTimeMs += needed
        }
    }

    private val _hourlyRate = MutableStateFlow(2340.0) // Default premium rate $2340/hr (at least $0.65/sec)
    val hourlyRate: StateFlow<Double> = _hourlyRate.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0L)
    val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

    private val _elapsedEarnings = MutableStateFlow(0.0)
    val elapsedEarnings: StateFlow<Double> = _elapsedEarnings.asStateFlow()

    private var timerJob: Job? = null
    private var accumulatedTimeMs = 0L
    private var sessionStartTimeMs = 0L

    // Past sessions history
    val allSessions: StateFlow<List<FocusSession>> = repository.allSessions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allTransactions: StateFlow<List<PayoutTransaction>> = repository.allTransactions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allGoals: StateFlow<List<ShoppingGoal>> = repository.allGoals
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Calculate metrics reactively
    val stats: StateFlow<StatsState> = allSessions.map { sessions ->
        var totalSecs = 0L
        var totalCoins = 0.0
        sessions.forEach {
            totalSecs += it.durationSeconds
            totalCoins += it.totalEarned
        }
        val avgRate = if (totalSecs > 0) {
            (totalCoins / (totalSecs / 3600.0))
        } else {
            0.0
        }
        StatsState(
            totalTimeSeconds = totalSecs,
            totalEarned = totalCoins,
            avgHourlyRate = avgRate,
            sessionCount = sessions.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StatsState()
    )

    // Compute dynamic physical cashout balance (earned balance minus successful cashouts)
    val availableBalance: StateFlow<Double> = combine(allSessions, allTransactions) { sessions, txns ->
        val totalEarned = sessions.sumOf { it.totalEarned }
        val totalWithdrawn = txns.filter { it.status == "SUCCESS" }.sumOf { it.amountUSD }
        val bal = totalEarned - totalWithdrawn
        if (bal < 0.0) 0.0 else bal
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0.0
    )

    fun startSession() {
        if (_isRunning.value) return
        _isRunning.value = true
        sessionStartTimeMs = System.currentTimeMillis()

        timerJob = viewModelScope.launch {
            while (_isRunning.value) {
                val currentSessionElapsed = System.currentTimeMillis() - sessionStartTimeMs
                val totalElapsedMs = accumulatedTimeMs + currentSessionElapsed
                
                val secondsElapsed = totalElapsedMs / 1000
                _elapsedSeconds.value = secondsElapsed
                val currentEarnings = (secondsElapsed * _hourlyRate.value) / 3600.0
                _elapsedEarnings.value = currentEarnings
                
                // If the user has earned at least 1.0 USD, automatically save it to the account database
                if (currentEarnings >= 1.0) {
                    val usdToSave = 1.0
                    val rate = _hourlyRate.value
                    if (rate > 0.0) {
                        try {
                            val secondsNeeded = (3600.0 / rate).toLong()
                            repository.insert(
                                FocusSession(
                                    jobName = "${_jobName.value.trim().ifEmpty { "Unnamed Task" }} ($1.00 Milestone)",
                                    hourlyRate = rate,
                                    durationSeconds = secondsNeeded,
                                    totalEarned = usdToSave,
                                    timestamp = System.currentTimeMillis()
                                )
                            )
                            
                            deductSpentTime(secondsNeeded)
                            
                            // Rehydrate calculations immediately
                            val remainingElapsed = System.currentTimeMillis() - sessionStartTimeMs
                            val updatedElapsedMs = accumulatedTimeMs + remainingElapsed
                            val updatedSeconds = updatedElapsedMs / 1000
                            _elapsedSeconds.value = updatedSeconds
                            _elapsedEarnings.value = (updatedSeconds * _hourlyRate.value) / 3600.0
                        } catch (e: Exception) {
                            // Safe fallthrough
                        }
                    }
                }
                
                // If automatic payouts are enabled and we've reached a minute (60 seconds) or more
                if (_isAutoPayoutEnabled.value && _elapsedSeconds.value >= 60) {
                    val oneMinuteEarnings = (_hourlyRate.value * 60.0) / 3600.0
                    if (oneMinuteEarnings > 0.0) {
                        try {
                            // 1. Insert 1-minute block as saved focus session to update database and physical balance
                            repository.insert(
                                FocusSession(
                                    jobName = "${_jobName.value} (Auto-Earn Minute)",
                                    hourlyRate = _hourlyRate.value,
                                    durationSeconds = 60,
                                    totalEarned = oneMinuteEarnings,
                                    timestamp = System.currentTimeMillis()
                                )
                            )

                            // 2. Adjust active session timeline back by exactly 60 seconds
                            deductOneMinute()

                            // 3. Initiate automatic physical mobile money transfer to configured phone recipient
                            val recipientVal = _autoPayoutRecipient.value.trim()
                            val carrierVal = _autoPayoutCarrier.value
                            val carrierCode = if (carrierVal == "MTN MoMo" || carrierVal == "MTN") "MTN" else "Airtel"

                            requestPayout(
                                type = "Momo",
                                recipient = recipientVal,
                                amountUSD = oneMinuteEarnings,
                                country = "Rwanda",
                                paymentMethod = carrierCode
                            )
                        } catch (e: Exception) {
                            // Prevent any local exception from stopping the timer
                        }
                    }
                }
                
                delay(100) // update every 100ms for real-time decimal dynamic ticking
            }
        }
    }

    fun pauseSession() {
        if (!_isRunning.value) return
        _isRunning.value = false
        timerJob?.cancel()
        accumulatedTimeMs += System.currentTimeMillis() - sessionStartTimeMs
    }

    fun resetSession() {
        _isRunning.value = false
        timerJob?.cancel()
        accumulatedTimeMs = 0L
        sessionStartTimeMs = 0L
        _elapsedSeconds.value = 0L
        _elapsedEarnings.value = 0.0
    }

    fun saveSession() {
        val duration = _elapsedSeconds.value
        if (duration <= 0) return

        val earned = _elapsedEarnings.value
        val name = _jobName.value.trim().ifEmpty { "Unnamed Task" }
        val rate = _hourlyRate.value

        viewModelScope.launch {
            repository.insert(
                FocusSession(
                    jobName = name,
                    hourlyRate = rate,
                    durationSeconds = duration,
                    totalEarned = earned,
                    timestamp = System.currentTimeMillis()
                )
            )
            resetSession()
        }
    }

    fun deleteSession(id: Int) {
        viewModelScope.launch {
            repository.deleteById(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }

    fun addCustomFunds(amount: Double) {
        viewModelScope.launch {
            repository.insert(
                FocusSession(
                    jobName = "Admin Reward / Account Deposit",
                    hourlyRate = 0.0,
                    durationSeconds = 0L,
                    totalEarned = amount,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    fun updateJobName(newName: String) {
        _jobName.value = newName
    }

    fun updateHourlyRate(newRate: Double) {
        if (newRate >= 0) {
            _hourlyRate.value = newRate
            // Live-recalculate current earnings based on new hourly rate
            if (_elapsedSeconds.value > 0) {
                val totalElapsedMs = if (_isRunning.value) {
                    accumulatedTimeMs + (System.currentTimeMillis() - sessionStartTimeMs)
                } else {
                    accumulatedTimeMs
                }
                _elapsedEarnings.value = (totalElapsedMs / 1000.0) * newRate / 3600.0
            }
        }
    }

    // Setters for credentials
    fun updateCredentials(userId: String, parsedKey: String) {
        _apiUserId.value = userId
        _apiKey.value = parsedKey
    }

    fun resetPayoutStatus() {
        _payoutStatus.value = PayoutStatus.Idle
    }

    fun deleteTransactionHistory() {
        viewModelScope.launch {
            repository.clearAllTransactions()
        }
    }

    // Call Chimoney Payout endpoints dynamically
    fun requestPayout(type: String, recipient: String, amountUSD: Double, country: String? = null, paymentMethod: String = "momo") {
        if (amountUSD <= 0) {
            _payoutStatus.value = PayoutStatus.Error("Payout amount must be greater than 0")
            return
        }
        if (amountUSD > availableBalance.value) {
            _payoutStatus.value = PayoutStatus.Error("Insufficient balance for withdrawal")
            return
        }
        if (recipient.trim().isEmpty()) {
            _payoutStatus.value = PayoutStatus.Error("Recipient contact details cannot be empty")
            return
        }

        _payoutStatus.value = PayoutStatus.Loading
        viewModelScope.launch {
            if (_isSimulationMode.value) {
                delay(1200) // Simulate networking latency
                val finalType = if (_payoutEngine.value == "DirectMomo" && type == "Momo") "Direct MTN MoMo" else type
                val txn = PayoutTransaction(
                    type = finalType,
                    recipient = recipient.trim(),
                    amountUSD = amountUSD,
                    status = "SUCCESS"
                )
                repository.insertTransaction(txn)
                _payoutStatus.value = PayoutStatus.Success("Successfully made simulated $finalType payout of $$amountUSD to $recipient")
                return@launch
            }

            if (_payoutEngine.value == "DirectMomo" && type == "Momo") {
                try {
                    val basicAuth = "Basic " + android.util.Base64.encodeToString(
                        "${_momoApiUser.value.trim()}:${_momoApiKey.value.trim()}".toByteArray(),
                        android.util.Base64.NO_WRAP
                    )
                    
                    val tokenResponse = MtnMomoClient.getService(_momoTargetEnv.value).getDisbursementToken(
                        subscriptionKey = _momoSubscriptionKey.value.trim(),
                        basicAuth = basicAuth
                    )

                    if (tokenResponse.isSuccessful && tokenResponse.body() != null) {
                        val accessToken = tokenResponse.body()!!.accessToken
                        val mtnHeaders = mapOf(
                            "Authorization" to "Bearer $accessToken",
                            "X-Reference-Id" to java.util.UUID.randomUUID().toString(),
                            "X-Target-Environment" to _momoTargetEnv.value.trim(),
                            "Ocp-Apim-Subscription-Key" to _momoSubscriptionKey.value.trim(),
                            "Content-Type" to "application/json"
                        )

                        val amountRWF = (amountUSD * 1310.0).toInt().toString()

                        val transferReq = MtnMomoTransferRequest(
                            amount = amountRWF,
                            currency = "RWF",
                            externalId = (System.currentTimeMillis() % 10000000).toString(),
                            payee = MtnMomoParty(partyId = recipient.trim())
                        )

                        val payoutResp = MtnMomoClient.getService(_momoTargetEnv.value).transfer(mtnHeaders, transferReq)
                        if (payoutResp.isSuccessful || payoutResp.code() == 201 || payoutResp.code() == 202) {
                            val txn = PayoutTransaction(
                                type = "Direct MTN MoMo",
                                recipient = recipient.trim(),
                                amountUSD = amountUSD,
                                status = "SUCCESS"
                            )
                            repository.insertTransaction(txn)
                            _payoutStatus.value = PayoutStatus.Success("Direct MTN MoMo API: Successfully paid RWF $amountRWF to $recipient!")
                        } else {
                            val errBody = payoutResp.errorBody()?.string() ?: "HTTP error ${payoutResp.code()}"
                            val txn = PayoutTransaction(
                                type = "Direct MTN MoMo",
                                recipient = recipient.trim(),
                                amountUSD = amountUSD,
                                status = "FAILED",
                                errorDetails = errBody
                            )
                            repository.insertTransaction(txn)
                            _payoutStatus.value = PayoutStatus.Error("MTN MoMo transfer failed: $errBody")
                        }
                    } else {
                        val errBody = tokenResponse.errorBody()?.string() ?: "HTTP error ${tokenResponse.code()}"
                        val txn = PayoutTransaction(
                            type = "Direct MTN MoMo",
                            recipient = recipient.trim(),
                            amountUSD = amountUSD,
                            status = "FAILED",
                            errorDetails = "Token generation failed: $errBody"
                        )
                        repository.insertTransaction(txn)
                        _payoutStatus.value = PayoutStatus.Error("MTN MoMo token generation failed: $errBody")
                    }
                } catch (e: Exception) {
                    val errorMsg = e.localizedMessage ?: e.message ?: "MTN MoMo network processing error"
                    val txn = PayoutTransaction(
                        type = "Direct MTN MoMo",
                        recipient = recipient.trim(),
                        amountUSD = amountUSD,
                        status = "FAILED",
                        errorDetails = errorMsg
                    )
                    repository.insertTransaction(txn)
                    _payoutStatus.value = PayoutStatus.Error(errorMsg)
                }
                return@launch
            }

            try {
                val headers = mapOf(
                    "X-API-KEY" to _apiKey.value.trim(),
                    "X-USER-ID" to _apiUserId.value.trim(),
                    "X-API-USER-ID" to _apiUserId.value.trim(),
                    "Content-Type" to "application/json"
                )

                val response = when (type) {
                    "Chimoney" -> {
                        val req = ChimoneyPayoutRequest(
                            chimoneys = listOf(ChimoneyItem(email = recipient.trim(), valueInUSD = amountUSD)),
                            subAccount = null // Drawing payouts directly from main funded organizer account balance
                        )
                        ChimoneyClient.service.payoutToChimoney(headers, req)
                    }
                    "Momo" -> {
                        val req = MomoPayoutRequest(
                            momos = listOf(
                                MomoItem(
                                    country = country?.trim() ?: "Nigeria",
                                    phoneNumber = recipient.trim(),
                                    phone = recipient.trim(),
                                    phone_number = recipient.trim(),
                                    valueInUSD = amountUSD,
                                    paymentMethod = paymentMethod
                                )
                            ),
                            subAccount = null // Drawing payouts directly from main funded organizer account balance
                        )
                        ChimoneyClient.service.payoutToMomo(headers, req)
                    }
                    "Airtime" -> {
                        val req = AirtimePayoutRequest(
                            airtimes = listOf(
                                AirtimeItem(
                                    country = country?.trim() ?: "Nigeria",
                                    phoneNumber = recipient.trim(),
                                    phone = recipient.trim(),
                                    phone_number = recipient.trim(),
                                    valueInUSD = amountUSD
                                )
                            ),
                            subAccount = null // Drawing payouts directly from main funded organizer account balance
                        )
                        ChimoneyClient.service.payoutToAirtime(headers, req)
                    }
                    else -> throw IllegalArgumentException("Unknown type: $type")
                }

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    if (body.status.equals("success", ignoreCase = true)) {
                        // Insert successful transaction log
                        val txn = PayoutTransaction(
                            type = type,
                            recipient = recipient.trim(),
                            amountUSD = amountUSD,
                            status = "SUCCESS"
                        )
                        repository.insertTransaction(txn)
                        _payoutStatus.value = PayoutStatus.Success("Successfully made $type payout of $$amountUSD to $recipient")
                    } else {
                        val errorMsg = body.error ?: body.message ?: "Failed: API responded with status ${body.status}"
                        // Record failed transaction log
                        val txn = PayoutTransaction(
                            type = type,
                            recipient = recipient.trim(),
                            amountUSD = amountUSD,
                            status = "FAILED",
                            errorDetails = errorMsg
                        )
                        repository.insertTransaction(txn)
                        _payoutStatus.value = PayoutStatus.Error(errorMsg)
                    }
                } else {
                    val errorMsg = response.errorBody()?.string() ?: response.message() ?: "HTTP error ${response.code()}"
                    val txn = PayoutTransaction(
                        type = type,
                        recipient = recipient.trim(),
                        amountUSD = amountUSD,
                        status = "FAILED",
                        errorDetails = errorMsg
                    )
                    repository.insertTransaction(txn)
                    _payoutStatus.value = PayoutStatus.Error(errorMsg)
                }
            } catch (e: Exception) {
                val errorMsg = e.localizedMessage ?: e.message ?: "Unknown local processing error"
                val txn = PayoutTransaction(
                    type = type,
                    recipient = recipient.trim(),
                    amountUSD = amountUSD,
                    status = "FAILED",
                    errorDetails = errorMsg
                )
                repository.insertTransaction(txn)
                _payoutStatus.value = PayoutStatus.Error(errorMsg)
            }
        }
    }

    fun insertGoal(name: String, cost: Double) {
        viewModelScope.launch {
            repository.insertGoal(ShoppingGoal(name = name, costUSD = cost))
        }
    }

    fun purchaseGoal(goal: ShoppingGoal, recipient: String, country: String, paymentMethod: String) {
        if (goal.costUSD > availableBalance.value) {
            _payoutStatus.value = PayoutStatus.Error("Insufficient balance to buy ${goal.name}")
            return
        }

        _payoutStatus.value = PayoutStatus.Loading
        viewModelScope.launch {
            if (_isSimulationMode.value) {
                delay(1200)
                val finalType = if (_payoutEngine.value == "DirectMomo") "Direct MTN MoMo" else "Momo"
                val txn = PayoutTransaction(
                    type = finalType,
                    recipient = recipient.trim(),
                    amountUSD = goal.costUSD,
                    status = "SUCCESS"
                )
                repository.insertTransaction(txn)
                repository.updateGoal(goal.copy(isPurchased = true))
                _payoutStatus.value = PayoutStatus.Success("Successfully bought '${goal.name}'! Simulated $finalType payout of $${goal.costUSD} made to $recipient")
                return@launch
            }

            if (_payoutEngine.value == "DirectMomo") {
                try {
                    val basicAuth = "Basic " + android.util.Base64.encodeToString(
                        "${_momoApiUser.value.trim()}:${_momoApiKey.value.trim()}".toByteArray(),
                        android.util.Base64.NO_WRAP
                    )
                    
                    val tokenResponse = MtnMomoClient.getService(_momoTargetEnv.value).getDisbursementToken(
                        subscriptionKey = _momoSubscriptionKey.value.trim(),
                        basicAuth = basicAuth
                    )

                    if (tokenResponse.isSuccessful && tokenResponse.body() != null) {
                        val accessToken = tokenResponse.body()!!.accessToken
                        val mtnHeaders = mapOf(
                            "Authorization" to "Bearer $accessToken",
                            "X-Reference-Id" to java.util.UUID.randomUUID().toString(),
                            "X-Target-Environment" to _momoTargetEnv.value.trim(),
                            "Ocp-Apim-Subscription-Key" to _momoSubscriptionKey.value.trim(),
                            "Content-Type" to "application/json"
                        )

                        val amountRWF = (goal.costUSD * 1310.0).toInt().toString()

                        val transferReq = MtnMomoTransferRequest(
                            amount = amountRWF,
                            currency = "RWF",
                            externalId = (System.currentTimeMillis() % 10000000).toString(),
                            payee = MtnMomoParty(partyId = recipient.trim())
                        )

                        val payoutResp = MtnMomoClient.getService(_momoTargetEnv.value).transfer(mtnHeaders, transferReq)
                        if (payoutResp.isSuccessful || payoutResp.code() == 201 || payoutResp.code() == 202) {
                            val txn = PayoutTransaction(
                                type = "Direct MTN MoMo",
                                recipient = recipient.trim(),
                                amountUSD = goal.costUSD,
                                status = "SUCCESS"
                            )
                            repository.insertTransaction(txn)
                            repository.updateGoal(goal.copy(isPurchased = true))
                            _payoutStatus.value = PayoutStatus.Success("Direct MTN MoMo API: Successfully purchased '${goal.name}' with RWF $amountRWF sent to $recipient!")
                        } else {
                            val errBody = payoutResp.errorBody()?.string() ?: "HTTP error ${payoutResp.code()}"
                            val txn = PayoutTransaction(
                                type = "Direct MTN MoMo",
                                recipient = recipient.trim(),
                                amountUSD = goal.costUSD,
                                status = "FAILED",
                                errorDetails = errBody
                            )
                            repository.insertTransaction(txn)
                            _payoutStatus.value = PayoutStatus.Error("MTN MoMo transfer failed: $errBody")
                        }
                    } else {
                        val errBody = tokenResponse.errorBody()?.string() ?: "HTTP error ${tokenResponse.code()}"
                        val txn = PayoutTransaction(
                            type = "Direct MTN MoMo",
                            recipient = recipient.trim(),
                            amountUSD = goal.costUSD,
                            status = "FAILED",
                            errorDetails = "Token generation failed: $errBody"
                        )
                        repository.insertTransaction(txn)
                        _payoutStatus.value = PayoutStatus.Error("MTN MoMo token generation failed: $errBody")
                    }
                } catch (e: Exception) {
                    val errorMsg = e.localizedMessage ?: e.message ?: "MTN MoMo network processing error"
                    val txn = PayoutTransaction(
                        type = "Direct MTN MoMo",
                        recipient = recipient.trim(),
                        amountUSD = goal.costUSD,
                        status = "FAILED",
                        errorDetails = errorMsg
                    )
                    repository.insertTransaction(txn)
                    _payoutStatus.value = PayoutStatus.Error(errorMsg)
                }
                return@launch
            }

            try {
                val headers = mapOf(
                    "X-API-KEY" to _apiKey.value.trim(),
                    "X-USER-ID" to _apiUserId.value.trim(),
                    "X-API-USER-ID" to _apiUserId.value.trim(),
                    "Content-Type" to "application/json"
                )

                val req = MomoPayoutRequest(
                    momos = listOf(
                        MomoItem(
                            country = country.trim(),
                            phoneNumber = recipient.trim(),
                            phone = recipient.trim(),
                            phone_number = recipient.trim(),
                            valueInUSD = goal.costUSD,
                            paymentMethod = paymentMethod
                        )
                    ),
                    subAccount = null
                )
                val response = ChimoneyClient.service.payoutToMomo(headers, req)

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    if (body.status.equals("success", ignoreCase = true)) {
                        val txn = PayoutTransaction(
                            type = "Momo",
                            recipient = recipient.trim(),
                            amountUSD = goal.costUSD,
                            status = "SUCCESS"
                        )
                        repository.insertTransaction(txn)
                        repository.updateGoal(goal.copy(isPurchased = true))
                        _payoutStatus.value = PayoutStatus.Success("Successfully bought '${goal.name}'! Real MoMo payout of $${goal.costUSD} made to $recipient")
                    } else {
                        val errorMsg = body.error ?: body.message ?: "Failed: API responded with status ${body.status}"
                        val txn = PayoutTransaction(
                            type = "Momo",
                            recipient = recipient.trim(),
                            amountUSD = goal.costUSD,
                            status = "FAILED",
                            errorDetails = errorMsg
                        )
                        repository.insertTransaction(txn)
                        _payoutStatus.value = PayoutStatus.Error(errorMsg)
                    }
                } else {
                    val errorMsg = response.errorBody()?.string() ?: response.message() ?: "HTTP error ${response.code()}"
                    val txn = PayoutTransaction(
                        type = "Momo",
                        recipient = recipient.trim(),
                        amountUSD = goal.costUSD,
                        status = "FAILED",
                        errorDetails = errorMsg
                    )
                    repository.insertTransaction(txn)
                    _payoutStatus.value = PayoutStatus.Error("Error: $errorMsg")
                }
            } catch (e: Exception) {
                val txn = PayoutTransaction(
                    type = "Momo",
                    recipient = recipient.trim(),
                    amountUSD = goal.costUSD,
                    status = "FAILED",
                    errorDetails = e.localizedMessage
                )
                repository.insertTransaction(txn)
                _payoutStatus.value = PayoutStatus.Error("Network failure: ${e.localizedMessage}")
            }
        }
    }

    fun deleteGoal(goalId: Int) {
        viewModelScope.launch {
            repository.deleteGoalById(goalId)
        }
    }

    fun clearAllGoals() {
        viewModelScope.launch {
            repository.clearAllGoals()
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}

class MainViewModelFactory(private val repository: FocusSessionRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
