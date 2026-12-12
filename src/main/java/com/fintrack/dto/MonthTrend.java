package com.fintrack.dto;
import java.math.BigDecimal;
import java.time.YearMonth;
public record MonthTrend(YearMonth month, BigDecimal income, BigDecimal expenses) {}
