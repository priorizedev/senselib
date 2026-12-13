package com.example.data

import kotlinx.coroutines.flow.Flow

class SstRepository(private val sstDao: SstDao) {

    // Companies
    val allCompanies: Flow<List<Company>> = sstDao.getAllCompanies()

    suspend fun getAllCompaniesList(): List<Company> = sstDao.getAllCompaniesList()

    suspend fun getCompanyById(id: String): Company? {
        return sstDao.getCompanyById(id)
    }

    suspend fun insertCompany(company: Company) {
        sstDao.insertCompany(company)
    }

    suspend fun updateCompany(company: Company) {
        sstDao.updateCompany(company)
    }

    suspend fun deleteCompany(companyId: String) {
        sstDao.deleteCompanyById(companyId)
    }

    // Collaborators
    fun getCollaboratorsForCompany(companyId: String): Flow<List<Collaborator>> {
        return sstDao.getCollaboratorsByCompany(companyId)
    }

    suspend fun getAllCollaboratorsList(): List<Collaborator> = sstDao.getAllCollaboratorsList()

    suspend fun getCollaboratorById(id: String): Collaborator? {
        return sstDao.getCollaboratorById(id)
    }

    suspend fun insertCollaborator(collaborator: Collaborator) {
        sstDao.insertCollaborator(collaborator)
    }

    suspend fun updateCollaborator(collaborator: Collaborator) {
        sstDao.updateCollaborator(collaborator)
    }

    suspend fun deleteCollaborator(id: String) {
        sstDao.deleteCollaboratorById(id)
    }

    // Occurrences
    fun getOccurrencesForCompany(companyId: String): Flow<List<Occurrence>> {
        return sstDao.getOccurrencesByCompany(companyId)
    }

    suspend fun getAllOccurrencesList(): List<Occurrence> = sstDao.getAllOccurrencesList()

    fun getOccurrencesForCollaborator(collabId: String): Flow<List<Occurrence>> {
        return sstDao.getOccurrencesByCollaborator(collabId)
    }

    suspend fun getOccurrenceById(id: String): Occurrence? {
        return sstDao.getOccurrenceById(id)
    }

    suspend fun insertOccurrence(occurrence: Occurrence) {
        sstDao.insertOccurrence(occurrence)
    }

    suspend fun updateOccurrence(occurrence: Occurrence) {
        sstDao.updateOccurrence(occurrence)
    }

    suspend fun deleteOccurrence(id: String) {
        sstDao.deleteOccurrenceById(id)
    }

    // Trainings
    fun getTrainingsForCompany(companyId: String): Flow<List<Training>> {
        return sstDao.getTrainingsByCompany(companyId)
    }

    suspend fun getAllTrainingsList(): List<Training> = sstDao.getAllTrainingsList()

    suspend fun getTrainingById(id: String): Training? {
        return sstDao.getTrainingById(id)
    }

    suspend fun insertTraining(training: Training) {
        sstDao.insertTraining(training)
    }

    suspend fun updateTraining(training: Training) {
        sstDao.updateTraining(training)
    }

    suspend fun deleteTraining(id: String) {
        sstDao.deleteTrainingById(id)
    }

    // Instructors / Responsáveis
    val allInstructors: Flow<List<Instructor>> = sstDao.getAllInstructorsFlow()

    suspend fun getAllInstructorsList(): List<Instructor> = sstDao.getAllInstructorsList()

    suspend fun getInstructorById(id: String): Instructor? = sstDao.getInstructorById(id)

    suspend fun insertInstructor(instructor: Instructor) {
        sstDao.insertInstructor(instructor)
    }

    suspend fun updateInstructor(instructor: Instructor) {
        sstDao.updateInstructor(instructor)
    }

    suspend fun deleteInstructor(id: String) {
        sstDao.deleteInstructorById(id)
    }

    // Collaborator Trainings (Presence list)
    fun getCollaboratorTrainingsForCollaborator(collabId: String): Flow<List<CollaboratorTraining>> {
        return sstDao.getCollaboratorTrainingsByCollaborator(collabId)
    }

    fun getCollaboratorTrainingsForCompany(companyId: String): Flow<List<CollaboratorTraining>> {
        return sstDao.getCollaboratorTrainingsByCompany(companyId)
    }

    suspend fun getAllCollaboratorTrainingsList(): List<CollaboratorTraining> = sstDao.getAllCollaboratorTrainingsList()

    suspend fun getCollaboratorTrainingById(id: String): CollaboratorTraining? {
        return sstDao.getCollaboratorTrainingById(id)
    }

    suspend fun insertCollaboratorTraining(collabTraining: CollaboratorTraining) {
        sstDao.insertCollaboratorTraining(collabTraining)
    }

    suspend fun updateCollaboratorTraining(collabTraining: CollaboratorTraining) {
        sstDao.updateCollaboratorTraining(collabTraining)
    }

    suspend fun deleteCollaboratorTraining(id: String) {
        sstDao.deleteCollaboratorTrainingById(id)
    }

    // Sectors
    fun getSectorsForCompany(companyId: String): Flow<List<Sector>> {
        return sstDao.getSectorsByCompany(companyId)
    }

    suspend fun getAllSectorsList(): List<Sector> = sstDao.getAllSectorsList()

    suspend fun insertSector(sector: Sector) {
        sstDao.insertSector(sector)
    }

