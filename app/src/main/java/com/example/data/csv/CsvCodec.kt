package com.example.data.csv

import com.example.data.local.TransactionEntity
import com.example.domain.model.CategoryCatalog
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyUtils
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

data class CsvParseResult(
    val transactions: List<TransactionEntity>,
    val skippedRows: Int,
    val totalIncomePaisa: Long,
    val totalExpensePaisa: Long
) {
    val netPaisa: Long get() = totalIncomePaisa - totalExpensePaisa
}

object CsvCodec {

    private enum class CsvLayout {
        BENGALI_7_COL,
        ENGLISH_8_COL,
        STANDARD_6_COL
    }

    fun parse(
        inputStream: InputStream,
        customCategories: Set<Pair<String, TransactionType>> = emptySet()
    ): CsvParseResult {
        val text = BufferedReader(InputStreamReader(inputStream, StandardCharsets.UTF_8)).use { it.readText() }
        return parseText(text, customCategories)
    }

    fun parseText(
        rawText: String,
        customCategories: Set<Pair<String, TransactionType>> = emptySet()
    ): CsvParseResult {
        val text = rawText.removePrefix("\uFEFF")
        val records = parseRfc4180Records(text)
        if (records.isEmpty()) {
            return CsvParseResult(emptyList(), 0, 0L, 0L)
        }

        val header = records.first().map { it.trim() }
        val layout = detectLayout(header)
        val hasHeader = isHeaderRow(header)
        val dataRows = if (hasHeader) records.drop(1) else records

        val parsed = ArrayList<TransactionEntity>(dataRows.size)
        var skipped = 0
        var totalIncome = 0L
        var totalExpense = 0L
        val baseTime = 1_700_000_000_000L
        val seenCounts = HashMap<String, Int>(dataRows.size)

        for ((index, cols) in dataRows.withIndex()) {
            val entity = when (layout) {
                CsvLayout.BENGALI_7_COL -> parseBengali7ColRow(cols, baseTime + index, customCategories)
                CsvLayout.ENGLISH_8_COL -> parseEnglish8ColRow(cols, baseTime + index, customCategories)
                CsvLayout.STANDARD_6_COL -> parseStandard6ColRow(cols, baseTime + index, customCategories)
            }
            if (entity != null) {
                val baseKey = "${entity.dateEpochDay}|${entity.type.name}|${entity.category}|${entity.amountPaisa}|${entity.description}|${entity.account}"
                val occ = (seenCounts[baseKey] ?: 0) + 1
                seenCounts[baseKey] = occ
                val deterministicId = deterministicSyncId("$baseKey|$occ")
                val withSyncId = entity.copy(syncId = deterministicId, updatedAt = entity.createdAt)
                parsed.add(withSyncId)
                if (withSyncId.type == TransactionType.INCOME) {
                    totalIncome += withSyncId.amountPaisa
                } else {
                    totalExpense += withSyncId.amountPaisa
                }
            } else {
                // Ignore blank lines and footer totals cleanly without treating them as errors,
                // only count non-footer malformed rows if they have non-empty data
                val first = cols.firstOrNull()?.trim().orEmpty()
                val isFooterOrBlank = cols.all { it.isBlank() } ||
                    first.startsWith("মোট") ||
                    first.startsWith("নিট")
                if (!isFooterOrBlank) {
                    skipped++
                }
            }
        }

        return CsvParseResult(
            transactions = parsed,
            skippedRows = skipped,
            totalIncomePaisa = totalIncome,
            totalExpensePaisa = totalExpense
        )
    }

    private fun deterministicSyncId(key: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(key.toByteArray(StandardCharsets.UTF_8))
        val hex = StringBuilder(24)
        for (i in 0 until 12) {
            val b = digest[i].toInt() and 0xFF
            hex.append(((b ushr 4) and 0xF).toString(16))
            hex.append((b and 0xF).toString(16))
        }
        return "tx_$hex"
    }

    fun export(transactions: List<TransactionEntity>, outputStream: OutputStream) {
        val writer = BufferedWriter(OutputStreamWriter(outputStream, StandardCharsets.UTF_8))
        writer.use { w ->
            w.write("\uFEFF")
            w.write("ক্রমিক নং,তারিখ (DD-MM-YYYY),ধরণ,খাত,বিবরণ,আয় (৳),ব্যয় (৳)")
            w.write("\r\n")

            var totalIncome = 0L
            var totalExpense = 0L

            transactions.forEachIndexed { idx, tx ->
                val serial = (idx + 1).toString()
                val dateStr = DateUtils.formatDisplay(tx.dateEpochDay)
                val typeStr = tx.type.bengaliLabel
                val categoryStr = escapeCsvField(tx.category)
                val descStr = escapeCsvField(tx.description)
                val amountStr = MoneyUtils.formatPlainDecimal(tx.amountPaisa)
                val incomeCell: String
                val expenseCell: String
                if (tx.type == TransactionType.INCOME) {
                    totalIncome += tx.amountPaisa
                    incomeCell = amountStr
                    expenseCell = ""
                } else {
                    totalExpense += tx.amountPaisa
                    incomeCell = ""
                    expenseCell = amountStr
                }

                w.write("$serial,$dateStr,$typeStr,$categoryStr,$descStr,$incomeCell,$expenseCell\r\n")
            }

            val net = totalIncome - totalExpense
            w.write("\r\n")
            w.write("মোট,,,,,${MoneyUtils.formatPlainDecimal(totalIncome)},${MoneyUtils.formatPlainDecimal(totalExpense)}\r\n")
            w.write("নিট ব্যালেন্স,,,,,${MoneyUtils.formatPlainDecimal(net)},\r\n")
            w.flush()
        }
    }

