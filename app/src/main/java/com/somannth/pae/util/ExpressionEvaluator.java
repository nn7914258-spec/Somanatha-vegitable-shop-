package com.somannth.pae.util;

/**
 * Safe recursive-descent arithmetic expression evaluator supporting +, -, *, /, parentheses, and decimals.
 */
public final class ExpressionEvaluator {

    private final String expr;
    private int pos = -1;
    private int ch;

    private ExpressionEvaluator(String expr) {
        this.expr = expr;
    }

    public static double evaluate(String input) {
        if (input == null) {
            throw new IllegalArgumentException("Empty expression");
        }
        String sanitized = input.replace('×', '*').replace('÷', '/').trim();
        if (sanitized.isEmpty()) {
            throw new IllegalArgumentException("Empty expression");
        }
        if (!sanitized.matches("^[0-9+\\-*/().\\s]+$")) {
            throw new IllegalArgumentException("Invalid characters");
        }
        ExpressionEvaluator evaluator = new ExpressionEvaluator(sanitized);
        return evaluator.parse();
    }

    private void nextChar() {
        ch = (++pos < expr.length()) ? expr.charAt(pos) : -1;
    }

    private boolean eat(int charToEat) {
        while (ch == ' ') {
            nextChar();
        }
        if (ch == charToEat) {
            nextChar();
            return true;
        }
        return false;
    }

    private double parse() {
        nextChar();
        double x = parseExpression();
        if (pos < expr.length()) {
            throw new IllegalArgumentException("Unexpected: " + (char) ch);
        }
        if (Double.isNaN(x) || Double.isInfinite(x)) {
            throw new ArithmeticException("Invalid result");
        }
        return x;
    }

    private double parseExpression() {
        double x = parseTerm();
        for (;;) {
            if (eat('+')) {
                x += parseTerm();
            } else if (eat('-')) {
                x -= parseTerm();
            } else {
                return x;
            }
        }
    }

    private double parseTerm() {
        double x = parseFactor();
        for (;;) {
            if (eat('*')) {
                x *= parseFactor();
            } else if (eat('/')) {
                double divisor = parseFactor();
                if (divisor == 0.0) {
                    throw new ArithmeticException("Division by zero");
                }
                x /= divisor;
            } else {
                return x;
            }
        }
    }

    private double parseFactor() {
        if (eat('+')) {
            return parseFactor();
        }
        if (eat('-')) {
            return -parseFactor();
        }

        double x;
        int startPos = this.pos;
        if (eat('(')) {
            x = parseExpression();
            if (!eat(')')) {
                throw new IllegalArgumentException("Missing ')'");
            }
        } else if ((ch >= '0' && ch <= '9') || ch == '.') {
            while ((ch >= '0' && ch <= '9') || ch == '.') {
                nextChar();
            }
            x = Double.parseDouble(expr.substring(startPos, this.pos));
        } else {
            throw new IllegalArgumentException("Unexpected: " + (char) ch);
        }
        return x;
    }
}
