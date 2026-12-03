package com.example.domain.model

enum class TransactionType(val bengaliLabel: String) {
    INCOME("আয়"),
    EXPENSE("ব্যয়");

    companion object {
        fun fromBengaliOrName(raw: String): TransactionType? {
            val trimmed = raw.trim()
            return when (trimmed) {
                "আয়", "INCOME", "Income", "income" -> INCOME
                "ব্যয়", "EXPENSE", "Expense", "expense" -> EXPENSE
                else -> null
            }
        }
    }
}

data class CategoryInfo(
    val name: String,
    val type: TransactionType
)

/**
 * Exact 24 categories (4 income + 20 expense).
 * Do not add, remove, rename, or merge any category.
 */
object CategoryCatalog {

    val incomeCategories: List<String> = listOf(
        "Salary",
        "Bonus",
        "Savings",
        "Bill"
    )

    val expenseCategories: List<String> = listOf(
        "দৈনিক বাজার",
        "ব্যক্তিগত খরচ",
        "যাতায়াত",
        "আনুষাঙ্গিক সাংসারিক",
        "বাহিরের খাবার ও ট্রান্সপোর্ট",
        "গ্রামের বাড়ি",
        "স্বাস্থ্",
        "গিফট",
        "সকল বিল",
        "পড়ালেখা",
        "ফলমূল",
        "বাসা ভাড়া",
        "কেনাকাটা",
        "লস",
        "ডিপিএস",
        "ধার পরিশোধ",
        "পার্সোনাল সেভিংস",
        "বিনোদন",
        "ধার প্রদান",
        "ঈদ"
    )

    val allCategories: List<CategoryInfo> =
        incomeCategories.map { CategoryInfo(it, TransactionType.INCOME) } +
            expenseCategories.map { CategoryInfo(it, TransactionType.EXPENSE) }

    private val incomeSet: Set<String> = incomeCategories.toSet()
    private val expenseSet: Set<String> = expenseCategories.toSet()

    fun categoriesFor(type: TransactionType): List<String> = when (type) {
        TransactionType.INCOME -> incomeCategories
        TransactionType.EXPENSE -> expenseCategories
    }

    fun isValid(name: String, type: TransactionType): Boolean = when (type) {
        TransactionType.INCOME -> name in incomeSet
        TransactionType.EXPENSE -> name in expenseSet
    }

    fun typeForCategory(name: String): TransactionType? = when (name) {
        in incomeSet -> TransactionType.INCOME
        in expenseSet -> TransactionType.EXPENSE
        else -> null
    }
}
