package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import com.example.data.model.CompanyEntity
import com.example.data.model.CustomerType
import com.example.data.model.PipelineStage
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.io.StringReader
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.zip.ZipInputStream

data class ImportReport(
    val companies: List<CompanyEntity>,
    val unknownStatuses: Int = 0
)

object SpreadsheetImporter {

    internal const val MAX_IMPORT_BYTES = 10L * 1024 * 1024
    internal const val MAX_XLSX_COLUMN_INDEX = 16383

    private const val TOO_LARGE_MESSAGE = "File terlalu besar"
    private const val LEGACY_XLS_MESSAGE =
        "Format Excel lama (.xls) tidak didukung. Simpan file sebagai .xlsx atau .csv lalu coba lagi."

    fun importFromUri(context: Context, uri: Uri): Result<ImportReport> {
        return try {
            val fileName = (getFileName(context, uri) ?: "").lowercase()
            val size = getFileSize(context, uri)
            if (isTooLarge(size)) {
                return Result.failure(Exception(TOO_LARGE_MESSAGE))
            }

            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return Result.failure(Exception("Tidak dapat membuka file yang dipilih"))

            if (isTooLarge(bytes.size.toLong())) {
                return Result.failure(Exception(TOO_LARGE_MESSAGE))
            }
            if (bytes.isEmpty()) {
                return Result.failure(Exception("File kosong"))
            }

            validateFile(bytes, fileName)?.let { return Result.failure(Exception(it)) }

            val rows = if (isZip(bytes)) {
                parseXlsxRows(bytes.inputStream())
            } else {
                parseCsvRows(String(bytes, Charsets.UTF_8))
            }

            convertRowsToCompanies(rows)
        } catch (e: OutOfMemoryError) {
            Result.failure(Exception(TOO_LARGE_MESSAGE))
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Gagal membaca file CSV/Excel"))
        }
    }

    fun importFromCsvText(csvText: String): Result<ImportReport> {
        return try {
            val rows = parseCsvRows(csvText)
            convertRowsToCompanies(rows)
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Gagal memproses teks CSV"))
        }
    }

    internal fun isTooLarge(size: Long?): Boolean = size != null && size > MAX_IMPORT_BYTES

    // Returns an error message, or null when the file is a valid CSV/XLSX.
    internal fun validateFile(bytes: ByteArray, fileName: String): String? {
        if (isZip(bytes)) return null
        if (isLegacyXls(bytes) || fileName.endsWith(".xls")) return LEGACY_XLS_MESSAGE

        val extension = fileName.substringAfterLast('.', "").lowercase()
        return when (extension) {
            "xlsx" -> "File bukan file Excel (.xlsx) yang valid"
            "", "csv", "txt" -> if (looksLikeText(bytes)) null else "File bukan file CSV yang valid"
            else -> "Format file tidak didukung. Gunakan file .csv atau .xlsx"
        }
    }

    private fun isZip(bytes: ByteArray): Boolean = bytes.size >= 4 &&
        bytes[0] == 0x50.toByte() &&
        bytes[1] == 0x4B.toByte() &&
        bytes[2] == 0x03.toByte() &&
        bytes[3] == 0x04.toByte()

    private fun isLegacyXls(bytes: ByteArray): Boolean = bytes.size >= 4 &&
        bytes[0] == 0xD0.toByte() &&
        bytes[1] == 0xCF.toByte() &&
        bytes[2] == 0x11.toByte() &&
        bytes[3] == 0xE0.toByte()

    private fun looksLikeText(bytes: ByteArray): Boolean {
        if (bytes.any { it == 0.toByte() }) return false
        val text = String(bytes, Charsets.UTF_8)
        if (text.isEmpty()) return true
        val replacements = text.count { it == '\uFFFD' }
        return replacements * 100 <= text.length
    }

