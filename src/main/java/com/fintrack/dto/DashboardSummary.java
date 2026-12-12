package com.fintrack.dto;
import com.fintrack.repository.AmountByCategory;
import java.math.BigDecimal;
import java.util.List;
public record DashboardSummary(BigDecimal income,BigDecimal expenses,BigDecimal balance,BigDecimal previousBalance,
        BigDecimal monthOverMonthPercent,List<AmountByCategory> categorySpending,BigDecimal savingsRate,long count) {}
