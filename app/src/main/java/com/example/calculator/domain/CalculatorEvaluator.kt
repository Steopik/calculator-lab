package com.example.calculator.domain

import kotlin.math.pow

class CalculatorEvaluator {
    fun evaluate(input: String): Double {
        val normalized = input.replace("×", "*").replace("÷", "/").replace("−", "-")
        val tokens = tokenize(normalized)
        val rpn = toRpn(tokens)
        return evalRpn(rpn)
    }

    private fun tokenize(expr: String): List<String> {
        val tokens = mutableListOf<String>()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            when {
                c.isWhitespace() -> i++
                c.isDigit() || c == '.' || (c == '-' && (i == 0 || expr[i - 1] in "(+-*/^")) -> {
                    val start = i
                    i++
                    while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) i++
                    tokens += expr.substring(start, i)
                }
                c in "+*/^()-" -> {
                    tokens += c.toString(); i++
                }
                else -> throw IllegalArgumentException("Unexpected character: $c")
            }
        }
        return tokens
    }

    private fun toRpn(tokens: List<String>): List<String> {
        val output = mutableListOf<String>()
        val stack = ArrayDeque<String>()
        val precedence = mapOf("+" to 1, "-" to 1, "*" to 2, "/" to 2, "^" to 3)
        val rightAssoc = setOf("^")
        for (token in tokens) {
            when {
                token.toDoubleOrNull() != null -> output += token
                token in precedence -> {
                    while (stack.isNotEmpty() && stack.last() in precedence) {
                        val top = stack.last()
                        val shouldPop = if (token in rightAssoc) {
                            precedence.getValue(token) < precedence.getValue(top)
                        } else {
                            precedence.getValue(token) <= precedence.getValue(top)
                        }
                        if (!shouldPop) break
                        output += stack.removeLast()
                    }
                    stack.addLast(token)
                }
                token == "(" -> stack.addLast(token)
                token == ")" -> {
                    while (stack.isNotEmpty() && stack.last() != "(") output += stack.removeLast()
                    if (stack.isEmpty() || stack.removeLast() != "(") throw IllegalArgumentException("Mismatched parentheses")
                }
            }
        }
        while (stack.isNotEmpty()) {
            val top = stack.removeLast()
            if (top == "(" || top == ")") throw IllegalArgumentException("Mismatched parentheses")
            output += top
        }
        return output
    }

    private fun evalRpn(tokens: List<String>): Double {
        val stack = ArrayDeque<Double>()
        for (token in tokens) {
            val number = token.toDoubleOrNull()
            if (number != null) {
                stack.addLast(number)
                continue
            }
            if (stack.size < 2) throw IllegalArgumentException("Invalid expression")
            val b = stack.removeLast()
            val a = stack.removeLast()
            val value = when (token) {
                "+" -> a + b
                "-" -> a - b
                "*" -> a * b
                "/" -> if (b == 0.0) throw ArithmeticException("Division by zero") else a / b
                "^" -> a.pow(b)
                else -> throw IllegalArgumentException("Unknown operator")
            }
            stack.addLast(value)
        }
        if (stack.size != 1) throw IllegalArgumentException("Invalid expression")
        return stack.last()
    }
}