    suspend fun updateSector(sector: Sector) {
        sstDao.updateSector(sector)
    }

    suspend fun deleteSector(sectorId: String) {
        sstDao.deleteSectorById(sectorId)
    }

    // Roles (Cargos)
    fun getRolesForCompany(companyId: String): Flow<List<Role>> {
        return sstDao.getRolesByCompany(companyId)
    }

    suspend fun getAllRolesList(): List<Role> = sstDao.getAllRolesList()

    suspend fun insertRole(role: Role) {
        sstDao.insertRole(role)
    }

    suspend fun updateRole(role: Role) {
        sstDao.updateRole(role)
    }

    suspend fun deleteRole(roleId: String) {
        sstDao.deleteRoleById(roleId)
    }

    // NRs / Normas
    fun getNormsForCompany(companyId: String): Flow<List<SstNorm>> {
        return sstDao.getNormsByCompany(companyId)
    }

    suspend fun getAllNormsList(): List<SstNorm> = sstDao.getAllNormsList()

    suspend fun insertNorm(norm: SstNorm) {
        sstDao.insertNorm(norm)
    }

    suspend fun updateNorm(norm: SstNorm) {
        sstDao.updateNorm(norm)
    }

    suspend fun deleteNorm(normId: String) {
        sstDao.deleteNormById(normId)
    }

    // EPIs
    fun getEpisForCompany(companyId: String): Flow<List<Epi>> {
        return sstDao.getEpisByCompany(companyId)
    }

    suspend fun getAllEpisList(): List<Epi> = sstDao.getAllEpisList()

    suspend fun getEpiById(epiId: String): Epi? {
        return sstDao.getEpiById(epiId)
    }

    suspend fun insertEpi(epi: Epi) {
        sstDao.insertEpi(epi)
    }

    suspend fun updateEpi(epi: Epi) {
        sstDao.updateEpi(epi)
    }

    suspend fun deleteEpi(epiId: String) {
        sstDao.deleteEpiById(epiId)
    }

    // EPI Deliveries
    fun getDeliveriesForCollaborator(collaboratorId: String): Flow<List<EpiDelivery>> {
        return sstDao.getDeliveriesByCollaborator(collaboratorId)
    }

    fun getDeliveriesForCompany(companyId: String): Flow<List<EpiDelivery>> {
        return sstDao.getDeliveriesByCompany(companyId)
    }

    suspend fun getAllDeliveriesList(): List<EpiDelivery> = sstDao.getAllDeliveriesList()

    suspend fun getDeliveryById(deliveryId: String): EpiDelivery? {
        return sstDao.getDeliveryById(deliveryId)
    }

    suspend fun insertDelivery(delivery: EpiDelivery) {
        sstDao.insertDelivery(delivery)
    }

    suspend fun updateDelivery(delivery: EpiDelivery) {
        sstDao.updateDelivery(delivery)
    }

    suspend fun deleteDelivery(deliveryId: String) {
        sstDao.deleteDeliveryById(deliveryId)
    }

    // ASOs
    fun getAsosForCollaborator(collabId: String): Flow<List<Aso>> {
        return sstDao.getAsosByCollaborator(collabId)
    }

    fun getAsosForCompany(companyId: String): Flow<List<Aso>> {
        return sstDao.getAsosByCompany(companyId)
    }

    suspend fun getAllAsosList(): List<Aso> = sstDao.getAllAsosList()

    suspend fun getAsoById(id: String): Aso? {
        return sstDao.getAsoById(id)
    }

    suspend fun insertAso(aso: Aso) {
        sstDao.insertAso(aso)
    }

    suspend fun updateAso(aso: Aso) {
        sstDao.updateAso(aso)
    }

    suspend fun deleteAso(id: String) {
        sstDao.deleteAsoById(id)
    }

    // Inspections
    fun getInspectionsForCompany(companyId: String): Flow<List<Inspection>> {
        return sstDao.getInspectionsByCompany(companyId)
    }

    suspend fun getAllInspectionsList(): List<Inspection> = sstDao.getAllInspectionsList()

    suspend fun getInspectionById(id: String): Inspection? {
        return sstDao.getInspectionById(id)
    }

    suspend fun insertInspection(inspection: Inspection) {
        sstDao.insertInspection(inspection)
    }

    suspend fun updateInspection(inspection: Inspection) {
        sstDao.updateInspection(inspection)
    }

    suspend fun deleteInspection(id: String) {
        sstDao.deleteInspectionById(id)
    }

    // Action Plans
    fun getActionPlansForCompany(companyId: String): Flow<List<ActionPlan>> {
        return sstDao.getActionPlansByCompany(companyId)
    }

    suspend fun getAllActionPlansList(): List<ActionPlan> = sstDao.getAllActionPlansList()

    suspend fun getActionPlanById(id: String): ActionPlan? {
        return sstDao.getActionPlanById(id)
    }

    suspend fun insertActionPlan(actionPlan: ActionPlan) {
        sstDao.insertActionPlan(actionPlan)
    }

    suspend fun updateActionPlan(actionPlan: ActionPlan) {
        sstDao.updateActionPlan(actionPlan)
    }

    suspend fun deleteActionPlan(id: String) {
        sstDao.deleteActionPlanById(id)
    }

    suspend fun clearAllLocalTables() {
        sstDao.clearAllLocalTables()
    }
}
