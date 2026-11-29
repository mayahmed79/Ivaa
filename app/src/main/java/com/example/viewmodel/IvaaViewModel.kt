package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SessionStage {
    data object Loading : SessionStage
    data object NeedsOnboarding : SessionStage
    data class PendingApproval(val profile: UserProfile) : SessionStage
    data class Rejected(val profile: UserProfile) : SessionStage
    data class Active(val profile: UserProfile, val role: UserRole) : SessionStage
    data class Error(val message: String) : SessionStage
}

@OptIn(ExperimentalCoroutinesApi::class)
class IvaaViewModel(
    val repo: IvaaRepository,
    val financeRepo: IvaaFinanceRepository,
    val currentUserId: String
) : ViewModel() {

    private val _busy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repo.ensureLocalSessionProfile()
            IvaaNotificationDispatcher.ensureAdminAccountsSeeded(repo.dao)
        }
    }

    val sessionStage: StateFlow<SessionStage> = repo.observeUserProfile(currentUserId)
        .map { profile ->
            if (profile == null) {
                SessionStage.Loading
            } else {
                val role = safeRole(profile.role)
                val approval = safeApproval(profile.approvalStatus)
                when {
                    role == UserRole.ADMIN -> SessionStage.Active(profile, UserRole.ADMIN)
                    approval == ApprovalStatus.PENDING -> SessionStage.PendingApproval(profile)
                    approval == ApprovalStatus.REJECTED -> SessionStage.Rejected(profile)
                    else -> SessionStage.Active(profile, role)
                }
            }
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Profile observation error", error)
            emit(SessionStage.Error(error.localizedMessage ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SessionStage.Loading)

    private val activeRoleFlow: Flow<UserRole?> = sessionStage.map { stage ->
        (stage as? SessionStage.Active)?.role
    }

    private fun <T> Flow<List<T>>.toRoleSafeState(): StateFlow<List<T>> =
        this.catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Stream error", error)
            _errorMessage.value = error.localizedMessage ?: "Storage error"
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val companySettings: StateFlow<CompanySettings> = financeRepo.observeCompanySettings()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(CompanySettings())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CompanySettings())

    val customers: StateFlow<List<Customer>> = activeRoleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN -> repo.observeAllCustomers()
            UserRole.CUSTOMER -> repo.observeOwnCustomer(currentUserId)
            else -> flowOf(emptyList())
        }
    }.toRoleSafeState()

    val staffMembers: StateFlow<List<StaffMember>> = activeRoleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN -> repo.observeAllStaff()
            UserRole.STAFF -> repo.observeOwnStaff(currentUserId)
            else -> flowOf(emptyList())
        }
    }.toRoleSafeState()

    val staffApplications: StateFlow<List<StaffApplication>> = activeRoleFlow.flatMapLatest { role ->
        if (role == UserRole.ADMIN) repo.observeAllStaffApplications() else flowOf(emptyList())
    }.toRoleSafeState()

    val enquiries: StateFlow<List<Enquiry>> = activeRoleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN -> repo.observeAllEnquiries()
            UserRole.CUSTOMER -> repo.observeCustomerEnquiries(currentUserId)
            else -> flowOf(emptyList())
        }
    }.toRoleSafeState()

    val projects: StateFlow<List<Project>> = activeRoleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN -> repo.observeAllProjects()
            UserRole.STAFF -> repo.observeStaffProjects(currentUserId)
            UserRole.CUSTOMER -> repo.observeCustomerProjects(currentUserId)
            null -> flowOf(emptyList())
        }
    }.toRoleSafeState()

    val milestones: StateFlow<List<Milestone>> = activeRoleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN -> repo.observeAllMilestones()
            UserRole.STAFF -> repo.observeStaffMilestones(currentUserId)
            UserRole.CUSTOMER -> repo.observeCustomerMilestones(currentUserId)
            null -> flowOf(emptyList())
        }
    }.toRoleSafeState()

    val projectUpdates: StateFlow<List<ProjectUpdate>> = activeRoleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN -> repo.observeAllProjectUpdates()
            UserRole.STAFF -> repo.observeStaffProjectUpdates(currentUserId)
            UserRole.CUSTOMER -> repo.observeCustomerProjectUpdates(currentUserId)
            null -> flowOf(emptyList())
        }
    }.toRoleSafeState()

    val tasks: StateFlow<List<ProjectTask>> = activeRoleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN -> repo.observeAllTasks()
            UserRole.STAFF -> repo.observeStaffTasks(currentUserId)
            else -> flowOf(emptyList())
        }
    }.toRoleSafeState()

    val attendanceRecords: StateFlow<List<AttendanceRecord>> = activeRoleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN -> repo.observeAllAttendance()
            UserRole.STAFF -> repo.observeOwnAttendance(currentUserId)
            else -> flowOf(emptyList())
        }
    }.toRoleSafeState()

    val leaveRequests: StateFlow<List<LeaveRequest>> = activeRoleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN -> repo.observeAllLeaveRequests()
            UserRole.STAFF -> repo.observeOwnLeaveRequests(currentUserId)
            else -> flowOf(emptyList())
        }
    }.toRoleSafeState()

    val quotations: StateFlow<List<Quotation>> = activeRoleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN -> financeRepo.observeAllQuotations()
            UserRole.CUSTOMER -> financeRepo.observeCustomerQuotations(currentUserId)
            else -> flowOf(emptyList())
        }
    }.toRoleSafeState()

    val invoices: StateFlow<List<Invoice>> = activeRoleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN -> financeRepo.observeAllInvoices()
            UserRole.CUSTOMER -> financeRepo.observeCustomerInvoices(currentUserId)
            else -> flowOf(emptyList())
        }
    }.toRoleSafeState()

    val payments: StateFlow<List<Payment>> = activeRoleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN -> financeRepo.observeAllPayments()
            UserRole.CUSTOMER -> financeRepo.observeCustomerPayments(currentUserId)
            else -> flowOf(emptyList())
        }
    }.toRoleSafeState()

    val expenses: StateFlow<List<Expense>> = activeRoleFlow.flatMapLatest { role ->
        if (role == UserRole.ADMIN) financeRepo.observeAllExpenses() else flowOf(emptyList())
    }.toRoleSafeState()

    val vendors: StateFlow<List<Vendor>> = activeRoleFlow.flatMapLatest { role ->
        if (role == UserRole.ADMIN) financeRepo.observeAllVendors() else flowOf(emptyList())
    }.toRoleSafeState()

    val consultations: StateFlow<List<ConsultationBooking>> = activeRoleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN -> financeRepo.observeAllConsultations()
            UserRole.CUSTOMER -> financeRepo.observeCustomerConsultations(currentUserId)
            else -> flowOf(emptyList())
        }
    }.toRoleSafeState()

    val confirmedSlots: StateFlow<List<ConfirmedSlot>> = activeRoleFlow.flatMapLatest { role ->
        if (role == UserRole.ADMIN || role == UserRole.CUSTOMER) financeRepo.observeConfirmedSlots()
        else flowOf(emptyList())
    }.toRoleSafeState()

    val notifications: StateFlow<List<AppNotification>> = activeRoleFlow.flatMapLatest { role ->
        if (role != null) financeRepo.observeOwnNotifications(currentUserId) else flowOf(emptyList())
    }.toRoleSafeState()

    val customerActivities: StateFlow<List<CustomerActivityEvent>> = activeRoleFlow.flatMapLatest { role ->
        if (role == UserRole.ADMIN) repo.observeCustomerActivities() else flowOf(emptyList())
    }.toRoleSafeState()

    val realEstateProperties: StateFlow<List<RealEstateProperty>> = activeRoleFlow.flatMapLatest { role ->
        if (role != null) repo.observeAllRealEstateProperties() else flowOf(emptyList())
    }.toRoleSafeState()

    val adminAccounts: StateFlow<List<AdminAccountRecord>> = activeRoleFlow.flatMapLatest { role ->
        if (role == UserRole.ADMIN) repo.observeAdminAccounts() else flowOf(emptyList())
    }.toRoleSafeState()

    val adminDevices: StateFlow<List<AdminDeviceRegistration>> = activeRoleFlow.flatMapLatest { role ->
        if (role == UserRole.ADMIN) repo.observeAdminDevices() else flowOf(emptyList())
    }.toRoleSafeState()

    val emailQueue: StateFlow<List<EmailNotificationRecord>> = activeRoleFlow.flatMapLatest { role ->
        if (role == UserRole.ADMIN) repo.observeEmailQueue() else flowOf(emptyList())
    }.toRoleSafeState()

    val cloudSyncState: StateFlow<CloudSyncState> = IvaaCloudSyncEngine.syncState

    fun clearBanner() { _bannerMessage.value = null }
    fun clearError() { _errorMessage.value = null }

    fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            _errorMessage.value = null
            try {
                val res = block()
                if (res.isSuccess) {
                    _bannerMessage.value = successMessage
                } else {
                    _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Action failed"
                }
            } finally {
                _busy.value = false
            }
        }
    }

    private companion object {
        const val TAG = "IvaaViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
