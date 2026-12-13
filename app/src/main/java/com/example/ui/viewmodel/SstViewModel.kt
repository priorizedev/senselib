package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.Collaborator
import com.example.data.Company
import com.example.data.Occurrence
import com.example.data.Training
import com.example.data.CollaboratorTraining
import com.example.data.Sector
import com.example.data.Role
import com.example.data.SstNorm
import com.example.data.SstRepository
import com.example.data.Epi
import com.example.data.EpiDelivery
import com.example.data.Aso
import com.example.data.Inspection
import com.example.data.ActionPlan
import com.example.data.Instructor
import com.example.data.supabase.AuthPreferences
import com.example.data.supabase.SupabaseAuthManager
import com.example.data.supabase.SupabaseSyncManager
import com.example.data.supabase.SyncLog
import com.example.data.supabase.SyncStatus
import com.example.data.supabase.UserSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SstViewModel(
    private val repository: SstRepository,
    val authPreferences: AuthPreferences,
    val authManager: SupabaseAuthManager,
    val syncManager: SupabaseSyncManager
) : ViewModel() {

    val session: StateFlow<UserSession> = authPreferences.sessionFlow

    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    val syncLogs: StateFlow<List<SyncLog>> = syncManager.syncLogs

    // List of all companies
    val companies: StateFlow<List<Company>> = repository.allCompanies
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Currently selected Company ID
    private val _selectedCompanyId = MutableStateFlow<String?>(null)
    val selectedCompanyId: StateFlow<String?> = _selectedCompanyId.asStateFlow()

    // Currently selected Company details
    private val _selectedCompany = MutableStateFlow<Company?>(null)
    val selectedCompany: StateFlow<Company?> = _selectedCompany.asStateFlow()

    init {
        // Run cleanup on app startup to remove duplicate or orphan collaborators, instructors and companies
        viewModelScope.launch {
            runCatching {
                syncManager.cleanupDuplicateCompanies()
                syncManager.cleanupDuplicateCollaborators()
                syncManager.cleanupDuplicateInstructors()
            }
        }

        // Clean local data when logging in as a different user
        viewModelScope.launch {
            runCatching {
                var activeUserId: String = authPreferences.getLastDbOwnerId()
                session.collect { currentSession ->
                    runCatching {
                        if (currentSession.isLoggedIn && currentSession.userId.isNotBlank()) {
                            if (activeUserId.isNotBlank() && activeUserId != currentSession.userId) {
                                repository.clearAllLocalTables()
                                clearSelectedCompany()
                            }
                            authPreferences.setLastDbOwnerId(currentSession.userId)
                            activeUserId = currentSession.userId
                            if (!currentSession.isOfflineMode) {
                                triggerSupabaseSync("Abertura do App / Login")
                            }
                        } else if (!currentSession.isLoggedIn) {
                            if (activeUserId.isNotBlank()) {
                                authPreferences.setLastDbOwnerId("")
                                activeUserId = ""
                            }
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            runCatching {
                companies.collect { list ->
                    if (list.isNotEmpty() && _selectedCompanyId.value == null) {
                        selectCompany(list.first().companyId)
                    }
                }
            }
        }
        // Periodic sync every 15 minutes
        viewModelScope.launch {
            runCatching {
                while (true) {
                    kotlinx.coroutines.delay(15 * 60 * 1000L)
                    val currentSession = authPreferences.sessionFlow.value
                    if (currentSession.isLoggedIn && !currentSession.isOfflineMode) {
                        triggerSupabaseSync("Agendado (15 min)")
                    }
                }
            }
        }
    }

    fun triggerSupabaseSync(triggerSource: String = "Manual") {
        viewModelScope.launch {
            _syncStatus.value = SyncStatus.Syncing
            _syncStatus.value = syncManager.syncAllData(triggerSource)
        }
    }

    fun triggerSyncForHomeReturn() {
        viewModelScope.launch {
            val currentSession = authPreferences.sessionFlow.value
            if (currentSession.isLoggedIn && !currentSession.isOfflineMode && _syncStatus.value !is SyncStatus.Syncing) {
                _syncStatus.value = SyncStatus.Syncing
                _syncStatus.value = syncManager.syncAllData("Voltou para o Início")
            }
        }
    }

    fun syncCollaboratorsOnly(triggerSource: String = "Ação em Colaborador") {
        viewModelScope.launch {
            val currentSession = authPreferences.sessionFlow.value
            if (currentSession.isLoggedIn && !currentSession.isOfflineMode) {
                _syncStatus.value = SyncStatus.Syncing
                _syncStatus.value = syncManager.syncCollaboratorsOnly(triggerSource)
            }
        }
    }

    fun syncCompaniesOnly(triggerSource: String = "Ação em Empresa") {
        viewModelScope.launch {
            val currentSession = authPreferences.sessionFlow.value
            if (currentSession.isLoggedIn && !currentSession.isOfflineMode) {
                _syncStatus.value = SyncStatus.Syncing
                _syncStatus.value = syncManager.syncCompaniesOnly(triggerSource)
            }
        }
    }

    fun syncOccurrencesOnly(triggerSource: String = "Ação em Ocorrência") {
        viewModelScope.launch {
            val currentSession = authPreferences.sessionFlow.value
            if (currentSession.isLoggedIn && !currentSession.isOfflineMode) {
                _syncStatus.value = SyncStatus.Syncing
                _syncStatus.value = syncManager.syncOccurrencesOnly(triggerSource)
            }
        }
    }

    fun syncTrainingsOnly(triggerSource: String = "Ação em Treinamentos") {
        viewModelScope.launch {
            val currentSession = authPreferences.sessionFlow.value
            if (currentSession.isLoggedIn && !currentSession.isOfflineMode) {
                _syncStatus.value = SyncStatus.Syncing
                _syncStatus.value = syncManager.syncTrainingsOnly(triggerSource)
            }
        }
    }

    fun syncEpisOnly(triggerSource: String = "Ação em EPIs") {
        viewModelScope.launch {
            val currentSession = authPreferences.sessionFlow.value
            if (currentSession.isLoggedIn && !currentSession.isOfflineMode) {
                _syncStatus.value = SyncStatus.Syncing
                _syncStatus.value = syncManager.syncEpisOnly(triggerSource)
            }
        }
    }

    fun syncAsosOnly(triggerSource: String = "Ação em ASO") {
        viewModelScope.launch {
            val currentSession = authPreferences.sessionFlow.value
            if (currentSession.isLoggedIn && !currentSession.isOfflineMode) {
                _syncStatus.value = SyncStatus.Syncing
                _syncStatus.value = syncManager.syncAsosOnly(triggerSource)
            }
        }
    }

    fun syncInspectionsOnly(triggerSource: String = "Ação em Inspeção") {
        viewModelScope.launch {
            val currentSession = authPreferences.sessionFlow.value
            if (currentSession.isLoggedIn && !currentSession.isOfflineMode) {
                _syncStatus.value = SyncStatus.Syncing
                _syncStatus.value = syncManager.syncInspectionsOnly(triggerSource)
            }
        }
    }

    fun syncActionPlansOnly(triggerSource: String = "Ação em Plano de Ação") {
        viewModelScope.launch {
            val currentSession = authPreferences.sessionFlow.value
            if (currentSession.isLoggedIn && !currentSession.isOfflineMode) {
                _syncStatus.value = SyncStatus.Syncing
                _syncStatus.value = syncManager.syncActionPlansOnly(triggerSource)
            }
        }
    }

    fun syncSectorsAndRolesOnly(triggerSource: String = "Ação em Setor/Cargo") {
        viewModelScope.launch {
            val currentSession = authPreferences.sessionFlow.value
            if (currentSession.isLoggedIn && !currentSession.isOfflineMode) {
                _syncStatus.value = SyncStatus.Syncing
                _syncStatus.value = syncManager.syncSectorsAndRolesOnly(triggerSource)
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.clearAllLocalTables()
            clearSelectedCompany()
            authPreferences.setLastDbOwnerId("")
            authManager.signOut()
        }
    }

    // Real-time collaborators for selected company
    val collaborators: StateFlow<List<Collaborator>> = _selectedCompanyId
        .flatMapLatest { id ->
            if (id != null) {
                repository.getCollaboratorsForCompany(id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Real-time occurrences for selected company
    val occurrences: StateFlow<List<Occurrence>> = _selectedCompanyId
        .flatMapLatest { id ->
            if (id != null) {
                repository.getOccurrencesForCompany(id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Real-time ASOs for selected company
    val asos: StateFlow<List<Aso>> = _selectedCompanyId
        .flatMapLatest { id ->
            if (id != null) {
                repository.getAsosForCompany(id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Real-time trainings for selected company
    val trainings: StateFlow<List<Training>> = _selectedCompanyId
        .flatMapLatest { id ->
            if (id != null) {
                repository.getTrainingsForCompany(id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Real-time collaborator trainings (presence list) for selected company
    val collaboratorTrainings: StateFlow<List<CollaboratorTraining>> = _selectedCompanyId
        .flatMapLatest { id ->
            if (id != null) {
                repository.getCollaboratorTrainingsForCompany(id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Instructors / Responsáveis (Disponível para todas as empresas)
    val instructors: StateFlow<List<Instructor>> = repository.allInstructors
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Real-time sectors for selected company
    val sectors: StateFlow<List<Sector>> = _selectedCompanyId
        .flatMapLatest { id ->
            if (id != null) {
                repository.getSectorsForCompany(id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Real-time roles for selected company
    val roles: StateFlow<List<Role>> = _selectedCompanyId
        .flatMapLatest { id ->
            if (id != null) {
                repository.getRolesForCompany(id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Real-time norms for selected company
    val norms: StateFlow<List<SstNorm>> = _selectedCompanyId
        .flatMapLatest { id ->
            if (id != null) {
                repository.getNormsForCompany(id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Real-time EPIs for selected company
    val epis: StateFlow<List<Epi>> = _selectedCompanyId
        .flatMapLatest { id ->
            if (id != null) {
                repository.getEpisForCompany(id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Real-time EPI deliveries for selected company
    val epiDeliveries: StateFlow<List<EpiDelivery>> = _selectedCompanyId
        .flatMapLatest { id ->
            if (id != null) {
                repository.getDeliveriesForCompany(id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Real-time Inspections for selected company
    val inspections: StateFlow<List<Inspection>> = _selectedCompanyId
        .flatMapLatest { id ->
            if (id != null) {
                repository.getInspectionsForCompany(id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Real-time Action Plans for selected company
    val actionPlans: StateFlow<List<ActionPlan>> = _selectedCompanyId
        .flatMapLatest { id ->
            if (id != null) {
                repository.getActionPlansForCompany(id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Select active company
    fun selectCompany(companyId: String) {
        _selectedCompanyId.value = companyId
        viewModelScope.launch {
            _selectedCompany.value = repository.getCompanyById(companyId)
        }
    }

    fun clearSelectedCompany() {
        _selectedCompanyId.value = null
        _selectedCompany.value = null
    }

    suspend fun getOrCreateActiveCompanyId(): String {
        val currentId = _selectedCompanyId.value
        if (!currentId.isNullOrBlank()) {
            val existing = repository.getCompanyById(currentId)
            if (existing != null) return currentId
        }
        val allComps = repository.getAllCompaniesList()
        if (allComps.isNotEmpty()) {
            val firstId = allComps.first().companyId
            _selectedCompanyId.value = firstId
            _selectedCompany.value = allComps.first()
            return firstId
        }
        val defaultComp = Company(
            companyId = java.util.UUID.randomUUID().toString(),
            name = "Empresa Principal",
            cnpj = "00.000.000/0001-00",
            address = "Sede Principal",
            sector = "Geral"
        )
        repository.insertCompany(defaultComp)
        _selectedCompanyId.value = defaultComp.companyId
        _selectedCompany.value = defaultComp
        return defaultComp.companyId
    }

    fun toggleCompanyFavorite(company: Company) {
        viewModelScope.launch {
            val updated = company.copy(isFavorite = !company.isFavorite)
            repository.updateCompany(updated)
            if (_selectedCompanyId.value == company.companyId) {
                _selectedCompany.value = updated
            }
        }
    }

    // Company operations
    fun insertCompany(
        name: String,
        cnpj: String,
        address: String,
        sector: String,
        contact: String = "",
        corporateReason: String = "",
        cnaePrimary: String = "",
        cnaeSecondary: String = "",
        riskLevel: String = "",
        contractStatus: String = "Ativo",
        onComplete: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val cleanName = name.trim()
            val cleanCnpj = cnpj.trim()
            if (cleanName.isBlank()) return@launch

            val existingList = repository.getAllCompaniesList()
            val match = existingList.find { c ->
                (cleanCnpj.isNotBlank() && c.cnpj.trim() == cleanCnpj) ||
                c.name.trim().equals(cleanName, ignoreCase = true)
            }

            val finalCompanyId = if (match != null) {
                val updated = match.copy(
                    name = cleanName,
                    cnpj = cleanCnpj,
                    address = address,
                    sector = sector,
                    contact = contact,
                    corporateReason = corporateReason,
                    cnaePrimary = cnaePrimary,
                    cnaeSecondary = cnaeSecondary,
                    riskLevel = riskLevel,
                    contractStatus = contractStatus
                )
                repository.updateCompany(updated)
                match.companyId
            } else {
                val company = Company(
                    name = cleanName,
                    cnpj = cleanCnpj,
                    address = address,
                    sector = sector,
                    contact = contact,
                    corporateReason = corporateReason,
                    cnaePrimary = cnaePrimary,
                    cnaeSecondary = cnaeSecondary,
                    riskLevel = riskLevel,
                    contractStatus = contractStatus
                )
                repository.insertCompany(company)
                company.companyId
            }

            syncCompaniesOnly("Cadastro de Empresa")
            onComplete(finalCompanyId)
        }
    }

    fun updateCompany(company: Company) {
        viewModelScope.launch {
            repository.updateCompany(company)
            syncCompaniesOnly("Edição de Empresa")
            if (_selectedCompanyId.value == company.companyId) {
                _selectedCompany.value = company
            }
        }
    }

    fun deleteCompany(companyId: String) {
        viewModelScope.launch {
            repository.deleteCompany(companyId)
            syncManager.deleteCompanyFromRemote(companyId)
            syncCompaniesOnly("Exclusão de Empresa")
            if (_selectedCompanyId.value == companyId) {
                clearSelectedCompany()
            }
        }
    }

    // Collaborator operations
    fun insertCollaborator(
        name: String,
        role: String,
        cpf: String,
        phone: String,
        admissionDate: String,
        status: String = "Ativo",
        gender: String = "",
        birthDate: String = "",
        registration: String = "",
        sector: String = "",
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val activeCompId = getOrCreateActiveCompanyId()
            val collab = Collaborator(
                companyId = activeCompId,
                name = name,
                role = role,
                cpf = cpf,
                phone = phone,
                admissionDate = admissionDate,
                status = status,
                gender = gender,
                birthDate = birthDate,
                registration = registration,
                sector = sector
            )
            repository.insertCollaborator(collab)
            syncCollaboratorsOnly("Cadastro de Colaborador")
            onComplete()
        }
    }

    fun updateCollaborator(collaborator: Collaborator, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateCollaborator(collaborator)
            syncCollaboratorsOnly("Edição de Colaborador")
            onComplete()
        }
    }

    fun deleteCollaborator(id: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteCollaborator(id)
            syncManager.deleteEntityFromRemote("collaborators", "id", id)
            syncCollaboratorsOnly("Exclusão de Colaborador")
            onComplete()
        }
    }

    // Occurrence operations
    fun insertOccurrence(
        collaboratorId: String,
        type: String,
        description: String,
        date: String,
        time: String,
        local: String,
        severity: String,
        medicalAttention: Boolean,
        daysOff: Int,
        actionTaken: String,
        status: String = "Em análise",
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val activeCompId = getOrCreateActiveCompanyId()
            val occ = Occurrence(
                companyId = activeCompId,
                collaboratorId = collaboratorId,
                type = type,
                description = description,
                date = date,
                time = time,
                local = local,
                severity = severity,
                medicalAttention = medicalAttention,
                daysOff = daysOff,
                actionTaken = actionTaken,
                status = status
            )
            repository.insertOccurrence(occ)
            syncOccurrencesOnly("Cadastro de Ocorrência")
            onComplete()
        }
    }

    fun updateOccurrence(occurrence: Occurrence, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateOccurrence(occurrence)
            syncOccurrencesOnly("Edição de Ocorrência")
            onComplete()
        }
    }

    fun deleteOccurrence(id: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteOccurrence(id)
            syncManager.deleteEntityFromRemote("occurrences", "id", id)
            syncOccurrencesOnly("Exclusão de Ocorrência")
            onComplete()
        }
    }

    // Training operations
    fun insertTraining(
        name: String,
        nr: String,
        validityMonths: Int,
        workloadHours: Int = 8,
        isActive: Boolean = true,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val activeCompId = getOrCreateActiveCompanyId()
            val training = Training(
                companyId = activeCompId,
                name = name,
                nr = nr,
                validityMonths = validityMonths,
                workloadHours = workloadHours,
                isActive = isActive
            )
            repository.insertTraining(training)
            syncTrainingsOnly("Cadastro de Treinamento")
            onComplete()
        }
    }

    fun updateTraining(training: Training, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateTraining(training)
            syncTrainingsOnly("Edição de Treinamento")
            onComplete()
        }
    }

    fun deleteTraining(id: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteTraining(id)
            syncManager.deleteEntityFromRemote("trainings", "id", id)
            syncTrainingsOnly("Exclusão de Treinamento")
            onComplete()
        }
    }

    // Instructor / Responsável operations (Para todas as empresas)
    fun insertInstructor(
        name: String,
        document: String,
        registration: String,
        qualification: String,
        phone: String,
        email: String,
        signatureUrl: String = "",
        isActive: Boolean = true,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val cleanName = name.trim()
            if (cleanName.isBlank()) return@launch

            val existingInstructors = repository.getAllInstructorsList()
            val cleanReg = registration.trim()
            val cleanDoc = document.trim()

            // Check duplicate by registration, document or name
            val match = existingInstructors.find { inst ->
                (cleanReg.isNotBlank() && inst.registration.trim().equals(cleanReg, ignoreCase = true)) ||
                (cleanDoc.isNotBlank() && inst.document.trim().equals(cleanDoc, ignoreCase = true)) ||
                inst.name.trim().equals(cleanName, ignoreCase = true)
            }

            if (match != null) {
                // Update existing instructor
                val updated = match.copy(
                    name = cleanName,
                    document = document,
                    registration = registration,
                    qualification = qualification,
                    phone = phone,
                    email = email,
                    signatureUrl = signatureUrl.ifEmpty { match.signatureUrl },
                    isActive = isActive,
                    companyId = ""
                )
                repository.updateInstructor(updated)
            } else {
                // Create new instructor - companyId is always empty (not tied to company)
                val instructor = Instructor(
                    name = cleanName,
                    document = document,
                    registration = registration,
                    qualification = qualification,
                    phone = phone,
                    email = email,
                    signatureUrl = signatureUrl,
                    isActive = isActive,
                    companyId = ""
                )
                repository.insertInstructor(instructor)
            }
            syncTrainingsOnly("Cadastro de Responsável / Instrutor")
            onComplete()
        }
    }

    fun updateInstructor(instructor: Instructor, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateInstructor(instructor.copy(companyId = ""))
            syncTrainingsOnly("Edição de Responsável / Instrutor")
            onComplete()
        }
    }

    fun deleteInstructor(id: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteInstructor(id)
            syncManager.deleteInstructorFromRemote(id)
            syncTrainingsOnly("Exclusão de Responsável / Instrutor")
            onComplete()
        }
    }

    // Collaborator Training (Presence list) operations
    fun insertCollaboratorTraining(
        collaboratorId: String,
        trainingId: String,
        completionDate: String,
        expirationDate: String,
        instructor: String = "",
        workloadHours: Int = 0,
        score: String = "",
        observations: String = "",
        startDate: String = "",
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val activeCompId = getOrCreateActiveCompanyId()

            // Resolve instructor fallback if empty
            val effectiveInstructor = instructor.trim().ifEmpty { "Mário de Andrade (Técnico de Segurança)" }

            // Resolve workload fallback from Training entity if <= 0
            var effectiveWorkload = workloadHours
            if (effectiveWorkload <= 0) {
                val tr = repository.getTrainingById(trainingId)
                effectiveWorkload = if (tr != null && tr.workloadHours > 0) tr.workloadHours else 8
            }

            // Resolve score/aproveitamento fallback
            val effectiveScore = score.trim().ifEmpty { "Aprovado" }

            val ct = CollaboratorTraining(
                companyId = activeCompId,
                collaboratorId = collaboratorId,
                trainingId = trainingId,
                completionDate = completionDate,
                expirationDate = expirationDate,
                instructor = effectiveInstructor,
                workloadHours = effectiveWorkload,
                score = effectiveScore,
                observations = observations,
                startDate = startDate
            )
            repository.insertCollaboratorTraining(ct)
            syncTrainingsOnly("Treinamento de Colaborador")
            onComplete()
        }
    }

    fun updateCollaboratorTraining(ct: CollaboratorTraining, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateCollaboratorTraining(ct)
            syncTrainingsOnly("Edição Treinamento Colaborador")
            onComplete()
        }
    }

    fun deleteCollaboratorTraining(id: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteCollaboratorTraining(id)
            syncManager.deleteEntityFromRemote("collaborator_trainings", "id", id)
            syncTrainingsOnly("Exclusão Treinamento Colaborador")
            onComplete()
        }
    }

    // Sectors CRUD
    fun insertSector(name: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val companyId = getOrCreateActiveCompanyId()
            repository.insertSector(Sector(companyId = companyId, name = name))
            syncSectorsAndRolesOnly("Cadastro de Setor")
            onComplete()
        }
    }

    fun updateSector(sector: Sector, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateSector(sector)
            syncSectorsAndRolesOnly("Edição de Setor")
            onComplete()
        }
    }

    fun deleteSector(sectorId: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteSector(sectorId)
            syncManager.deleteEntityFromRemote("sectors", "id", sectorId)
            syncSectorsAndRolesOnly("Exclusão de Setor")
            onComplete()
        }
    }

    // Roles CRUD
    fun insertRole(name: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val companyId = getOrCreateActiveCompanyId()
            repository.insertRole(Role(companyId = companyId, name = name))
            syncSectorsAndRolesOnly("Cadastro de Cargo")
            onComplete()
        }
    }

    fun updateRole(role: Role, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateRole(role)
            syncSectorsAndRolesOnly("Edição de Cargo")
            onComplete()
        }
    }

    fun deleteRole(roleId: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteRole(roleId)
            syncManager.deleteEntityFromRemote("roles", "id", roleId)
            syncSectorsAndRolesOnly("Exclusão de Cargo")
            onComplete()
        }
    }

    // Norms CRUD
    fun insertNorm(code: String, description: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val companyId = getOrCreateActiveCompanyId()
            repository.insertNorm(SstNorm(companyId = companyId, code = code, description = description))
            syncSectorsAndRolesOnly("Cadastro de Norma")
            onComplete()
        }
    }

    fun updateNorm(norm: SstNorm, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateNorm(norm)
            syncSectorsAndRolesOnly("Edição de Norma")
            onComplete()
        }
    }

    fun deleteNorm(normId: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteNorm(normId)
            syncManager.deleteEntityFromRemote("norms", "id", normId)
            syncSectorsAndRolesOnly("Exclusão de Norma")
            onComplete()
        }
    }

    // EPIs CRUD
    fun insertEpi(
        name: String,
        ca: String,
        manufacturer: String,
        description: String,
        category: String,
        validityMonths: Int,
        stockQuantity: Int,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val companyId = getOrCreateActiveCompanyId()
            repository.insertEpi(
                Epi(
                    companyId = companyId,
                    name = name,
                    ca = ca,
                    manufacturer = manufacturer,
                    description = description,
                    category = category,
                    validityMonths = validityMonths,
                    stockQuantity = stockQuantity
                )
            )
            syncEpisOnly("Cadastro de EPI")
            onComplete()
        }
    }

    fun updateEpi(epi: Epi, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateEpi(epi)
            syncEpisOnly("Edição de EPI")
            onComplete()
        }
    }

    fun deleteEpi(epiId: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteEpi(epiId)
            syncManager.deleteEntityFromRemote("epis", "id", epiId)
            syncEpisOnly("Exclusão de EPI")
            onComplete()
        }
    }

    // EPI Deliveries CRUD
    fun insertDelivery(
        collaboratorId: String,
        epiId: String,
        deliveryDate: String,
        expirationDate: String,
        quantity: Int,
        observations: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val activeCompId = getOrCreateActiveCompanyId()
            repository.insertDelivery(
                EpiDelivery(
                    companyId = activeCompId,
                    collaboratorId = collaboratorId,
                    epiId = epiId,
                    deliveryDate = deliveryDate,
                    expirationDate = expirationDate,
                    quantity = quantity,
                    observations = observations
                )
            )
            syncEpisOnly("Entrega de EPI")
            onComplete()
        }
    }

    fun updateDelivery(delivery: EpiDelivery, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateDelivery(delivery)
            syncEpisOnly("Edição Entrega de EPI")
            onComplete()
        }
    }

    fun deleteDelivery(deliveryId: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteDelivery(deliveryId)
            syncManager.deleteEntityFromRemote("epi_deliveries", "id", deliveryId)
            syncEpisOnly("Exclusão Entrega de EPI")
            onComplete()
        }
    }

    // ASOs CRUD
    fun insertAso(
        collaboratorId: String,
        asoType: String,
        examDate: String,
        expirationDate: String,
        doctorName: String,
        crm: String,
        clinicName: String,
        asoNumber: String,
        result: String,
        restrictions: String,
        pdfPath: String,
        photoPath: String,
        observations: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val activeCompId = getOrCreateActiveCompanyId()
            repository.insertAso(
                Aso(
                    companyId = activeCompId,
                    collaboratorId = collaboratorId,
                    asoType = asoType,
                    examDate = examDate,
                    expirationDate = expirationDate,
                    doctorName = doctorName,
                    crm = crm,
                    clinicName = clinicName,
                    asoNumber = asoNumber,
                    result = result,
                    restrictions = restrictions,
                    pdfPath = pdfPath,
                    photoPath = photoPath,
                    observations = observations
                )
            )
            syncAsosOnly("Cadastro de ASO")
            onComplete()
        }
    }

    fun updateAso(aso: Aso, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateAso(aso)
            syncAsosOnly("Edição de ASO")
            onComplete()
        }
    }

    fun deleteAso(asoId: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteAso(asoId)
            syncManager.deleteEntityFromRemote("asos", "id", asoId)
            syncAsosOnly("Exclusão de ASO")
            onComplete()
        }
    }

    // Inspections CRUD
    fun insertInspection(
        title: String,
        inspectorName: String,
        sector: String,
        date: String,
        type: String,
        status: String = "Concluída",
        result: String = "Conforme",
        findings: String = "",
        actionPlan: String = "",
        photoPath: String = "",
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val companyId = getOrCreateActiveCompanyId()
            repository.insertInspection(
                Inspection(
                    companyId = companyId,
                    title = title,
                    inspectorName = inspectorName,
                    sector = sector,
                    date = date,
                    type = type,
                    status = status,
                    result = result,
                    findings = findings,
                    actionPlan = actionPlan,
                    photoPath = photoPath
                )
            )
            syncInspectionsOnly("Cadastro de Inspeção")
            onComplete()
        }
    }

    fun updateInspection(inspection: Inspection, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateInspection(inspection)
            syncInspectionsOnly("Edição de Inspeção")
            onComplete()
        }
    }

    fun deleteInspection(inspectionId: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteInspection(inspectionId)
            syncManager.deleteEntityFromRemote("inspections", "id", inspectionId)
            syncInspectionsOnly("Exclusão de Inspeção")
            onComplete()
        }
    }

    // Action Plan CRUD
    fun insertActionPlan(
        title: String,
        description: String,
        responsibleName: String,
        priority: String,
        deadline: String,
        notes: String = "",
        origin: String,
        actionType: String,
        status: String = "Identificado",
        sector: String = "",
        creationDate: String = "",
        tasksJson: String = "[]",
        evidenceJson: String = "[]",
        timelineJson: String = "[]",
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val companyId = getOrCreateActiveCompanyId()
            repository.insertActionPlan(
                ActionPlan(
                    companyId = companyId,
                    title = title,
                    description = description,
                    responsibleName = responsibleName,
                    priority = priority,
                    deadline = deadline,
                    notes = notes,
                    origin = origin,
                    actionType = actionType,
                    status = status,
                    sector = sector,
                    creationDate = if (creationDate.isBlank()) "2026-07-23" else creationDate,
                    tasksJson = tasksJson,
                    evidenceJson = evidenceJson,
                    timelineJson = timelineJson
                )
            )
            syncActionPlansOnly("Cadastro de Plano de Ação")
            onComplete()
        }
    }

    fun updateActionPlan(actionPlan: ActionPlan, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateActionPlan(actionPlan)
            syncActionPlansOnly("Edição de Plano de Ação")
            onComplete()
        }
    }

    fun deleteActionPlan(planId: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteActionPlan(planId)
            syncManager.deleteEntityFromRemote("action_plans", "id", planId)
            syncActionPlansOnly("Exclusão de Plano de Ação")
            onComplete()
        }
    }
}

// ViewModelFactory for manual dependency injection to meet the preference of constructor injection
class SstViewModelFactory(
    private val repository: SstRepository,
    private val authPreferences: AuthPreferences,
    private val authManager: SupabaseAuthManager,
    private val syncManager: SupabaseSyncManager
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SstViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SstViewModel(repository, authPreferences, authManager, syncManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
