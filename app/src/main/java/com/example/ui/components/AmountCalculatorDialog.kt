package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.util.MoneyUtils
import com.example.ui.i18n.LocalAppStrings
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Exact BigDecimal arithmetic evaluator supporting +, -, *, ×, /, ÷ and Bengali digits.
 */
object AmountCalculatorEngine {

    private fun normalizeExpression(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                in '০'..'৯' -> sb.append(('0'.code + (ch.code - '০'.code)).toChar())
                '×' -> sb.append('*')
                '÷' -> sb.append('/')
                ',', '৳', ' ' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun evaluateExpression(raw: String): BigDecimal? {
        val expr = normalizeExpression(raw)
        if (expr.isBlank()) return null
        return try {
            val parser = Parser(expr)
            val result = parser.parseExpression()
            if (!parser.isAtEnd()) null else result
        } catch (_: Exception) {
            null
        }
    }

    fun formatForAmountInput(value: BigDecimal): String {
        val scaled = value.setScale(2, RoundingMode.HALF_UP)
        val plain = scaled.toPlainString()
        return if (plain.endsWith(".00")) plain.dropLast(3) else plain
    }

    fun evaluateToAmountText(raw: String): String? {
        val result = evaluateExpression(raw) ?: return null
        if (result <= BigDecimal.ZERO) return null
        return formatForAmountInput(result)
    }

    private class Parser(private val input: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= input.length

        private fun peek(): Char? = if (pos < input.length) input[pos] else null

        fun parseExpression(): BigDecimal {
            var left = parseTerm()
            while (true) {
                val op = peek()
                if (op == '+' || op == '-') {
                    pos++
                    val right = parseTerm()
                    left = if (op == '+') left.add(right) else left.subtract(right)
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTerm(): BigDecimal {
            var left = parseFactor()
            while (true) {
                val op = peek()
                if (op == '*' || op == '/') {
                    pos++
                    val right = parseFactor()
                    if (op == '*') {
                        left = left.multiply(right)
                    } else {
                        if (right.compareTo(BigDecimal.ZERO) == 0) {
                            throw ArithmeticException("Division by zero")
                        }
                        left = left.divide(right, 8, RoundingMode.HALF_UP)
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parseFactor(): BigDecimal {
            val ch = peek() ?: throw IllegalArgumentException("Unexpected end")
            if (ch == '+' || ch == '-') {
                pos++
                val inner = parseFactor()
                return if (ch == '-') inner.negate() else inner
            }
            if (ch == '(') {
                pos++
                val inner = parseExpression()
                if (peek() == ')') pos++
                return inner
            }
            val start = pos
            var dotSeen = false
            while (pos < input.length) {
                val c = input[pos]
                if (c.isDigit()) {
                    pos++
                } else if (c == '.' && !dotSeen) {
                    dotSeen = true
                    pos++
                } else {
                    break
                }
            }
            if (start == pos) throw IllegalArgumentException("Expected number at $pos")
            val numStr = input.substring(start, pos)
            if (numStr == ".") throw IllegalArgumentException("Lone dot")
            return BigDecimal(numStr)
        }
    }
}

@Composable
fun AmountCalculatorDialog(
    initialAmountText: String,
    onApplyAmount: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val initialNormalized = remember(initialAmountText) {
        val paisa = MoneyUtils.parseBdtToPaisa(initialAmountText, allowNegative = false)
        if (paisa != null && paisa > 0L) {
            AmountCalculatorEngine.formatForAmountInput(
                BigDecimal.valueOf(paisa).divide(BigDecimal(100))
            )
        } else {
            ""
        }
    }
    var expression by remember { mutableStateOf(initialNormalized) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val evaluatedDecimal = remember(expression) {
        AmountCalculatorEngine.evaluateExpression(expression)
    }
    val evaluatedPaisa = remember(evaluatedDecimal) {
        evaluatedDecimal?.let {
            val formatted = AmountCalculatorEngine.formatForAmountInput(it)
            MoneyUtils.parseBdtToPaisa(formatted, allowNegative = true)
        }
    }

    val appendToken: (String) -> Unit = { token ->
        errorText = null
        val isOp = token in listOf("+", "-", "×", "÷")
        if (isOp) {
            if (expression.isEmpty()) {
                if (token == "-") expression = "-"
            } else {
                val last = expression.last()
                expression = if (last in charArrayOf('+', '-', '×', '÷')) {
                    expression.dropLast(1) + token
                } else {
                    expression + token
                }
            }
        } else if (token == ".") {
            val lastNumber = expression.split('+', '-', '×', '÷').lastOrNull() ?: ""
            if ('.' !in lastNumber) {
                expression += if (lastNumber.isEmpty()) "0." else "."
            }
        } else {
            expression += token
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.calculatorTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                // Display Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = expression.ifEmpty { "0" },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("calc_display")
                        )
                        val previewLine = when {
                            errorText != null -> errorText!!
                            evaluatedPaisa != null -> "= ${MoneyUtils.formatBdt(evaluatedPaisa)}"
                            else -> " "
                        }
                        Text(
                            text = previewLine,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (errorText != null || (evaluatedPaisa != null && evaluatedPaisa <= 0L)) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.testTag("calc_preview")
                        )
                    }
                }

                // Keypad Grid
                val rows = listOf(
                    listOf("C", "⌫", "÷", "×"),
                    listOf("7", "8", "9", "-"),
                    listOf("4", "5", "6", "+"),
                    listOf("1", "2", "3", "=")
                )
                rows.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowKeys.forEach { key ->
                            val isAction = key in listOf("C", "⌫")
                            val isOp = key in listOf("+", "-", "×", "÷", "=")
                            CalcKeyButton(
                                label = key,
                                isHighlighted = isOp,
                                isDanger = isAction,
                                onClick = {
                                    errorText = null
                                    when (key) {
                                        "C" -> expression = ""
                                        "⌫" -> if (expression.isNotEmpty()) expression = expression.dropLast(1)
                                        "=" -> {
                                            val evaluated = AmountCalculatorEngine.evaluateExpression(expression)
                                            if (evaluated == null) {
                                                errorText = strings.calculatorInvalidExprError
                                            } else {
                                                expression = AmountCalculatorEngine.formatForAmountInput(evaluated)
                                            }
                                        }
                                        else -> appendToken(key)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("calc_key_$key")
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CalcKeyButton(
                        label = "0",
                        onClick = { appendToken("0") },
                        modifier = Modifier.weight(1f).testTag("calc_key_0")
                    )
                    CalcKeyButton(
                        label = "00",
                        onClick = { appendToken("00") },
                        modifier = Modifier.weight(1f).testTag("calc_key_00")
                    )
                    CalcKeyButton(
                        label = ".",
                        onClick = { appendToken(".") },
                        modifier = Modifier.weight(1f).testTag("calc_key_dot")
                    )
                    Spacer(modifier = Modifier.weight(1f))
                }

                // Dialog Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(strings.cancelButton)
                    }
                    Button(
                        onClick = {
                            val resultText = AmountCalculatorEngine.evaluateToAmountText(expression)
                            if (resultText == null) {
                                errorText = strings.invalidAmountError
                            } else {
                                onApplyAmount(resultText)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .testTag("calc_apply_button")
                    ) {
                        Text(strings.calculatorApplyButton, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcKeyButton(
    label: String,
    isHighlighted: Boolean = false,
    isDanger: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val container = when {
        isHighlighted -> MaterialTheme.colorScheme.primaryContainer
        isDanger -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val content = when {
        isHighlighted -> MaterialTheme.colorScheme.onPrimaryContainer
        isDanger -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    Button(
        onClick = onClick,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}