    private fun getFileSize(context: Context, uri: Uri): Long? {
        if (uri.scheme == "content") {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) return cursor.getLong(idx)
                }
            }
        }
        return uri.path?.let { File(it).takeIf(File::exists)?.length() }
    }

    private fun getFileName(context: Context, uri: Uri): String? {
        if (uri.scheme == "content") {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
        }
        return uri.lastPathSegment
    }

    private fun parseXlsxRows(inputStream: InputStream): List<List<String>> {
        val sharedStrings = mutableListOf<String>()
        var sheetBytes: ByteArray? = null

        ZipInputStream(BufferedInputStream(inputStream)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name
                when {
                    name.equals("xl/sharedStrings.xml", ignoreCase = true) -> {
                        val xmlBytes = zip.readBytes()
                        sharedStrings.addAll(parseSharedStringsXml(xmlBytes.inputStream()))
                    }
                    name.equals("xl/worksheets/sheet1.xml", ignoreCase = true) ||
                        (sheetBytes == null && name.startsWith("xl/worksheets/sheet", ignoreCase = true) && name.endsWith(".xml", ignoreCase = true)) -> {
                        sheetBytes = zip.readBytes()
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val targetSheet = sheetBytes
            ?: throw IllegalStateException("File Excel (.xlsx) tidak memiliki worksheet yang valid")

        return parseWorksheetXml(targetSheet.inputStream(), sharedStrings)
    }

    private fun parseSharedStringsXml(inputStream: InputStream): List<String> {
        val strings = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(InputStreamReader(inputStream, Charsets.UTF_8))

        var eventType = parser.eventType
        var insideSi = false
        var insideT = false
        val currentText = StringBuilder()

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> {
                            insideSi = true
                            currentText.clear()
                        }
                        "t" -> if (insideSi) insideT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (insideSi && insideT) {
                        currentText.append(parser.text ?: "")
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "t" -> insideT = false
                        "si" -> {
                            insideSi = false
                            strings.add(currentText.toString())
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return strings
    }

    private fun parseWorksheetXml(inputStream: InputStream, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(InputStreamReader(inputStream, Charsets.UTF_8))

        var eventType = parser.eventType
        var currentRow = mutableMapOf<Int, String>()
        var insideRow = false
        var insideCell = false
        var cellType = ""
        var cellColIndex = -1
        var insideV = false
        var insideInlineT = false
        val cellText = StringBuilder()

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> {
                            insideRow = true
                            currentRow = mutableMapOf()
                        }
                        "c" -> if (insideRow) {
                            insideCell = true
                            cellType = parser.getAttributeValue(null, "t") ?: ""
                            val ref = parser.getAttributeValue(null, "r") ?: ""
                            cellColIndex = if (ref.isNotEmpty()) {
                                columnRefToIndex(ref)
                            } else {
                                (currentRow.keys.maxOrNull() ?: -1) + 1
                            }
                            cellText.clear()
                        }
                        "v" -> if (insideCell) {
                            insideV = true
                            cellText.clear()
                        }
                        "t" -> if (insideCell && cellType == "inlineStr") {
                            insideInlineT = true
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    if (insideCell && (insideV || insideInlineT)) {
                        cellText.append(parser.text ?: "")
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "v" -> insideV = false
                        "t" -> insideInlineT = false
                        "c" -> {
                            if (insideCell && cellColIndex in 0..MAX_XLSX_COLUMN_INDEX) {
                                val raw = cellText.toString().trim()
                                val resolved = if (cellType == "s") {
                                    val idx = raw.toIntOrNull()
                                    if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else raw
                                } else {
                                    raw
                                }
                                currentRow[cellColIndex] = resolved
                            }
                            insideCell = false
                        }
                        "row" -> {
                            if (insideRow && currentRow.isNotEmpty()) {
                                val maxCol = currentRow.keys.maxOrNull() ?: 0
                                val list = MutableList(maxCol + 1) { col -> currentRow[col] ?: "" }
                                if (list.any { it.isNotBlank() }) {
                                    rows.add(list)
                                }
                            }
                            insideRow = false
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return rows
    }

    // Excel has 16,384 columns (A..XFD); anything outside is treated as an invalid cell.
    internal fun columnRefToIndex(cellRef: String): Int {
        var col = 0L
        for (ch in cellRef) {
            val digit = when {
                ch in 'A'..'Z' -> ch - 'A' + 1
                ch in 'a'..'z' -> ch - 'a' + 1
                else -> break
            }
            col = col * 26 + digit
            if (col > MAX_XLSX_COLUMN_INDEX + 1L) return -1
        }
        if (col <= 0L) return -1
        return (col - 1).toInt()
    }

    private fun parseCsvRows(rawText: String): List<List<String>> {
        val cleaned = rawText.removePrefix("\uFEFF").trim()
        if (cleaned.isEmpty()) return emptyList()

        val lines = readLogicalCsvLines(cleaned)
        if (lines.isEmpty()) return emptyList()

        // Auto-detect delimiter from first non-empty line (support ',', ';', and '\t')
        val sampleLine = lines.first()
        val delimiter = detectDelimiter(sampleLine)

        return lines.map { parseCsvLine(it, delimiter) }.filter { row -> row.any { it.isNotBlank() } }
    }

    private fun readLogicalCsvLines(text: String): List<String> {
        val lines = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        val reader = BufferedReader(StringReader(text))

        var chInt = reader.read()
        while (chInt != -1) {
            val ch = chInt.toChar()
            when {
                ch == '"' -> {
                    inQuotes = !inQuotes
                    current.append(ch)
                }
                (ch == '\n' || ch == '\r') && !inQuotes -> {
                    if (ch == '\r') {
                        reader.mark(1)
                        val next = reader.read()
                        if (next != '\n'.code && next != -1) {
                            reader.reset()
                        }
                    }
                    val line = current.toString()
                    if (line.isNotBlank()) lines.add(line)
                    current.clear()
                }
                else -> current.append(ch)
            }
            chInt = reader.read()
        }
        if (inQuotes) {
            throw IllegalArgumentException("Tanda kutip tidak berpasangan di dalam file CSV")
        }
        if (current.isNotBlank()) {
            lines.add(current.toString())
        }
        return lines
    }

    private fun detectDelimiter(line: String): Char {
        var commas = 0
        var semicolons = 0
        var tabs = 0
        var inQuotes = false

        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                !inQuotes && ch == ',' -> commas++
                !inQuotes && ch == ';' -> semicolons++
                !inQuotes && ch == '\t' -> tabs++
            }
        }

        return when {
            semicolons > commas && semicolons >= tabs -> ';'
            tabs > commas && tabs > semicolons -> '\t'
            else -> ','
        }
    }

    private fun parseCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString().trim())
        return result
    }

    private fun convertRowsToCompanies(rows: List<List<String>>): Result<ImportReport> {
        if (rows.isEmpty()) {
            return Result.failure(Exception("Tidak ada data baris di dalam file"))
        }

        val firstRow = rows.first()
        val headerMap = detectHeaderIndices(firstRow)
        val hasHeader = headerMap != null
        val dataRows = if (hasHeader) rows.drop(1) else rows

        if (hasHeader && headerMap!!.name == -1) {
            return Result.failure(
                Exception("Kolom wajib tidak ditemukan: Nama PT. Pastikan file memiliki kolom Nama PT.")
            )
        }

        if (dataRows.isEmpty()) {
            return Result.failure(Exception("File hanya berisi header tanpa baris data"))
        }

        val imported = mutableListOf<CompanyEntity>()
        var unknownStatuses = 0
        for (cols in dataRows) {
            if (cols.all { it.isBlank() }) continue

            val mapped = if (headerMap != null) {
                mapByHeader(cols, headerMap)
            } else {
                mapPositional(cols)
            }

            if (mapped.company.name.isNotBlank()) {
                imported.add(mapped.company)
                if (mapped.unknownStatus) unknownStatuses++
            }
        }

        return if (imported.isNotEmpty()) {
            Result.success(ImportReport(imported, unknownStatuses))
        } else {
            Result.failure(Exception("Data perusahaan tidak valid atau nama PT kosong"))
        }
    }

    private data class ColumnIndices(
        val id: Int = -1,
        val name: Int = -1,
        val type: Int = -1,
        val pic: Int = -1,
        val email: Int = -1,
        val phone: Int = -1,
        val address: Int = -1,
        val industry: Int = -1,
        val status: Int = -1,
        val dealValue: Int = -1,
        val website: Int = -1,
        val notes: Int = -1,
        val date: Int = -1
    )

    private data class MappedRow(
        val company: CompanyEntity,
        val unknownStatus: Boolean
    )

    // Specific columns are matched first so "Email Perusahaan" is not mistaken for the name column.
    private fun detectHeaderIndices(headerRow: List<String>): ColumnIndices? {
        var id = -1
        var name = -1
        var type = -1
        var pic = -1
        var email = -1
        var phone = -1
        var address = -1
        var industry = -1
        var status = -1
        var dealValue = -1
        var website = -1
        var notes = -1
        var date = -1

        headerRow.forEachIndexed { idx, raw ->
            val h = raw.lowercase().trim()
            when {
                h == "id" || h == "no" || h == "nomor" -> if (id == -1) id = idx
                h.contains("tipe") || h.contains("type") || h.contains("kategori") || h.contains("pelanggan") ->
                    if (type == -1) type = idx
                h.contains("pic") || h.contains("purchasing") || h.contains("kontak") || h.contains("contact") ->
                    if (pic == -1) pic = idx
                h.contains("email") || h.contains("e-mail") || h.contains("surel") ->
                    if (email == -1) email = idx
                h.contains("telp") || h.contains("telepon") || h.contains("phone") || h.contains("hp") || h == "wa" ->
                    if (phone == -1) phone = idx
                h.contains("alamat") || h.contains("address") || h.contains("lokasi") ->
                    if (address == -1) address = idx
                h.contains("industri") || h.contains("industry") || h.contains("bidang") || h.contains("sektor") ->
                    if (industry == -1) industry = idx
                h.contains("status") || h.contains("progres") || h.contains("progress") || h.contains("tahap") || h.contains("stage") ->
                    if (status == -1) status = idx
                h.contains("nilai") || h.contains("deal") || h.contains("value") || h.contains("nominal") || h.contains("harga") ->
                    if (dealValue == -1) dealValue = idx
                h.contains("web") || h.contains("url") || h.contains("situs") || h.contains("link") ->
                    if (website == -1) website = idx
                h.contains("catatan") || h.contains("note") || h.contains("keterangan") ->
                    if (notes == -1) notes = idx
                h.contains("tanggal") || h.contains("tgl") || h.contains("date") || h.contains("update") ->
                    if (date == -1) date = idx
                h.contains("nama") || h.contains("perusahaan") || h.contains("company") || h == "pt" || h.contains("usaha") ->
                    if (name == -1) name = idx
            }
        }

        val matchedCount = listOf(name, type, pic, email, phone, address, industry, status, website, notes, date)
            .count { it != -1 }
        return if (matchedCount >= 1) {
            ColumnIndices(id, name, type, pic, email, phone, address, industry, status, dealValue, website, notes, date)
        } else {
            null
        }
    }

    private fun mapByHeader(cols: List<String>, map: ColumnIndices): MappedRow {
        fun col(idx: Int): String = if (idx in cols.indices) cols[idx].trim() else ""

        val nameVal = col(map.name)
        val typeVal = col(map.type).let { if (it.isNotBlank()) CustomerType.fromString(it).name else CustomerType.CALON_CUSTOMER.name }
        val picVal = col(map.pic)
        val emailVal = col(map.email)
        val phoneVal = col(map.phone)
        val addressVal = col(map.address)
        val industryVal = col(map.industry).ifBlank { "Manufaktur & Fabrikasi" }
        val statusRaw = col(map.status)
        val dealVal = col(map.dealValue).filter { it.isDigit() }.toLongOrNull() ?: 0L
        val websiteVal = col(map.website)
        val notesVal = col(map.notes)

        return MappedRow(
            company = CompanyEntity(
                name = nameVal,
                customerType = typeVal,
                picName = picVal,
                email = emailVal,
                phone = phoneVal,
                address = addressVal,
                industry = industryVal,
                status = statusFromRaw(statusRaw).name,
                dealValue = dealVal,
                website = websiteVal,
                notes = notesVal,
                scheduledDate = parseDateOrToday(col(map.date))
            ),
            unknownStatus = statusRaw.isNotBlank() && PipelineStage.fromStringOrNull(statusRaw) == null
        )
    }

    private fun mapPositional(cols: List<String>): MappedRow {
        // Support 12-column export format (starts with numeric ID) or 11-column format (starts with Nama PT)
        val startsWithId = cols.size >= 3 && cols[0].all { it.isDigit() } && cols[0].isNotEmpty()
        val offset = if (startsWithId) 1 else 0

        val nameVal = cols.getOrNull(offset)?.trim().orEmpty()
        val typeVal = cols.getOrNull(offset + 1)?.let { CustomerType.fromString(it).name } ?: CustomerType.CALON_CUSTOMER.name
        val picVal = cols.getOrNull(offset + 2)?.trim().orEmpty()
        val emailVal = cols.getOrNull(offset + 3)?.trim().orEmpty()
        val phoneVal = cols.getOrNull(offset + 4)?.trim().orEmpty()
        val addressVal = cols.getOrNull(offset + 5)?.trim().orEmpty()
        val industryVal = cols.getOrNull(offset + 6)?.trim()?.ifBlank { "Manufaktur & Fabrikasi" } ?: "Manufaktur & Fabrikasi"
        val statusRaw = cols.getOrNull(offset + 7)?.trim().orEmpty()
        val dealVal = cols.getOrNull(offset + 8)?.filter { it.isDigit() }?.toLongOrNull() ?: 0L
        val websiteVal = cols.getOrNull(offset + 9)?.trim().orEmpty()
        val notesVal = cols.getOrNull(offset + 10)?.trim().orEmpty()

        return MappedRow(
            company = CompanyEntity(
                name = nameVal,
                customerType = typeVal,
                picName = picVal,
                email = emailVal,
                phone = phoneVal,
                address = addressVal,
                industry = industryVal,
                status = statusFromRaw(statusRaw).name,
                dealValue = dealVal,
                website = websiteVal,
                notes = notesVal,
                scheduledDate = System.currentTimeMillis()
            ),
            unknownStatus = statusRaw.isNotBlank() && PipelineStage.fromStringOrNull(statusRaw) == null
        )
    }

    private fun statusFromRaw(raw: String): PipelineStage {
        if (raw.isBlank()) return PipelineStage.KONTAK_AWAL
        return PipelineStage.fromStringOrNull(raw) ?: PipelineStage.BELUM_DIHUBUNGI
    }

    internal fun parseDateOrToday(value: String, now: Long = System.currentTimeMillis()): Long {
        val text = value.trim()
        if (text.isEmpty()) return now
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val position = ParsePosition(0)
        val date = format.parse(text, position)
        return if (date != null && position.index == text.length) date.time else now
    }

    internal fun dedupeKey(name: String, email: String): String =
        "${name.trim().lowercase()}|${email.trim().lowercase()}"

    internal fun filterDuplicates(
        companies: List<CompanyEntity>,
        existingKeys: Set<String>
    ): Pair<List<CompanyEntity>, Int> {
        val seen = existingKeys.toMutableSet()
        val kept = mutableListOf<CompanyEntity>()
        var skipped = 0
        for (company in companies) {
            if (seen.add(dedupeKey(company.name, company.email))) {
                kept.add(company)
            } else {
                skipped++
            }
        }
        return kept to skipped
    }
}
