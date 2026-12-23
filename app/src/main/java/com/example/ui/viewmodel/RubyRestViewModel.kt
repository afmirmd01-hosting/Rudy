package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminRequestItem
import com.example.data.AppResult
import com.example.data.DepositRecord
import com.example.data.Profile
import com.example.data.ReferralMember
import com.example.data.SessionStore
import com.example.data.SupabaseClient
import com.example.data.SupabaseConfig
import com.example.data.UserSession
import com.example.data.VipPlan
import com.example.data.VipPurchaseRecord
import com.example.data.WithdrawalRecord
import com.example.data.formatPkrCompact
import com.example.data.makeRefCode
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppDestination {
    HOME, DEPOSIT, WITHDRAW, REFERRALS, HISTORY, PROFILE, ADMIN
}

enum class AuthMode { LOGIN, SIGNUP }

data class AdminQueueState(
    val isCheckingAccess: Boolean = false,
    val hasAccess: Boolean? = null,
    val isLoading: Boolean = false,
    val isProcessingId: String? = null,
    val deposits: List<AdminRequestItem> = emptyList(),
    val withdrawals: List<AdminRequestItem> = emptyList(),
    val vipPurchases: List<AdminRequestItem> = emptyList(),
    val depositsError: String? = null,
    val withdrawalsError: String? = null,
    val vipError: String? = null,
    val previewImageUrl: String? = null,
    val isLoadingPreview: Boolean = false
)

data class RubyUiState(
    val isInitializing: Boolean = true,
    val session: UserSession? = null,
    val authMode: AuthMode = AuthMode.LOGIN,
    val isAuthBusy: Boolean = false,
    val authError: String? = null,
    val currentDestination: AppDestination = AppDestination.HOME,
    val profile: Profile? = null,
    val isLoadingProfile: Boolean = false,
    val profileError: String? = null,
    val isSavingProfile: Boolean = false,
    val deposits: List<DepositRecord> = emptyList(),
    val withdrawals: List<WithdrawalRecord> = emptyList(),
    val vipPurchases: List<VipPurchaseRecord> = emptyList(),
    val isLoadingHistory: Boolean = false,
    val depositsHistoryError: String? = null,
    val withdrawalsHistoryError: String? = null,
    val vipHistoryError: String? = null,
    val referrals: List<ReferralMember> = emptyList(),
    val isLoadingReferrals: Boolean = false,
    val referralsError: String? = null,
    val isClaimingDaily: Boolean = false,
    val dailyClaimMessage: String? = null,
    val dailyClaimIsError: Boolean = false,
    val lastDailyClaimAtMs: Long = 0L,
    val prefilledDepositAmount: String? = null,
    val isSubmittingDeposit: Boolean = false,
    val depositError: String? = null,
    val depositSuccessMessage: String? = null,
    val isSubmittingWithdrawal: Boolean = false,
    val withdrawalError: String? = null,
    val withdrawalSuccessMessage: String? = null,
    val isSubmittingVipLevel: Int? = null,
    val adminState: AdminQueueState = AdminQueueState()
) {
    val isAdminEmailAllowed: Boolean
        get() = SupabaseConfig.isAdminEmail(session?.email)
}

class RubyRestViewModel(application: Application) : AndroidViewModel(application) {
    private val sessionStore = SessionStore(application.applicationContext)
    private val client = SupabaseClient(application.applicationContext, sessionStore)

