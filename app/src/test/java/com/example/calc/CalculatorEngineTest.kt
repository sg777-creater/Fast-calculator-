package com.example.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEngineTest {

    private fun eval(expr: String, unit: AngleUnit = AngleUnit.DEG): String {
        val res = CalculatorEngine.evaluate(expr, unit)
        assertTrue("Expected Success for '$expr', got $res", res is EvalResult.Success)
        return (res as EvalResult.Success).formatted
    }

    private fun evalError(expr: String, unit: AngleUnit = AngleUnit.DEG): CalcError {
        val res = CalculatorEngine.evaluate(expr, unit)
        assertTrue("Expected Failure for '$expr', got $res", res is EvalResult.Failure)
        return (res as EvalResult.Failure).error
    }

    @Test
    fun basicArithmeticAndPrecision() {
        assertEquals("0.3", eval("0.1+0.2"))
        assertEquals("14", eval("2+3×4"))
        assertEquals("20", eval("(2+3)×4"))
        assertEquals("1,000,000", eval("1000×1000"))
        assertEquals("−5", eval("3−8"))
        assertEquals("0", eval("0×−5"))
        assertEquals("2.5", eval("5÷2"))
    }

    @Test
    fun smartPercentAndImplicitMultiplication() {
        assertEquals("0.5", eval("50%"))
        assertEquals("110", eval("100+10%"))
        assertEquals("90", eval("100−10%"))
        assertEquals("10", eval("50×20%"))
        assertEquals("12", eval("2(6)"))
        assertEquals("30", eval("(2+3)(4+2)"))
        assertEquals("6", eval("2√9"))
    }

    @Test
    fun scientificFunctionsAndAngleModes() {
        assertEquals("0.5", eval("sin(30)", AngleUnit.DEG))
        assertEquals("1", eval("sin(90)", AngleUnit.DEG))
        assertEquals("0.5", eval("cos(60)", AngleUnit.DEG))
        assertEquals("0", eval("cos(90)", AngleUnit.DEG))
        assertEquals("1", eval("tan(45)", AngleUnit.DEG))
        assertEquals("30", eval("asin(0.5)", AngleUnit.DEG))
        assertEquals("0", eval("sin(π)", AngleUnit.RAD))
        assertEquals("0", eval("cos(π÷2)", AngleUnit.RAD))
        assertEquals("120", eval("5!"))
        assertEquals("2", eval("log(100)"))
        assertEquals("1", eval("ln(e)"))
        assertEquals("8", eval("2^3"))
        assertEquals("9", eval("(−3)^2"))
        assertEquals("−9", eval("−3^2"))
    }

    @Test
    fun errorHandling() {
        assertEquals(CalcError.DIVIDE_BY_ZERO, evalError("1÷0"))
        assertEquals(CalcError.DOMAIN, evalError("√(−4)"))
        assertEquals(CalcError.DOMAIN, evalError("tan(90)", AngleUnit.DEG))
        assertEquals(CalcError.DOMAIN, evalError("ln(−2)"))
        assertEquals(CalcError.DOMAIN, evalError("(−2)!"))
    }

    @Test
    fun formattingAndUtilities() {
        assertEquals("1,234,567.89", CalculatorEngine.formatExpressionForDisplay("1234567.89"))
        assertEquals("1,200+3,456.0005", CalculatorEngine.formatExpressionForDisplay("1200+3456.0005"))
        assertEquals("(", CalculatorEngine.smartParenthesis("2+"))
        assertEquals(")", CalculatorEngine.smartParenthesis("(2+3"))
        assertEquals("2+(−5)", CalculatorEngine.toggleSign("2+5"))
        assertEquals("2+5", CalculatorEngine.toggleSign("2+(−5)"))
        assertEquals("2+", CalculatorEngine.deleteLastToken("2+sin("))
    }
}
