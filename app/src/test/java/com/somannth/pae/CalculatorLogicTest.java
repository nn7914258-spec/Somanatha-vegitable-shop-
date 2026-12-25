package com.somannth.pae;

import com.somannth.pae.util.ExpressionEvaluator;
import com.somannth.pae.util.FormatUtils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class CalculatorLogicTest {

    @Test
    public void evaluatesArithmeticExpressions() {
        assertEquals(35.0, ExpressionEvaluator.evaluate("5*7"), 0.0001);
        assertEquals(14.0, ExpressionEvaluator.evaluate("2+3*4"), 0.0001);
        assertEquals(20.0, ExpressionEvaluator.evaluate("(2+3)*4"), 0.0001);
        assertEquals(12.5, ExpressionEvaluator.evaluate("25/2"), 0.0001);
    }

    @Test
    public void formatsIndianCurrency() {
        assertEquals("0", FormatUtils.formatInr(0));
        assertEquals("500", FormatUtils.formatInr(500));
        assertEquals("1,250", FormatUtils.formatInr(1250));
        assertEquals("1,23,456.78", FormatUtils.formatInr(123456.78));
        assertEquals("-450", FormatUtils.formatInr(-450));
    }
}
