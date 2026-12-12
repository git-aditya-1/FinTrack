package com.fintrack.dto;
import com.fintrack.entity.Budget;
import java.math.BigDecimal;
public record BudgetView(Budget budget, BigDecimal spent, BigDecimal remaining, BigDecimal percent) {
    public String state() {return percent.compareTo(new BigDecimal("100"))>0 ? "Over budget"
            : percent.compareTo(new BigDecimal("80"))>=0 ? "Approaching limit" : "On track";}
    public BigDecimal overAmount() {return remaining.signum()<0 ? remaining.abs() : BigDecimal.ZERO;}
    public BigDecimal bar() {return percent.min(new BigDecimal("100")).max(BigDecimal.ZERO);}
}