    private fun detectLayout(header: List<String>): CsvLayout {
        val joined = header.joinToString(",").lowercase()
        return when {
            "account" in joined && "currency" in joined -> CsvLayout.ENGLISH_8_COL
            "type" in joined && "category" in joined && "amount" in joined -> CsvLayout.STANDARD_6_COL
            else -> CsvLayout.BENGALI_7_COL
        }
    }

    private fun isHeaderRow(header: List<String>): Boolean {
        val first = header.firstOrNull()?.trim()?.lowercase().orEmpty()
        return first.contains("ক্রমিক") || first == "date" || first.contains("তারিখ")
    }

    private fun isKnownCategory(
        category: String,
        type: TransactionType,
        customCategories: Set<Pair<String, TransactionType>>
    ): Boolean {
        return CategoryCatalog.isValid(category, type) || (category to type) in customCategories
    }

    private fun parseBengali7ColRow(
        cols: List<String>,
        createdAt: Long,
        customCategories: Set<Pair<String, TransactionType>>
    ): TransactionEntity? {
        if (cols.size < 7) return null
        val first = cols[0].trim()
        if (first.isEmpty() || first.startsWith("মোট") || first.startsWith("নিট")) return null

        val date = DateUtils.parseDate(cols[1]) ?: return null
        val type = TransactionType.fromBengaliOrName(cols[2]) ?: return null
        val category = cols[3].trim()
        if (!isKnownCategory(category, type, customCategories)) return null

        val description = cols[4].trim()
        val rawAmount = if (type == TransactionType.INCOME) cols[5] else cols[6]
        val amountPaisa = MoneyUtils.parseBdtToPaisa(rawAmount, allowNegative = false) ?: return null
        if (amountPaisa <= 0L) return null

        return TransactionEntity(
            dateEpochDay = date.epochDay,
            type = type,
            category = category,
            description = description,
            amountPaisa = amountPaisa,
            account = "Cash",
            createdAt = createdAt
        )
    }

    private fun parseEnglish8ColRow(
        cols: List<String>,
        createdAt: Long,
        customCategories: Set<Pair<String, TransactionType>>
    ): TransactionEntity? {
        if (cols.size < 4) return null
        val date = DateUtils.parseDate(cols[0]) ?: return null
        val account = cols.getOrNull(1)?.trim()?.ifEmpty { "Cash" } ?: "Cash"
        val category = cols[2].trim()
        val signedPaisa = MoneyUtils.parseBdtToPaisa(cols[3], allowNegative = true) ?: return null
        if (signedPaisa == 0L) return null

        val catalogType = CategoryCatalog.typeForCategory(category)
            ?: customCategories.firstOrNull { it.first == category }?.second
            ?: return null
        val absPaisa = kotlin.math.abs(signedPaisa)
        val description = cols.getOrNull(7)?.trim() ?: cols.getOrNull(4)?.trim().orEmpty()

        return TransactionEntity(
            dateEpochDay = date.epochDay,
            type = catalogType,
            category = category,
            description = description,
            amountPaisa = absPaisa,
            account = account,
            createdAt = createdAt
        )
    }

    private fun parseStandard6ColRow(
        cols: List<String>,
        createdAt: Long,
        customCategories: Set<Pair<String, TransactionType>>
    ): TransactionEntity? {
        if (cols.size < 5) return null
        val date = DateUtils.parseDate(cols[0]) ?: return null
        val type = TransactionType.fromBengaliOrName(cols[1]) ?: return null
        val category = cols[2].trim()
        if (!isKnownCategory(category, type, customCategories)) return null
        val description = cols[3].trim()
        val amountPaisa = MoneyUtils.parseBdtToPaisa(cols[4], allowNegative = false) ?: return null
        if (amountPaisa <= 0L) return null
        val account = cols.getOrNull(5)?.trim()?.ifEmpty { "Cash" } ?: "Cash"

        return TransactionEntity(
            dateEpochDay = date.epochDay,
            type = type,
            category = category,
            description = description,
            amountPaisa = amountPaisa,
            account = account,
            createdAt = createdAt
        )
    }

    private fun escapeCsvField(field: String): String {
        val needsQuotes = field.contains(',') || field.contains('"') || field.contains('\n') || field.contains('\r')
        if (!needsQuotes) return field
        return "\"${field.replace("\"", "\"\"")}\""
    }

    /**
     * Full RFC 4180 CSV parser supporting multi-line quoted fields and escaped quotes ("").
     */
    private fun parseRfc4180Records(text: String): List<List<String>> {
        val records = ArrayList<List<String>>()
        var currentRow = ArrayList<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0
        val len = text.length

        while (i < len) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < len && text[i + 1] == '"') {
                        currentField.append('"')
                        i += 2
                        continue
                    } else {
                        inQuotes = false
                    }
                } else {
                    currentField.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> {
                        inQuotes = true
                    }
                    ',' -> {
                        currentRow.add(currentField.toString())
                        currentField.setLength(0)
                    }
                    '\r' -> {
                        if (i + 1 < len && text[i + 1] == '\n') {
                            i++
                        }
                        currentRow.add(currentField.toString())
                        currentField.setLength(0)
                        records.add(currentRow)
                        currentRow = ArrayList()
                    }
                    '\n' -> {
                        currentRow.add(currentField.toString())
                        currentField.setLength(0)
                        records.add(currentRow)
                        currentRow = ArrayList()
                    }
                    else -> currentField.append(ch)
                }
            }
            i++
        }

        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            records.add(currentRow)
        }

        return records
    }
}
