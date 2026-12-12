package com.fintrack.service;

import com.fintrack.dto.*;
import com.fintrack.entity.FinancialTransaction;
import com.fintrack.repository.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly=true)
public class DashboardService {
    private final ExpenseRepository expenses;
    private final IncomeRepository incomes;
    private final ExpenseService expenseService;
    private final IncomeService incomeService;
    public DashboardService(ExpenseRepository expenses,IncomeRepository incomes,ExpenseService expenseService,IncomeService incomeService) {
        this.expenses=expenses;this.incomes=incomes;this.expenseService=expenseService;this.incomeService=incomeService;
    }
    public DashboardSummary month(Long owner,YearMonth month) {
        return range(owner,month.atDay(1),month.atEndOfMonth());
    }
    public DashboardSummary range(Long owner,LocalDate start,LocalDate end) {
        if(start.isAfter(end)||start.getYear()<2000||end.getYear()>2100)throw new IllegalArgumentException("Choose a valid reporting range");
        LocalDateTime from=start.atStartOfDay(),until=end.plusDays(1).atStartOfDay();
        BigDecimal earned=incomes.total(owner,from,until),spent=expenses.total(owner,from,until),balance=earned.subtract(spent);
        LocalDateTime previousFrom=start.minusMonths(1).atStartOfDay();
        boolean fullMonth=start.getDayOfMonth()==1 && YearMonth.from(start).equals(YearMonth.from(end)) && end.equals(YearMonth.from(end).atEndOfMonth());
        LocalDateTime previousUntil=fullMonth?from:end.minusMonths(1).plusDays(1).atStartOfDay();
        BigDecimal previous=incomes.total(owner,previousFrom,previousUntil).subtract(expenses.total(owner,previousFrom,previousUntil));
        long count=expenses.countByClientIdAndDateTimeGreaterThanEqualAndDateTimeLessThan(owner,from,until)
                +incomes.countByClientIdAndDateTimeGreaterThanEqualAndDateTimeLessThan(owner,from,until);
        return new DashboardSummary(earned,spent,balance,previous,ratio(balance.subtract(previous),previous),
                expenses.byCategory(owner,from,until),ratio(balance,earned),count);
    }
    public static BigDecimal ratio(BigDecimal value,BigDecimal denominator) {
        return denominator.signum()>0?value.multiply(new BigDecimal("100")).divide(denominator,2,RoundingMode.HALF_UP):null;
    }
    public List<MonthTrend> trends(Long owner,YearMonth ending) {
        List<MonthTrend> result=new ArrayList<>();
        for(int i=5;i>=0;i--) {
            YearMonth month=ending.minusMonths(i);
            LocalDateTime from=month.atDay(1).atStartOfDay();
            result.add(new MonthTrend(month,incomes.total(owner,from,from.plusMonths(1)),expenses.total(owner,from,from.plusMonths(1))));
        }
        return result;
    }
    public List<FinancialTransaction> recent(Long owner,YearMonth month) {
        var filter=new TransactionFilter(null,month.atDay(1).atStartOfDay(),month.atEndOfMonth().atTime(23,59,59,999999000),null,null,0,5,"dateTime");
        List<FinancialTransaction> rows=new ArrayList<>(expenseService.filter(owner,filter).getContent());
        rows.addAll(incomeService.filter(owner,filter).getContent());
        return rows.stream().sorted(Comparator.comparing(FinancialTransaction::getDateTime).reversed()).limit(5).toList();
    }
}
