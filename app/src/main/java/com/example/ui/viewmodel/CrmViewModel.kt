package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.CompanyEntity
import com.example.data.model.CustomerType
import com.example.data.model.PipelineStage
import com.example.data.repository.CrmRepository
import com.example.data.repository.ImportSummary
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar

data class CrmKpiSummary(
    val totalCompanies: Int = 0,
    val calonCustomerCount: Int = 0,
    val customerAktifCount: Int = 0,
    val totalPipelineValue: Long = 0L,
    val averageProgress: Int = 0
)

class CrmViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val repository = CrmRepository(database.companyDao())

    // System theme toggle
    val isDarkMode = MutableStateFlow(false)

    // Form modal state
    val isFormOpen = MutableStateFlow(false)
    val editingCompany = MutableStateFlow<CompanyEntity?>(null)

    // Search & Filter state
    val searchQuery = MutableStateFlow("")
    val selectedCategoryTab = MutableStateFlow("Semua") // "Semua", "Calon Customer", "Customer"
    val selectedPipelineFilter = MutableStateFlow<PipelineStage?>(null) // null = Semua
    val selectedCalendarDate = MutableStateFlow<Long?>(null) // null = Semua Hari

    // SnackBar / Toast message
    val userNotification = MutableStateFlow<String?>(null)

    val allCompanies: StateFlow<List<CompanyEntity>> = repository.allCompanies
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val kpiSummary: StateFlow<CrmKpiSummary> = allCompanies.map { list ->
        val total = list.size
        val calon = list.count { it.type == CustomerType.CALON_CUSTOMER }
        val customer = list.count { it.type == CustomerType.CUSTOMER }
        val pipelineValue = list.filter { it.stage != PipelineStage.HOLD }.sumOf { it.dealValue }
        val avgProgress = if (total > 0) (list.sumOf { it.stage.percentage } / total) else 0

        CrmKpiSummary(
            totalCompanies = total,
            calonCustomerCount = calon,
            customerAktifCount = customer,
            totalPipelineValue = pipelineValue,
            averageProgress = avgProgress
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CrmKpiSummary()
    )

    // Filtered list for Dashboard & Data tabs
    val filteredCompanies: StateFlow<List<CompanyEntity>> = combine(
        allCompanies,
        searchQuery,
        selectedCategoryTab,
        selectedPipelineFilter,
        selectedCalendarDate
    ) { list, query, category, stageFilter, calendarDate ->
        list.filter { company ->
            val matchesQuery = if (query.isBlank()) true else {
                company.name.contains(query, ignoreCase = true) ||
                        company.picName.contains(query, ignoreCase = true) ||
                        company.email.contains(query, ignoreCase = true) ||
                        company.industry.contains(query, ignoreCase = true) ||
                        company.address.contains(query, ignoreCase = true) ||
                        company.status.contains(query, ignoreCase = true)
            }

            val matchesCategory = when (category) {
                "Calon Customer" -> company.type == CustomerType.CALON_CUSTOMER
                "Customer" -> company.type == CustomerType.CUSTOMER
                else -> true
            }

            val matchesStage = (stageFilter == null) || (company.stage == stageFilter)

            val matchesCalendar = if (calendarDate == null) true else {
                isSameDay(company.scheduledDate, calendarDate)
            }

            matchesQuery && matchesCategory && matchesStage && matchesCalendar
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun toggleDarkMode() {
        isDarkMode.value = !isDarkMode.value
    }

    fun openAddForm() {
        editingCompany.value = null
        isFormOpen.value = true
    }

    fun openEditForm(company: CompanyEntity) {
        editingCompany.value = company
        isFormOpen.value = true
    }

    fun closeForm() {
        isFormOpen.value = false
        editingCompany.value = null
    }

    fun saveCompany(
        id: Long = 0L,
        name: String,
        customerType: CustomerType,
        picName: String,
        email: String,
        phone: String,
        address: String,
        industry: String,
        status: PipelineStage,
        website: String,
        notes: String,
        dealValue: Long,
        scheduledDate: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            val result = runCatching {
                val existing = if (id != 0L) repository.getCompanyById(id) else null
                val entity = CompanyEntity(
                    id = id,
                    name = name.trim(),
                    customerType = customerType.name,
                    picName = picName.trim(),
                    email = email.trim(),
                    phone = phone.trim(),
                    address = address.trim(),
                    industry = industry.trim(),
                    status = status.name,
                    website = website.trim(),
                    notes = notes.trim(),
                    dealValue = dealValue,
                    scheduledDate = existing?.scheduledDate ?: scheduledDate,
                    createdAt = existing?.createdAt ?: System.currentTimeMillis()
                )

                if (id == 0L) repository.insert(entity) else repository.update(entity)
            }

            result.onSuccess {
                userNotification.value =
                    "Data PT ${name.trim()} berhasil ${if (id == 0L) "ditambahkan" else "diperbarui"}!"
                closeForm()
            }.onFailure {
                userNotification.value = "Gagal menyimpan data: ${it.message ?: "kesalahan tidak diketahui"}"
            }
        }
    }

    fun deleteCompany(company: CompanyEntity) {
        viewModelScope.launch {
            runCatching { repository.delete(company) }
                .onSuccess { userNotification.value = "Data PT ${company.name} telah dihapus." }
                .onFailure {
                    userNotification.value = "Gagal menghapus data: ${it.message ?: "kesalahan tidak diketahui"}"
                }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            runCatching { repository.clearAll() }
                .onSuccess {
                    searchQuery.value = ""
                    selectedCategoryTab.value = "Semua"
                    selectedPipelineFilter.value = null
                    selectedCalendarDate.value = null
                    closeForm()
                    userNotification.value = "Semua data perangkat telah dikosongkan."
                }
                .onFailure {
                    userNotification.value = "Gagal mengosongkan data: ${it.message ?: "kesalahan tidak diketahui"}"
                }
        }
    }

    fun exportCsvData(): String {
        return repository.exportToCsv(allCompanies.value)
    }

    fun exportCsvToUri(uri: android.net.Uri) {
        viewModelScope.launch {
            try {
                val csv = repository.exportToCsv(allCompanies.value)
                val context = getApplication<Application>()
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Tidak dapat menulis ke file tujuan")
                }
                userNotification.value = "Berhasil menyimpan ${allCompanies.value.size} data PT ke file CSV!"
            } catch (e: Exception) {
                userNotification.value = "Gagal menyimpan file: ${e.message}"
            }
        }
    }

    fun importFileFromUri(uri: android.net.Uri) {
        viewModelScope.launch {
            val result = repository.importFromUri(getApplication(), uri)
            result.onSuccess { summary ->
                userNotification.value = importMessage("file", summary)
            }.onFailure { err ->
                userNotification.value = "Gagal impor file: ${err.message}"
            }
        }
    }

    fun importCsvData(csvText: String) {
        viewModelScope.launch {
            val result = repository.importFromCsv(csvText)
            result.onSuccess { summary ->
                userNotification.value = importMessage("teks CSV", summary)
            }.onFailure { err ->
                userNotification.value = "Gagal impor CSV: ${err.message}"
            }
        }
    }

    private fun importMessage(source: String, summary: ImportSummary): String {
        val message = StringBuilder("Berhasil mengimpor ${summary.imported} data PT dari $source!")
        if (summary.skippedDuplicates > 0) {
            message.append(" ${summary.skippedDuplicates} duplikat dilewati.")
        }
        if (summary.unknownStatuses > 0) {
            message.append(" ${summary.unknownStatuses} status tidak dikenal diubah ke Belum Dihubungi.")
        }
        return message.toString()
    }

    fun clearNotification() {
        userNotification.value = null
    }

    private fun isSameDay(timestamp1: Long, timestamp2: Long): Boolean {
        if (timestamp1 == 0L || timestamp2 == 0L) return false
        val cal1 = Calendar.getInstance().apply { timeInMillis = timestamp1 }
        val cal2 = Calendar.getInstance().apply { timeInMillis = timestamp2 }
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }
}
