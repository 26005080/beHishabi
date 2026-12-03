package com.example

import com.example.data.csv.CsvCodec
import com.example.domain.model.CategoryCatalog
import com.example.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

class CsvTotalsTest {

    @Test
    fun `csv parser parses all 24 exact categories and computes exact paisa totals`() {
        val sampleCsv = buildString {
            appendLine("Date,Type,Category,Description,Amount,Account")
            appendLine("01/08/2025,Income,Salary,August salary,\"35,000.50\",Bank")
            appendLine("05/08/2025,Income,Bonus,Project bonus,5000,Bank")
            appendLine("10/08/2025,Income,Savings,Interest credit,1250.25,Bank")
            appendLine("15/08/2025,Income,Bill,Internet reimbursement,1200,Cash")
            CategoryCatalog.expenseCategories.forEachIndexed { idx, cat ->
                val day = ((idx % 28) + 1).toString().padStart(2, '0')
                val amount = "${(idx + 1) * 100}.50"
                appendLine("$day/08/2025,Expense,$cat,Sample $idx,$amount,Cash")
            }
        }

        val result = CsvCodec.parse(ByteArrayInputStream(sampleCsv.toByteArray(StandardCharsets.UTF_8)))

        assertEquals(0, result.skippedRows)
        assertEquals(24, result.transactions.size)

        val incomeEntries = result.transactions.filter { it.type == TransactionType.INCOME }
        val expenseEntries = result.transactions.filter { it.type == TransactionType.EXPENSE }

        assertEquals(4, incomeEntries.size)
        assertEquals(20, expenseEntries.size)

        // Income = 35000.50 + 5000.00 + 1250.25 + 1200.00 = 42450.75 -> 4245075 paisa
        assertEquals(4_245_075L, result.totalIncomePaisa)
        // Expense = sum_{k=1..20} (100*k + 0.50) = 21000.00 + 10.00 = 21010.00 -> 2101000 paisa
        assertEquals(2_101_000L, result.totalExpensePaisa)
        assertEquals(2_144_075L, result.netPaisa)

        assertEquals(24, CategoryCatalog.allCategories.size)
        assertEquals(4, CategoryCatalog.incomeCategories.size)
        assertEquals(20, CategoryCatalog.expenseCategories.size)
    }

    @Test
    fun `csv export and re-import round-trip preserves exact totals`() {
        val sampleCsv = """
            Date,Type,Category,Description,Amount,Account
            01/12/2026,Income,Salary,Monthly salary,"45,250.75",Bank
            02/12/2026,Expense,দৈনিক বাজার,মাছ ও সবজি,845.25,Cash
            03/12/2026,Expense,বাসা ভাড়া,ডিসেম্বর ভাড়া,15000,Bank
        """.trimIndent()

        val original = CsvCodec.parse(ByteArrayInputStream(sampleCsv.toByteArray(StandardCharsets.UTF_8)))
        assertEquals(3, original.transactions.size)
        assertEquals(4_525_075L, original.totalIncomePaisa)
        assertEquals(1_584_525L, original.totalExpensePaisa)

        val out = ByteArrayOutputStream()
        CsvCodec.export(original.transactions, out)

        val reparsed = CsvCodec.parse(ByteArrayInputStream(out.toByteArray()))
        assertEquals(original.transactions.size, reparsed.transactions.size)
        assertEquals(original.totalIncomePaisa, reparsed.totalIncomePaisa)
        assertEquals(original.totalExpensePaisa, reparsed.totalExpensePaisa)
        assertEquals(original.netPaisa, reparsed.netPaisa)
    }
}
