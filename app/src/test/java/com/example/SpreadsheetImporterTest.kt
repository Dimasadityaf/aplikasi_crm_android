package com.example

import com.example.data.model.CompanyEntity
import com.example.data.model.PipelineStage
import com.example.data.repository.SpreadsheetImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

class SpreadsheetImporterTest {

    // --- 1. Format file ---

    @Test
    fun pdfFile_isRejected() {
        val bytes = "%PDF-1.4\n%\u00E2\u00E3\u00CF\u00D3\n".toByteArray()
        val error = SpreadsheetImporter.validateFile(bytes, "laporan.pdf")
        assertNotNull(error)
        assertTrue(error!!.contains("tidak didukung"))
    }

    @Test
    fun xlsxExtensionWithoutZipMagic_isRejected() {
        val error = SpreadsheetImporter.validateFile("bukan excel".toByteArray(), "data.xlsx")
        assertNotNull(error)
        assertTrue(error!!.contains("bukan file Excel"))
    }

    @Test
    fun xlsxWithZipMagic_isAccepted() {
        val zipBytes = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00)
        assertNull(SpreadsheetImporter.validateFile(zipBytes, "data.xlsx"))
    }

    @Test
    fun plainCsv_isAccepted() {
        val bytes = "Nama PT,Email\nPT Maju,maju@x.com".toByteArray()
        assertNull(SpreadsheetImporter.validateFile(bytes, "data.csv"))
    }

    @Test
    fun csvWithBinaryContent_isRejected() {
        val bytes = byteArrayOf(0x4E, 0x00, 0x00, 0x42)
        val error = SpreadsheetImporter.validateFile(bytes, "data.csv")
        assertNotNull(error)
        assertTrue(error!!.contains("bukan file CSV"))
    }

    // --- 2. Batas ukuran ---

    @Test
    fun fileOver10Mb_isRejected() {
        assertTrue(SpreadsheetImporter.isTooLarge(10L * 1024 * 1024 + 1))
        assertFalse(SpreadsheetImporter.isTooLarge(10L * 1024 * 1024))
        assertFalse(SpreadsheetImporter.isTooLarge(null))
    }

    // --- 3. Indeks kolom XLSX ---

    @Test
    fun xlsxColumnIndex_isLimitedTo16383() {
        assertEquals(0, SpreadsheetImporter.columnRefToIndex("A1"))
        assertEquals(1, SpreadsheetImporter.columnRefToIndex("B1"))
        assertEquals(16383, SpreadsheetImporter.columnRefToIndex("XFD1"))
        assertEquals(-1, SpreadsheetImporter.columnRefToIndex("XFE1"))
        assertEquals(-1, SpreadsheetImporter.columnRefToIndex("ZZZZZZZZZZ1"))
    }

    // --- 4. Kolom nama wajib ---

    @Test
    fun headerWithoutNameColumn_failsWithMissingColumnMessage() {
        val result = SpreadsheetImporter.importFromCsvText("Email,Telepon\na@b.com,0812345678")
        assertTrue(result.isFailure)
        val message = result.exceptionOrNull()?.message.orEmpty()
        assertTrue(message.contains("Nama PT"))
    }

    @Test
    fun nameIsNotGuessedFromEmailPerusahaanColumn() {
        val csv = "Nama PT,Email Perusahaan\nPT Maju,maju@x.com"
        val report = SpreadsheetImporter.importFromCsvText(csv).getOrThrow()
        assertEquals(1, report.companies.size)
        assertEquals("PT Maju", report.companies[0].name)
        assertEquals("maju@x.com", report.companies[0].email)
    }

    // --- 5. Normalisasi status + alias ---

    @Test
    fun statusIsNormalizedAndAliased() {
        assertEquals(PipelineStage.FOLLOW_UP, PipelineStage.fromStringOrNull("Follow Up"))
        assertEquals(PipelineStage.FOLLOW_UP, PipelineStage.fromStringOrNull(" follow-up "))
        assertEquals(PipelineStage.FOLLOW_UP, PipelineStage.fromStringOrNull("FOLLOW_UP"))
        assertEquals(PipelineStage.DEAL, PipelineStage.fromStringOrNull("Closing"))
        assertEquals(PipelineStage.BELUM_DIHUBUNGI, PipelineStage.fromStringOrNull("Prospek"))
        assertNull(PipelineStage.fromStringOrNull("Misterius"))
        assertEquals(PipelineStage.BELUM_DIHUBUNGI, PipelineStage.fromString("Misterius"))
    }

    @Test
    fun unknownStatus_isCountedAndReported() {
        val csv = "Nama PT,Status\nPT A,Misterius\nPT B,Follow Up"
        val report = SpreadsheetImporter.importFromCsvText(csv).getOrThrow()
        assertEquals(2, report.companies.size)
        assertEquals(1, report.unknownStatuses)
        assertEquals(PipelineStage.BELUM_DIHUBUNGI.name, report.companies[0].status)
        assertEquals(PipelineStage.FOLLOW_UP.name, report.companies[1].status)
    }

    // --- 6. Tanggal Update ---

    @Test
    fun dateColumn_isParsedToScheduledDate() {
        val expected = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse("2024-05-01")!!.time
        val csv = "Nama PT,Tanggal Update\nPT A,2024-05-01"
        val report = SpreadsheetImporter.importFromCsvText(csv).getOrThrow()
        assertEquals(expected, report.companies[0].scheduledDate)
    }

    @Test
    fun invalidOrEmptyDate_fallsBackToToday() {
        val now = 1_700_000_000_000L
        assertEquals(now, SpreadsheetImporter.parseDateOrToday("", now))
        assertEquals(now, SpreadsheetImporter.parseDateOrToday("2024-13-40", now))
        assertEquals(now, SpreadsheetImporter.parseDateOrToday("01-05-2024", now))
        val valid = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse("2024-05-01")!!.time
        assertEquals(valid, SpreadsheetImporter.parseDateOrToday("2024-05-01", now))
    }

    // --- 7. Duplikat ---

    @Test
    fun duplicatesInFile_areSkipped() {
        val a = CompanyEntity(name = "PT A", email = "a@x.com")
        val b = CompanyEntity(name = " pt a ", email = "A@X.COM")
        val (kept, skipped) = SpreadsheetImporter.filterDuplicates(listOf(a, b), emptySet())
        assertEquals(1, kept.size)
        assertEquals(1, skipped)
    }

    @Test
    fun duplicatesAgainstExistingData_areSkipped() {
        val a = CompanyEntity(name = "PT A", email = "a@x.com")
        val existing = setOf(SpreadsheetImporter.dedupeKey("PT A", "a@x.com"))
        val (kept, skipped) = SpreadsheetImporter.filterDuplicates(listOf(a), existing)
        assertEquals(0, kept.size)
        assertEquals(1, skipped)
    }

    // --- 8. Tanda kutip tidak berpasangan ---

    @Test
    fun unbalancedQuote_failsInsteadOfMergingRestOfFile() {
        val csv = "Nama PT,Email\n\"PT Maju,maju@x.com"
        val result = SpreadsheetImporter.importFromCsvText(csv)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("Tanda kutip"))
    }

    // --- Perilaku yang dipertahankan ---

    @Test
    fun emptyInput_isStillRejected() {
        val result = SpreadsheetImporter.importFromCsvText("")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("Tidak ada data"))
    }

    @Test
    fun headerOnly_isStillRejected() {
        val result = SpreadsheetImporter.importFromCsvText("Nama PT")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("header"))
    }

    @Test
    fun duplicateIdsInFile_areSafe() {
        val csv = "ID,Nama PT\n1,PT A\n1,PT B"
        val report = SpreadsheetImporter.importFromCsvText(csv).getOrThrow()
        assertEquals(2, report.companies.size)
        assertTrue(report.companies.all { it.id == 0L })
    }
}
