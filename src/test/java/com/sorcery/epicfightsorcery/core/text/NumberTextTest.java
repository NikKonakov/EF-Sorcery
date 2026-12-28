package com.sorcery.epicfightsorcery.core.text;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Locale;
import org.junit.jupiter.api.Test;

class NumberTextTest {

    @Test
    void theDecimalPointIsAPointOnEveryComputer() {
        Locale before = Locale.getDefault();
        try {
            Locale.setDefault(Locale.GERMANY);
            assertEquals("1.5", NumberText.oneDecimal(1.5F));
            assertEquals("0.25", NumberText.twoDecimals(0.25F));
        } finally {
            Locale.setDefault(before);
        }
    }

    @Test
    void twentyTicksAreASecond() {
        assertEquals(1.0F, NumberText.inSeconds(20));
        assertEquals(1.5F, NumberText.inSeconds(30));
        assertEquals(0.0F, NumberText.inSeconds(0));
    }

    @Test
    void aShareIsRoundedAndStaysBetween0And100() {
        assertEquals(0, NumberText.percent(0.0F));
        assertEquals(68, NumberText.percent(0.676F));
        assertEquals(100, NumberText.percent(1.0F));
        assertEquals(0, NumberText.percent(-1.0F));
        assertEquals(100, NumberText.percent(3.0F));
        assertEquals(0, NumberText.percent(Float.NaN));
    }
}
