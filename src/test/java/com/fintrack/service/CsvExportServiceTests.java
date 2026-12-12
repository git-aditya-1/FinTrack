package com.fintrack.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.assertEquals;

class CsvExportServiceTests {
    @Test void escapesQuotesCommasAndNewlines() {
        assertEquals("\"a\"\"b,\nnext\"",CsvExportService.csv("a\"b,\nnext"));
        assertEquals("",CsvExportService.csv(null));
    }
    @ParameterizedTest
    @ValueSource(strings={"=SUM(1,2)","+42","-1","@SUM(A1)","  =cmd","\tformula","\rformula","\nformula"})
    void protectsFormulas(String value) {
        assertEquals("\"'"+value+"\"",CsvExportService.csv(value));
    }
}
