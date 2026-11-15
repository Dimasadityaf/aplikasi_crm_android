package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.CompanyDao
import com.example.data.model.CompanyEntity
import com.example.data.repository.ImportReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

data class ImportSummary(
    val imported: Int,
    val skippedDuplicates: Int,
    val unknownStatuses: Int
)

class CrmRepository(private val companyDao: CompanyDao) {
    val allCompanies: Flow<List<CompanyEntity>> = companyDao.getAllCompanies()

    suspend fun getCompanyById(id: Long): CompanyEntity? = companyDao.getCompanyById(id)

    suspend fun insert(company: CompanyEntity): Long = companyDao.insertCompany(company)

    suspend fun insertAll(companies: List<CompanyEntity>) = companyDao.insertCompanies(companies)

    suspend fun update(company: CompanyEntity) = companyDao.updateCompany(company)

    suspend fun delete(company: CompanyEntity) = companyDao.deleteCompany(company)

    suspend fun deleteById(id: Long) = companyDao.deleteCompanyById(id)

    suspend fun clearAll() = companyDao.deleteAllCompanies()

    fun exportToCsv(companies: List<CompanyEntity>): String {
        val builder = StringBuilder()
        // UTF-8 BOM so Microsoft Excel opens Indonesian characters & columns cleanly
        builder.append('\uFEFF')
        builder.append("ID,Nama PT,Tipe Pelanggan,PIC Purchasing,Email,Telepon,Alamat,Industri,Status Progres,Nilai Penawaran (IDR),Website,Catatan\n")

        for (c in companies) {
            builder.append(escapeCsv(c.id.toString())).append(",")
            builder.append(escapeCsv(c.name)).append(",")
            builder.append(escapeCsv(c.type.label)).append(",")
            builder.append(escapeCsv(c.picName)).append(",")
            builder.append(escapeCsv(c.email)).append(",")
            builder.append(escapeCsv(c.phone)).append(",")
            builder.append(escapeCsv(c.address)).append(",")
            builder.append(escapeCsv(c.industry)).append(",")
            builder.append(escapeCsv(c.stage.label)).append(",")
            builder.append(escapeCsv(c.dealValue.toString())).append(",")
            builder.append(escapeCsv(c.website)).append(",")
            builder.append(escapeCsv(c.notes)).append("\n")
        }
        return builder.toString()
    }

    suspend fun importFromUri(context: Context, uri: Uri): Result<ImportSummary> = withContext(Dispatchers.IO) {
        SpreadsheetImporter.importFromUri(context, uri).mapCatching { insertNew(it) }
    }

    suspend fun importFromCsv(csvText: String): Result<ImportSummary> = withContext(Dispatchers.IO) {
        SpreadsheetImporter.importFromCsvText(csvText).mapCatching { insertNew(it) }
    }

    private suspend fun insertNew(report: ImportReport): ImportSummary {
        val existingKeys = companyDao.getAllCompaniesOnce()
            .map { SpreadsheetImporter.dedupeKey(it.name, it.email) }
            .toSet()
        val (newCompanies, skipped) = SpreadsheetImporter.filterDuplicates(report.companies, existingKeys)
        companyDao.insertCompanies(newCompanies)
        return ImportSummary(
            imported = newCompanies.size,
            skippedDuplicates = skipped,
            unknownStatuses = report.unknownStatuses
        )
    }

    private fun escapeCsv(value: String): String {
        var str = value.replace("\"", "\"\"")
        if (str.isNotEmpty() && str[0] in "=+-@\t\r") {
            str = "'$str"
        }
        if (str.contains(",") || str.contains("\n") || str.contains("\r") || str.contains("\"")) {
            str = "\"$str\""
        }
        return str
    }
}
