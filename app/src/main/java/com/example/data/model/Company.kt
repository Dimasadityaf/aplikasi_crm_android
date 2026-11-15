package com.example.data.model

import androidx.compose.ui.graphics.Color
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.ui.theme.*

enum class CustomerType(val label: String) {
    CALON_CUSTOMER("Calon Customer"),
    CUSTOMER("Customer");

    companion object {
        fun fromString(value: String): CustomerType {
            return entries.find { it.name.equals(value, ignoreCase = true) || it.label.equals(value, ignoreCase = true) }
                ?: CALON_CUSTOMER
        }
    }
}

enum class PipelineStage(
    val label: String,
    val progress: Float,
    val percentage: Int,
    val milestone: String
) {
    BELUM_DIHUBUNGI("Belum Dihubungi", 0.05f, 5, "Tahap 0: Lead"),
    KONTAK_AWAL("Kontak Awal", 0.20f, 20, "Tahap 1: Pengenalan"),
    PENAWARAN_TERKIRIM("Penawaran Terkirim", 0.40f, 40, "Tahap 2: Proposal"),
    FOLLOW_UP("Follow-Up", 0.60f, 60, "Tahap 3: Klarifikasi"),
    NEGOSIASI("Negosiasi", 0.80f, 80, "Tahap 4: Negosiasi Harga"),
    DEAL("Deal / Closing", 1.0f, 100, "Tahap 5: Closing PO / Kontrak"),
    HOLD("Hold / Batal", 0.0f, 0, "Tahap: Ditunda / Hold");

    companion object {
        private val aliases: Map<String, PipelineStage> = mapOf(
            "closing" to DEAL,
            "closed" to DEAL,
            "prospek" to BELUM_DIHUBUNGI,
            "prospect" to BELUM_DIHUBUNGI,
            "lead" to BELUM_DIHUBUNGI,
            "tidak dihubungi" to BELUM_DIHUBUNGI,
            "fu" to FOLLOW_UP,
            "penawaran" to PENAWARAN_TERKIRIM,
            "proposal" to PENAWARAN_TERKIRIM,
            "kontak" to KONTAK_AWAL,
            "contact" to KONTAK_AWAL,
            "negosiasi harga" to NEGOSIASI,
            "batal" to HOLD,
            "cancel" to HOLD,
            "ditunda" to HOLD
        )

        fun fromStringOrNull(value: String?): PipelineStage? {
            val key = normalize(value ?: return null)
            if (key.isEmpty()) return null
            entries.firstOrNull { normalize(it.name) == key || normalize(it.label) == key }?.let { return it }
            return aliases[key]
        }

        fun fromString(value: String): PipelineStage = fromStringOrNull(value) ?: BELUM_DIHUBUNGI

        // "Follow-Up", "follow up", " FOLLOW_UP " all become "follow up"
        private fun normalize(value: String): String =
            value.trim().lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
    }
}

@Entity(tableName = "companies")
data class CompanyEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val customerType: String = CustomerType.CALON_CUSTOMER.name,
    val picName: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val industry: String = "Manufaktur",
    val status: String = PipelineStage.KONTAK_AWAL.name,
    val website: String = "",
    val notes: String = "",
    val dealValue: Long = 0L,
    val scheduledDate: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
) {
    val stage: PipelineStage
        get() = PipelineStage.fromString(status)

    val type: CustomerType
        get() = CustomerType.fromString(customerType)
}

val SampleIndustries = listOf(
    "Manufaktur & Fabrikasi",
    "Logistik & Ekspedisi",
    "FMCG & Distribusi",
    "Otomotif & Sparepart",
    "Tekstil & Garmen",
    "IT & Telekomunikasi",
    "Makanan & Minuman (F&B)",
    "Kimia & Farmasi",
    "Konstruksi & Properti",
    "Pertambangan & Energi",
    "Percetakan & Kemasan",
    "Jasa Keuangan & Asuransi"
)
