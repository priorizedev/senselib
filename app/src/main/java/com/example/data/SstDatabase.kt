package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Entity(tableName = "companies")
data class Company(
    @PrimaryKey val companyId: String = UUID.randomUUID().toString(),
    val name: String,
    val cnpj: String,
    val address: String,
    val sector: String,
    val contact: String = "",
    val corporateReason: String = "",
    val cnaePrimary: String = "",
    val cnaeSecondary: String = "",
    val riskLevel: String = "",
    val contractStatus: String = "Ativo",
    val creationTime: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false
)

@Entity(
    tableName = "collaborators",
    foreignKeys = [
        ForeignKey(
            entity = Company::class,
            parentColumns = ["companyId"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["companyId"])]
)
data class Collaborator(
    @PrimaryKey val collaboratorId: String = UUID.randomUUID().toString(),
    val companyId: String,
    val name: String,
    val role: String,
    val cpf: String,
    val phone: String,
    val admissionDate: String,
    val status: String = "Ativo",
    val gender: String = "",
    val birthDate: String = "",
    val registration: String = "",
    val sector: String = ""
)

@Entity(
    tableName = "occurrences",
    foreignKeys = [
        ForeignKey(
            entity = Company::class,
            parentColumns = ["companyId"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Collaborator::class,
            parentColumns = ["collaboratorId"],
            childColumns = ["collaboratorId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["companyId"]),
        Index(value = ["collaboratorId"])
    ]
)
data class Occurrence(
    @PrimaryKey val occurrenceId: String = UUID.randomUUID().toString(),
    val companyId: String,
    val collaboratorId: String,
    val type: String,
    val description: String,
    val date: String,
    val time: String,
    val local: String,
    val severity: String,
    val medicalAttention: Boolean = false,
    val daysOff: Int = 0,
    val actionTaken: String = "",
    val status: String = "Em análise"
)

@Entity(
    tableName = "trainings",
    foreignKeys = [
        ForeignKey(
            entity = Company::class,
            parentColumns = ["companyId"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["companyId"])]
)
data class Training(
    @PrimaryKey val trainingId: String = UUID.randomUUID().toString(),
    val companyId: String,
    val name: String,
    val nr: String,
    val validityMonths: Int,
    val workloadHours: Int = 8,
    val isActive: Boolean = true
)

@Entity(
    tableName = "collaborator_trainings",
    foreignKeys = [
        ForeignKey(
            entity = Collaborator::class,
            parentColumns = ["collaboratorId"],
            childColumns = ["collaboratorId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Training::class,
            parentColumns = ["trainingId"],
            childColumns = ["trainingId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["collaboratorId"]),
        Index(value = ["trainingId"])
    ]
)
data class CollaboratorTraining(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val companyId: String = "",
    val collaboratorId: String,
    val trainingId: String,
    val completionDate: String,
    val expirationDate: String,
    val instructor: String = "",
    val workloadHours: Int = 0,
    val score: String = "",
    val observations: String = "",
    val startDate: String = ""
)

@Entity(
    tableName = "sectors",
    foreignKeys = [
        ForeignKey(
            entity = Company::class,
            parentColumns = ["companyId"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["companyId"])]
)
data class Sector(
    @PrimaryKey val sectorId: String = UUID.randomUUID().toString(),
    val companyId: String,
    val name: String
)

@Entity(
    tableName = "roles",
    foreignKeys = [
        ForeignKey(
            entity = Company::class,
            parentColumns = ["companyId"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["companyId"])]
)
data class Role(
    @PrimaryKey val roleId: String = UUID.randomUUID().toString(),
    val companyId: String,
    val name: String
)

@Entity(
    tableName = "norms",
    foreignKeys = [
        ForeignKey(
            entity = Company::class,
            parentColumns = ["companyId"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["companyId"])]
)
data class SstNorm(
    @PrimaryKey val normId: String = UUID.randomUUID().toString(),
    val companyId: String,
    val code: String,
    val description: String
)

@Entity(tableName = "instructors")
data class Instructor(
    @PrimaryKey val instructorId: String = UUID.randomUUID().toString(),
    val name: String,
    val document: String = "", // CPF / RG
    val registration: String = "", // Registro Profissional (CREA, MTE, CRM, TST, etc.)
    val qualification: String = "", // Qualificação / Especialidade
    val phone: String = "",
    val email: String = "",
    val signatureUrl: String = "",
    val isActive: Boolean = true,
    val companyId: String = "" // Vazio significa global (disponível para todas as empresas)
)

@Entity(
    tableName = "epis",
    foreignKeys = [
        ForeignKey(
            entity = Company::class,
            parentColumns = ["companyId"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["companyId"])]
)
data class Epi(
    @PrimaryKey val epiId: String = UUID.randomUUID().toString(),
    val companyId: String,
    val name: String,
    val ca: String,
    val manufacturer: String = "",
    val description: String = "",
    val category: String = "",
    val validityMonths: Int = 12,
    val stockQuantity: Int = 0
)

@Entity(
    tableName = "epi_deliveries",
    foreignKeys = [
        ForeignKey(
            entity = Collaborator::class,
            parentColumns = ["collaboratorId"],
            childColumns = ["collaboratorId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Epi::class,
            parentColumns = ["epiId"],
            childColumns = ["epiId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["collaboratorId"]),
        Index(value = ["epiId"])
    ]
)
data class EpiDelivery(
    @PrimaryKey val deliveryId: String = UUID.randomUUID().toString(),
    val companyId: String = "",
    val collaboratorId: String,
    val epiId: String,
    val deliveryDate: String,
    val expirationDate: String,
    val quantity: Int = 1,
    val status: String = "Entregue",
    val returnDate: String = "",
    val receiverSignatureType: String = "Digital",
    val observations: String = ""
)

@Entity(
    tableName = "asos",
    foreignKeys = [
        ForeignKey(
            entity = Collaborator::class,
            parentColumns = ["collaboratorId"],
            childColumns = ["collaboratorId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["collaboratorId"])]
)
data class Aso(
    @PrimaryKey val asoId: String = UUID.randomUUID().toString(),
    val companyId: String = "",
    val collaboratorId: String,
    val asoType: String,
    val examDate: String,
    val expirationDate: String,
    val doctorName: String,
    val crm: String,
    val clinicName: String,
    val asoNumber: String = "",
    val result: String,
    val restrictions: String = "",
    val pdfPath: String = "",
    val photoPath: String = "",
    val observations: String = ""
)

@Entity(
    tableName = "inspections",
    foreignKeys = [
        ForeignKey(
            entity = Company::class,
            parentColumns = ["companyId"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["companyId"])]
)
data class Inspection(
    @PrimaryKey val inspectionId: String = UUID.randomUUID().toString(),
    val companyId: String,
    val title: String,
    val inspectorName: String,
    val sector: String,
    val date: String,
    val type: String,
    val status: String = "Concluída",
    val result: String = "Conforme",
    val findings: String = "",
    val actionPlan: String = "",
    val photoPath: String = ""
)

@Entity(
    tableName = "action_plans",
    foreignKeys = [
        ForeignKey(
            entity = Company::class,
            parentColumns = ["companyId"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["companyId"])]
)
data class ActionPlan(
    @PrimaryKey val planId: String = UUID.randomUUID().toString(),
    val companyId: String,
    val title: String,
    val description: String,
    val responsibleName: String,
    val priority: String,
    val deadline: String,
    val notes: String = "",
    val origin: String,
    val actionType: String,
    val status: String = "Identificado",
    val sector: String = "",
    val creationDate: String = "",
    val tasksJson: String = "[]",
    val evidenceJson: String = "[]",
    val timelineJson: String = "[]"
)

@Dao
interface SstDao {
    // Companies
    @Query("SELECT * FROM companies ORDER BY isFavorite DESC, name ASC")
    fun getAllCompanies(): Flow<List<Company>>

    @Query("SELECT * FROM companies")
    suspend fun getAllCompaniesList(): List<Company>

    @Query("SELECT * FROM companies WHERE companyId = :companyId")
    suspend fun getCompanyById(companyId: String): Company?

    @Upsert
    suspend fun insertCompany(company: Company)

    @Update
    suspend fun updateCompany(company: Company)

    @Query("DELETE FROM companies WHERE companyId = :companyId")
    suspend fun deleteCompanyById(companyId: String)

    // Collaborators
    @Query("SELECT * FROM collaborators WHERE companyId = :companyId ORDER BY name ASC")
    fun getCollaboratorsByCompany(companyId: String): Flow<List<Collaborator>>

    @Query("SELECT * FROM collaborators")
    suspend fun getAllCollaboratorsList(): List<Collaborator>

    @Query("SELECT * FROM collaborators WHERE collaboratorId = :collaboratorId")
    suspend fun getCollaboratorById(collaboratorId: String): Collaborator?

    @Upsert
    suspend fun insertCollaborator(collaborator: Collaborator)

    @Update
    suspend fun updateCollaborator(collaborator: Collaborator)

    @Query("DELETE FROM collaborators WHERE collaboratorId = :collaboratorId")
    suspend fun deleteCollaboratorById(collaboratorId: String)

    @Query("UPDATE occurrences SET collaboratorId = :newId WHERE collaboratorId = :oldId")
    suspend fun updateOccurrencesCollaboratorId(oldId: String, newId: String)

    @Query("UPDATE collaborator_trainings SET collaboratorId = :newId WHERE collaboratorId = :oldId")
    suspend fun updateCollaboratorTrainingsCollaboratorId(oldId: String, newId: String)

    @Query("UPDATE epi_deliveries SET collaboratorId = :newId WHERE collaboratorId = :oldId")
    suspend fun updateEpiDeliveriesCollaboratorId(oldId: String, newId: String)

    @Query("UPDATE asos SET collaboratorId = :newId WHERE collaboratorId = :oldId")
    suspend fun updateAsosCollaboratorId(oldId: String, newId: String)

    // Occurrences
    @Query("SELECT * FROM occurrences WHERE companyId = :companyId ORDER BY date DESC, time DESC")
    fun getOccurrencesByCompany(companyId: String): Flow<List<Occurrence>>

    @Query("SELECT * FROM occurrences")
    suspend fun getAllOccurrencesList(): List<Occurrence>

    @Query("SELECT * FROM occurrences WHERE collaboratorId = :collaboratorId ORDER BY date DESC")
    fun getOccurrencesByCollaborator(collaboratorId: String): Flow<List<Occurrence>>

    @Query("SELECT * FROM occurrences WHERE occurrenceId = :occurrenceId")
    suspend fun getOccurrenceById(occurrenceId: String): Occurrence?

    @Upsert
    suspend fun insertOccurrence(occurrence: Occurrence)

    @Update
    suspend fun updateOccurrence(occurrence: Occurrence)

    @Query("DELETE FROM occurrences WHERE occurrenceId = :occurrenceId")
    suspend fun deleteOccurrenceById(occurrenceId: String)

    // Trainings
    @Query("SELECT * FROM trainings WHERE companyId = :companyId ORDER BY name ASC")
    fun getTrainingsByCompany(companyId: String): Flow<List<Training>>

    @Query("SELECT * FROM trainings")
    suspend fun getAllTrainingsList(): List<Training>

    @Query("SELECT * FROM trainings WHERE trainingId = :trainingId")
    suspend fun getTrainingById(trainingId: String): Training?

    @Upsert
    suspend fun insertTraining(training: Training)

    @Update
    suspend fun updateTraining(training: Training)

    @Query("DELETE FROM trainings WHERE trainingId = :trainingId")
    suspend fun deleteTrainingById(trainingId: String)

    // Collaborator Trainings
    @Query("SELECT * FROM collaborator_trainings WHERE collaboratorId = :collaboratorId ORDER BY completionDate DESC")
    fun getCollaboratorTrainingsByCollaborator(collaboratorId: String): Flow<List<CollaboratorTraining>>

    @Query("SELECT ct.* FROM collaborator_trainings ct INNER JOIN collaborators c ON ct.collaboratorId = c.collaboratorId WHERE c.companyId = :companyId ORDER BY ct.completionDate DESC")
    fun getCollaboratorTrainingsByCompany(companyId: String): Flow<List<CollaboratorTraining>>

    @Query("SELECT * FROM collaborator_trainings")
    suspend fun getAllCollaboratorTrainingsList(): List<CollaboratorTraining>

    @Query("SELECT * FROM collaborator_trainings WHERE id = :id")
    suspend fun getCollaboratorTrainingById(id: String): CollaboratorTraining?

    @Upsert
    suspend fun insertCollaboratorTraining(collaboratorTraining: CollaboratorTraining)

    @Update
    suspend fun updateCollaboratorTraining(collaboratorTraining: CollaboratorTraining)

    @Query("DELETE FROM collaborator_trainings WHERE id = :id")
    suspend fun deleteCollaboratorTrainingById(id: String)

    // Sectors
    @Query("SELECT * FROM sectors WHERE companyId = :companyId ORDER BY name ASC")
    fun getSectorsByCompany(companyId: String): Flow<List<Sector>>

    @Query("SELECT * FROM sectors")
    suspend fun getAllSectorsList(): List<Sector>

    @Upsert
    suspend fun insertSector(sector: Sector)

    @Update
    suspend fun updateSector(sector: Sector)

    @Query("DELETE FROM sectors WHERE sectorId = :sectorId")
    suspend fun deleteSectorById(sectorId: String)

    // Roles (Cargos)
    @Query("SELECT * FROM roles WHERE companyId = :companyId ORDER BY name ASC")
    fun getRolesByCompany(companyId: String): Flow<List<Role>>

    @Query("SELECT * FROM roles")
    suspend fun getAllRolesList(): List<Role>

    @Upsert
    suspend fun insertRole(role: Role)

    @Update
    suspend fun updateRole(role: Role)

    @Query("DELETE FROM roles WHERE roleId = :roleId")
    suspend fun deleteRoleById(roleId: String)

    // NRs / Normas
    @Query("SELECT * FROM norms WHERE companyId = :companyId ORDER BY code ASC")
    fun getNormsByCompany(companyId: String): Flow<List<SstNorm>>

    @Query("SELECT * FROM norms")
    suspend fun getAllNormsList(): List<SstNorm>

    @Upsert
    suspend fun insertNorm(norm: SstNorm)

    @Update
    suspend fun updateNorm(norm: SstNorm)

    @Query("DELETE FROM norms WHERE normId = :normId")
    suspend fun deleteNormById(normId: String)

    // EPIs
    @Query("SELECT * FROM epis WHERE companyId = :companyId ORDER BY name ASC")
    fun getEpisByCompany(companyId: String): Flow<List<Epi>>

    @Query("SELECT * FROM epis")
    suspend fun getAllEpisList(): List<Epi>

    @Query("SELECT * FROM epis WHERE epiId = :epiId")
    suspend fun getEpiById(epiId: String): Epi?

    @Upsert
    suspend fun insertEpi(epi: Epi)

    @Update
    suspend fun updateEpi(epi: Epi)

    @Query("DELETE FROM epis WHERE epiId = :epiId")
    suspend fun deleteEpiById(epiId: String)

    // EPI Deliveries
    @Query("SELECT * FROM epi_deliveries WHERE collaboratorId = :collaboratorId ORDER BY deliveryDate DESC")
    fun getDeliveriesByCollaborator(collaboratorId: String): Flow<List<EpiDelivery>>

    @Query("SELECT d.* FROM epi_deliveries d INNER JOIN collaborators c ON d.collaboratorId = c.collaboratorId WHERE c.companyId = :companyId ORDER BY d.deliveryDate DESC")
    fun getDeliveriesByCompany(companyId: String): Flow<List<EpiDelivery>>

    @Query("SELECT * FROM epi_deliveries")
    suspend fun getAllDeliveriesList(): List<EpiDelivery>

    @Query("SELECT * FROM epi_deliveries WHERE deliveryId = :deliveryId")
    suspend fun getDeliveryById(deliveryId: String): EpiDelivery?

    @Upsert
    suspend fun insertDelivery(delivery: EpiDelivery)

    @Update
    suspend fun updateDelivery(delivery: EpiDelivery)

    @Query("DELETE FROM epi_deliveries WHERE deliveryId = :deliveryId")
    suspend fun deleteDeliveryById(deliveryId: String)

    // ASOs
    @Query("SELECT * FROM asos WHERE collaboratorId = :collaboratorId ORDER BY examDate DESC")
    fun getAsosByCollaborator(collaboratorId: String): Flow<List<Aso>>

    @Query("SELECT a.* FROM asos a INNER JOIN collaborators c ON a.collaboratorId = c.collaboratorId WHERE c.companyId = :companyId ORDER BY a.examDate DESC")
    fun getAsosByCompany(companyId: String): Flow<List<Aso>>

    @Query("SELECT * FROM asos")
    suspend fun getAllAsosList(): List<Aso>

    @Query("SELECT * FROM asos WHERE asoId = :asoId")
    suspend fun getAsoById(asoId: String): Aso?

    @Upsert
    suspend fun insertAso(aso: Aso)

    @Update
    suspend fun updateAso(aso: Aso)

    @Query("DELETE FROM asos WHERE asoId = :asoId")
    suspend fun deleteAsoById(asoId: String)

    // Inspections
    @Query("SELECT * FROM inspections WHERE companyId = :companyId ORDER BY date DESC")
    fun getInspectionsByCompany(companyId: String): Flow<List<Inspection>>

    @Query("SELECT * FROM inspections")
    suspend fun getAllInspectionsList(): List<Inspection>

    @Query("SELECT * FROM inspections WHERE inspectionId = :inspectionId")
    suspend fun getInspectionById(inspectionId: String): Inspection?

    @Upsert
    suspend fun insertInspection(inspection: Inspection)

    @Update
    suspend fun updateInspection(inspection: Inspection)

    @Query("DELETE FROM inspections WHERE inspectionId = :inspectionId")
    suspend fun deleteInspectionById(inspectionId: String)

    // Action Plans
    @Query("SELECT * FROM action_plans WHERE companyId = :companyId ORDER BY creationDate DESC")
    fun getActionPlansByCompany(companyId: String): Flow<List<ActionPlan>>

    @Query("SELECT * FROM action_plans")
    suspend fun getAllActionPlansList(): List<ActionPlan>

    @Query("SELECT * FROM action_plans WHERE planId = :planId")
    suspend fun getActionPlanById(planId: String): ActionPlan?

    @Upsert
    suspend fun insertActionPlan(actionPlan: ActionPlan)

    @Update
    suspend fun updateActionPlan(actionPlan: ActionPlan)

    @Query("DELETE FROM action_plans WHERE planId = :planId")
    suspend fun deleteActionPlanById(planId: String)

    // Instructors / Responsáveis
    @Query("SELECT * FROM instructors ORDER BY name ASC")
    fun getAllInstructorsFlow(): Flow<List<Instructor>>

    @Query("SELECT * FROM instructors ORDER BY name ASC")
    suspend fun getAllInstructorsList(): List<Instructor>

    @Query("SELECT * FROM instructors WHERE instructorId = :id")
    suspend fun getInstructorById(id: String): Instructor?

    @Upsert
    suspend fun insertInstructor(instructor: Instructor)

    @Update
    suspend fun updateInstructor(instructor: Instructor)

    @Query("DELETE FROM instructors WHERE instructorId = :id")
    suspend fun deleteInstructorById(id: String)

    @Query("DELETE FROM instructors")
    suspend fun clearInstructors()

    // Clear all tables
    @Query("DELETE FROM companies")
    suspend fun clearCompanies()

    @Query("DELETE FROM collaborators")
    suspend fun clearCollaborators()

    @Query("DELETE FROM occurrences")
    suspend fun clearOccurrences()

    @Query("DELETE FROM trainings")
    suspend fun clearTrainings()

    @Query("DELETE FROM collaborator_trainings")
    suspend fun clearCollaboratorTrainings()

    @Query("DELETE FROM sectors")
    suspend fun clearSectors()

    @Query("DELETE FROM roles")
    suspend fun clearRoles()

    @Query("DELETE FROM norms")
    suspend fun clearNorms()

    @Query("DELETE FROM epis")
    suspend fun clearEpis()

    @Query("DELETE FROM epi_deliveries")
    suspend fun clearEpiDeliveries()

    @Query("DELETE FROM asos")
    suspend fun clearAsos()

    @Query("DELETE FROM inspections")
    suspend fun clearInspections()

    @Query("DELETE FROM action_plans")
    suspend fun clearActionPlans()

    @Transaction
    suspend fun clearAllLocalTables() {
        clearCompanies()
        clearCollaborators()
        clearOccurrences()
        clearTrainings()
        clearCollaboratorTrainings()
        clearSectors()
        clearRoles()
        clearNorms()
        clearEpis()
        clearEpiDeliveries()
        clearAsos()
        clearInspections()
        clearActionPlans()
        clearInstructors()
    }
}

@Database(
    entities = [
        Company::class, 
        Collaborator::class, 
        Occurrence::class, 
        Training::class, 
        CollaboratorTraining::class,
        Sector::class,
        Role::class,
        SstNorm::class,
        Epi::class,
        EpiDelivery::class,
        Aso::class,
        Inspection::class,
        ActionPlan::class,
        Instructor::class
    ],
    version = 16,
    exportSchema = false
)
abstract class SstDatabase : RoomDatabase() {
    abstract fun sstDao(): SstDao
}