    private val _uiState = MutableStateFlow(RubyUiState())
    val uiState: StateFlow<RubyUiState> = _uiState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            val restored = client.restoreSession()
            if (restored != null) {
                val lastClaimMs = sessionStore.loadLastDailyClaimMs(restored.userId)
                _uiState.update {
                    it.copy(
                        isInitializing = false,
                        session = restored,
                        lastDailyClaimAtMs = lastClaimMs
                    )
                }
                refreshDashboard()
            } else {
                _uiState.update { it.copy(isInitializing = false, session = null, lastDailyClaimAtMs = 0L) }
            }
        }
    }

    private fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    fun setAuthMode(mode: AuthMode) {
        _uiState.update { it.copy(authMode = mode, authError = null) }
    }

    fun clearPrefilledDepositAmount() {
        _uiState.update { it.copy(prefilledDepositAmount = null) }
    }

    fun openDepositWithAmount(amount: Long) {
        val cleanAmount = if (amount > 0L) amount.toString() else ""
        _uiState.update {
            it.copy(
                currentDestination = AppDestination.DEPOSIT,
                prefilledDepositAmount = cleanAmount.ifBlank { null },
                depositError = null,
                depositSuccessMessage = null
            )
        }
    }

    fun navigateTo(destination: AppDestination) {
        if (destination == AppDestination.ADMIN && !_uiState.value.isAdminEmailAllowed) {
            emitToast("Admin panel is only available for authorized admin account.")
            return
        }
        _uiState.update { it.copy(currentDestination = destination) }
        when (destination) {
            AppDestination.HISTORY -> refreshHistory()
            AppDestination.REFERRALS -> refreshReferrals()
            AppDestination.ADMIN -> loadAdminPanel()
            AppDestination.HOME -> {
                if (_uiState.value.profile == null) refreshProfile()
            }
            AppDestination.DEPOSIT -> _uiState.update { it.copy(depositError = null, depositSuccessMessage = null) }
            AppDestination.WITHDRAW -> _uiState.update { it.copy(withdrawalError = null, withdrawalSuccessMessage = null) }
            AppDestination.PROFILE -> Unit
        }
    }

    fun navigateBack(): Boolean {
        return when (_uiState.value.currentDestination) {
            AppDestination.ADMIN -> {
                _uiState.update { it.copy(currentDestination = AppDestination.PROFILE) }
                true
            }
            AppDestination.HOME -> false
            else -> {
                _uiState.update { it.copy(currentDestination = AppDestination.HOME) }
                true
            }
        }
    }

    fun login(email: String, password: String) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            _uiState.update { it.copy(authError = "Enter a valid email address.") }
            return
        }
        if (password.length < 6) {
            _uiState.update { it.copy(authError = "Password must be at least 6 characters.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null) }
            when (val res = client.signIn(cleanEmail, password)) {
                is AppResult.Success -> {
                    val lastClaimMs = sessionStore.loadLastDailyClaimMs(res.data.userId)
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            session = res.data,
                            currentDestination = AppDestination.HOME,
                            authError = null,
                            lastDailyClaimAtMs = lastClaimMs
                        )
                    }
                    emitToast("Welcome back!")
                    refreshDashboard()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isAuthBusy = false, authError = res.message) }
                }
            }
        }
    }

    fun register(email: String, password: String, fullName: String, refCode: String) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            _uiState.update { it.copy(authError = "Enter a valid email address.") }
            return
        }
        if (password.length < 6) {
            _uiState.update { it.copy(authError = "Password must be at least 6 characters.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null) }
            when (val res = client.signUp(cleanEmail, password, fullName, refCode.ifBlank { null })) {
                is AppResult.Success -> {
                    if (res.data.session != null) {
                        val lastClaimMs = sessionStore.loadLastDailyClaimMs(res.data.session.userId)
                        _uiState.update {
                            it.copy(
                                isAuthBusy = false,
                                session = res.data.session,
                                currentDestination = AppDestination.HOME,
                                authError = null,
                                lastDailyClaimAtMs = lastClaimMs
                            )
                        }
                        emitToast("Account created successfully!")
                        refreshDashboard()
                    } else {
                        _uiState.update {
                            it.copy(
                                isAuthBusy = false,
                                authMode = AuthMode.LOGIN,
                                authError = null
                            )
                        }
                        emitToast("Account created! Check your email inbox to confirm before logging in.")
                    }
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isAuthBusy = false, authError = res.message) }
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            client.signOut()
            _uiState.value = RubyUiState(isInitializing = false, session = null)
            emitToast("Signed out safely.")
        }
    }

    fun refreshDashboard() {
        viewModelScope.launch {
            refreshProfileInternal()
            refreshHistoryInternal()
        }
    }

    fun refreshProfile() {
        viewModelScope.launch { refreshProfileInternal() }
    }

    private suspend fun refreshProfileInternal() {
        _uiState.update { it.copy(isLoadingProfile = true, profileError = null) }
        when (val res = client.loadOrCreateProfile()) {
            is AppResult.Success -> {
                _uiState.update {
                    it.copy(
                        isLoadingProfile = false,
                        profile = res.data,
                        profileError = null
                    )
                }
            }
            is AppResult.Error -> {
                _uiState.update {
                    it.copy(
                        isLoadingProfile = false,
                        profileError = res.message
                    )
                }
            }
        }
    }

    fun saveProfile(
        fullName: String,
        phone: String,
        accountName: String,
        accountNumber: String
    ) {
        val trimmed = fullName.trim()
        if (trimmed.isBlank()) {
            emitToast("Full name cannot be empty.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingProfile = true) }
            when (val res = client.updateProfile(trimmed, phone, accountName, accountNumber)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSavingProfile = false, profile = res.data) }
                    emitToast("Profile & payout details saved.")
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSavingProfile = false) }
                    emitToast("Could not save profile: ${res.message}")
                }
            }
        }
    }

    fun refreshHistory() {
        viewModelScope.launch { refreshHistoryInternal() }
    }

    private suspend fun refreshHistoryInternal() {
        _uiState.update {
            it.copy(
                isLoadingHistory = true,
                depositsHistoryError = null,
                withdrawalsHistoryError = null,
                vipHistoryError = null
            )
        }
        coroutineScope {
            val depsDeferred = async { client.fetchDeposits() }
            val withsDeferred = async { client.fetchWithdrawals() }
            val vipDeferred = async { client.fetchVipPurchases() }

            val deps = depsDeferred.await()
            val withs = withsDeferred.await()
            val vips = vipDeferred.await()

            _uiState.update { state ->
                state.copy(
                    isLoadingHistory = false,
                    deposits = if (deps is AppResult.Success) deps.data else state.deposits,
                    depositsHistoryError = if (deps is AppResult.Error) deps.message else null,
                    withdrawals = if (withs is AppResult.Success) withs.data else state.withdrawals,
                    withdrawalsHistoryError = if (withs is AppResult.Error) withs.message else null,
                    vipPurchases = if (vips is AppResult.Success) vips.data else state.vipPurchases,
                    vipHistoryError = if (vips is AppResult.Error) vips.message else null
                )
            }
        }
    }

    fun refreshReferrals() {
        val session = _uiState.value.session ?: return
        val code = _uiState.value.profile?.effectiveRefCode ?: makeRefCode(session.userId)
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingReferrals = true, referralsError = null) }
            when (val res = client.fetchReferrals(code)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(isLoadingReferrals = false, referrals = res.data, referralsError = null)
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(isLoadingReferrals = false, referralsError = res.message)
                    }
                }
            }
        }
    }

    fun claimDailyProfit() {
        if (_uiState.value.isClaimingDaily) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(isClaimingDaily = true, dailyClaimMessage = null, dailyClaimIsError = false)
            }
            when (val res = client.claimDailyProfit()) {
                is AppResult.Success -> {
                    val outcome = res.data
                    var updatedClaimMs = _uiState.value.lastDailyClaimAtMs
                    if (outcome.amount > 0.0) {
                        val now = System.currentTimeMillis()
                        val uid = _uiState.value.session?.userId.orEmpty()
                        sessionStore.saveLastDailyClaimMs(uid, now)
                        updatedClaimMs = now
                        refreshProfileInternal()
                        refreshHistoryInternal()
                    }
                    _uiState.update {
                        it.copy(
                            isClaimingDaily = false,
                            dailyClaimMessage = outcome.message,
                            dailyClaimIsError = false,
                            lastDailyClaimAtMs = updatedClaimMs
                        )
                    }
                    emitToast(
                        if (outcome.amount > 0.0) "Daily claim successful! Next claim in 24 hours."
                        else "No daily claim available yet."
                    )
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isClaimingDaily = false,
                            dailyClaimMessage = res.message,
                            dailyClaimIsError = true
                        )
                    }
                    emitToast("Claim error: ${res.message}")
                }
            }
        }
    }

    fun submitDeposit(
        amountText: String,
        paymentMethod: String,
        tid: String,
        proofUri: Uri?,
        onSuccess: () -> Unit
    ) {
        val amount = amountText.trim().toDoubleOrNull()
        if (amount == null || !amount.isFinite() || amount <= 0.0) {
            _uiState.update { it.copy(depositError = "Enter a valid deposit amount in PKR.") }
            return
        }
        if (paymentMethod.isBlank()) {
            _uiState.update { it.copy(depositError = "Select a payment method.") }
            return
        }
        if (tid.trim().length < 4) {
            _uiState.update { it.copy(depositError = "Enter a valid Transaction ID (TID).") }
            return
        }
        if (proofUri == null) {
            _uiState.update { it.copy(depositError = "Please attach a payment receipt screenshot (JPG, PNG, or WebP).") }
            return
        }
        if (_uiState.value.isSubmittingDeposit) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(isSubmittingDeposit = true, depositError = null, depositSuccessMessage = null)
            }
            when (val res = client.submitDeposit(amount, paymentMethod, tid, proofUri)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingDeposit = false,
                            depositError = null,
                            depositSuccessMessage = "Deposit of ${formatPkrCompact(amount)} submitted! Balance will update once approved."
                        )
                    }
                    emitToast("Deposit submitted. Waiting for approval.")
                    onSuccess()
                    refreshHistoryInternal()
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(isSubmittingDeposit = false, depositError = res.message)
                    }
                }
            }
        }
    }

    fun submitWithdrawal(
        amountText: String,
        paymentMethod: String,
        accountName: String,
        accountNumber: String,
        onSuccess: () -> Unit
    ) {
        val amount = amountText.trim().toDoubleOrNull()
        if (amount == null || !amount.isFinite() || amount <= 0.0) {
            _uiState.update { it.copy(withdrawalError = "Enter a valid withdrawal amount in PKR.") }
            return
        }
        val balance = _uiState.value.profile?.balance ?: 0.0
        if (amount > balance) {
            _uiState.update {
                it.copy(withdrawalError = "Requested amount exceeds your displayed balance. The server also verifies your balance.")
            }
            return
        }
        if (paymentMethod.isBlank()) {
            _uiState.update { it.copy(withdrawalError = "Select a payment method.") }
            return
        }
        if (accountName.trim().length < 2) {
            _uiState.update { it.copy(withdrawalError = "Enter the account holder name.") }
            return
        }
        if (accountNumber.trim().length < 6) {
            _uiState.update { it.copy(withdrawalError = "Enter a valid account or wallet number.") }
            return
        }
        if (_uiState.value.isSubmittingWithdrawal) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(isSubmittingWithdrawal = true, withdrawalError = null, withdrawalSuccessMessage = null)
            }
            when (val res = client.submitWithdrawal(amount, paymentMethod, accountName, accountNumber)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingWithdrawal = false,
                            withdrawalError = null,
                            withdrawalSuccessMessage = "Withdrawal request submitted! It is pending server-side review."
                        )
                    }
                    emitToast("Withdrawal request submitted.")
                    onSuccess()
                    refreshHistoryInternal()
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(isSubmittingWithdrawal = false, withdrawalError = res.message)
                    }
                }
            }
        }
    }

    fun requestVipPlan(plan: VipPlan) {
        if (_uiState.value.isSubmittingVipLevel != null) return
        val currentBalance = _uiState.value.profile?.balance ?: 0.0
        if (currentBalance + 0.001 < plan.price) {
            val shortfall = kotlin.math.ceil(plan.price - currentBalance).toLong().coerceAtLeast(1L)
            emitToast("Insufficient balance. Deposit Rs $shortfall more to buy ${plan.name}.")
            openDepositWithAmount(shortfall)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingVipLevel = plan.level) }
            when (val res = client.submitVipPurchase(plan)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmittingVipLevel = null) }
                    emitToast(res.data)
                    refreshProfileInternal()
                    refreshHistoryInternal()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmittingVipLevel = null) }
                    emitToast(res.message)
                }
            }
        }
    }

    fun loadAdminPanel() {
        if (!_uiState.value.isAdminEmailAllowed) {
            _uiState.update {
                it.copy(
                    adminState = AdminQueueState(
                        isCheckingAccess = false,
                        hasAccess = false,
                        isLoading = false
                    )
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    adminState = it.adminState.copy(
                        isCheckingAccess = true,
                        isLoading = true,
                        depositsError = null,
                        withdrawalsError = null,
                        vipError = null
                    )
                )
            }
            val accessRes = client.checkIsAdmin()
            val hasAccess = accessRes is AppResult.Success && accessRes.data
            if (!hasAccess) {
                _uiState.update {
                    it.copy(
                        adminState = AdminQueueState(
                            isCheckingAccess = false,
                            hasAccess = false,
                            isLoading = false
                        )
                    )
                }
                return@launch
            }

            coroutineScope {
                val depDef = async { client.fetchPendingAdminQueue("deposits") }
                val withDef = async { client.fetchPendingAdminQueue("withdrawals") }
                val vipDef = async { client.fetchPendingAdminQueue("vip_purchases") }

                val depRes = depDef.await()
                val withRes = withDef.await()
                val vipRes = vipDef.await()

                _uiState.update { state ->
                    state.copy(
                        adminState = state.adminState.copy(
                            isCheckingAccess = false,
                            hasAccess = true,
                            isLoading = false,
                            deposits = if (depRes is AppResult.Success) depRes.data else emptyList(),
                            withdrawals = if (withRes is AppResult.Success) withRes.data else emptyList(),
                            vipPurchases = if (vipRes is AppResult.Success) vipRes.data else emptyList(),
                            depositsError = if (depRes is AppResult.Error) depRes.message else null,
                            withdrawalsError = if (withRes is AppResult.Error) withRes.message else null,
                            vipError = if (vipRes is AppResult.Error) vipRes.message else null
                        )
                    )
                }
            }
        }
    }

    fun reviewAdminRequest(item: AdminRequestItem, decision: String) {
        if (!_uiState.value.isAdminEmailAllowed) {
            emitToast("Admin access is restricted.")
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(adminState = it.adminState.copy(isProcessingId = item.id))
            }
            when (val res = client.reviewAdminRequest(item.table, item.id, decision)) {
                is AppResult.Success -> {
                    val past = if (decision == "approve") "approved" else "rejected"
                    emitToast("Request $past successfully.")
                    _uiState.update {
                        it.copy(adminState = it.adminState.copy(isProcessingId = null))
                    }
                    loadAdminPanel()
                    refreshProfileInternal()
                    refreshHistoryInternal()
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(adminState = it.adminState.copy(isProcessingId = null))
                    }
                    emitToast("Action failed: ${res.message}")
                }
            }
        }
    }

    fun openProofPreview(path: String) {
        if (path.isBlank()) {
            emitToast("No receipt image attached.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(adminState = it.adminState.copy(isLoadingPreview = true)) }
            when (val res = client.createSignedProofUrl(path)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            adminState = it.adminState.copy(
                                isLoadingPreview = false,
                                previewImageUrl = res.data
                            )
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(adminState = it.adminState.copy(isLoadingPreview = false))
                    }
                    emitToast("Could not open receipt: ${res.message}")
                }
            }
        }
    }

    fun dismissProofPreview() {
        _uiState.update { it.copy(adminState = it.adminState.copy(previewImageUrl = null)) }
    }
}
