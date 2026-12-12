package com.fintrack.config;

import com.fintrack.dto.*;
import com.fintrack.entity.*;
import com.fintrack.repository.*;
import com.fintrack.service.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("demo & !mysql & !prod & !test")
class DemoHistory {
    private static final String VERSION = "DEMO_HISTORY_1";
    private final DemoPhaseTwo phaseTwo;
    private final CategoryService categories;
    private final IncomeService income;
    private final ExpenseService expenses;
    private final BudgetService budgets;
    private final BudgetRepository existingBudgets;
    private final RecurringTransactionService recurring;
    private final AuditEventRepository audit;

    DemoHistory(CategoryService categories, IncomeService income, ExpenseService expenses,
                BudgetService budgets, BudgetRepository existingBudgets,
                RecurringTransactionService recurring, AuditEventRepository audit, DemoPhaseTwo phaseTwo) {
        this.phaseTwo=phaseTwo;
        this.categories = categories;
        this.income = income;
        this.expenses = expenses;
        this.budgets = budgets;
        this.existingBudgets = existingBudgets;
        this.recurring = recurring;
        this.audit = audit;
    }

    // Called inside the initializer's transaction. The marker commits with the fixtures.
    void expand(Client client) {
        if (audit.existsByClientIdAndEventType(client.getId(), VERSION)) {phaseTwo.expand(client);return;}
        var spending = new HashMap<String, Category>();
        categories.list(client.getId(), TransactionType.EXPENSE).forEach(c -> spending.put(c.getName(), c));
        for (String name : List.of("Studio supplies", "Weekend outings")) {
            spending.computeIfAbsent(name, key -> categories.create(client, new CategoryRequest(key, TransactionType.EXPENSE)));
        }
        var earnings = categories.list(client.getId(), TransactionType.INCOME);
        String[] groups = {"Studio supplies", "Weekend outings", "Utilities", "Healthcare", "Education"};
        String[] notes = {"Drawing materials", "Museum visit", "Broadband bill", "Pharmacy purchase", "Course materials"};
        int[] amounts = {630, 450, 780, 320, 550};
        var today = LocalDate.now();
        for (int offset = 0; offset < 3; offset++) {
            var month = YearMonth.from(today).minusMonths(offset);
            int lastDay = offset == 0 ? today.getDayOfMonth() : month.lengthOfMonth();
            for (int i = 0; i < 10; i++) {
                int group = i % groups.length;
                var at = month.atDay(Math.min(1 + i * 3, lastDay)).atStartOfDay();
                expenses.create(client, new TransactionRequest(spending.get(groups[group]).getId(),
                        BigDecimal.valueOf(amounts[group] + offset * 10), at, notes[group]));
            }
            for (int i = 0; i < 2; i++) {
                String name = i == 0 ? "Freelancing" : "Investment Returns";
                var category = earnings.stream().filter(c -> name.equals(c.getName()) && c.getOwner()==null).findFirst().orElseThrow();
                income.create(client, new TransactionRequest(category.getId(), BigDecimal.valueOf(i == 0 ? 5800 + offset * 300 : 450),
                        month.atDay(Math.min(1 + i * 12, lastDay)).atStartOfDay(), i == 0 ? "Weekend consulting" : "Quarterly fund distribution"));
            }
        }
        int[] targetPercent = {126, 90, 65, 54, 69};
        for (int i = 0; i < groups.length; i++) {
            Long category = spending.get(groups[i]).getId();
            if (existingBudgets.findByClientIdAndCategoryIdAndMonthAndYear(client.getId(), category,
                    today.getMonthValue(), today.getYear()).isEmpty()) {
                budgets.save(client, new BudgetRequest(category, today.getMonthValue(), today.getYear(), BigDecimal.valueOf(amounts[i] * 2L).multiply(new BigDecimal("100")).divide(BigDecimal.valueOf(targetPercent[i]),2,java.math.RoundingMode.HALF_UP)));
            }
            if (i >= 2) {
                recurring.create(client, new RecurringRequest(category, TransactionType.EXPENSE,
                        BigDecimal.valueOf(amounts[i]), notes[i], RecurringFrequency.MONTHLY, today.plusDays(i - 2)));
            }
        }
        audit.save(new AuditEvent(client.getId(), VERSION, "Client", client.getId()));
        phaseTwo.expand(client);
    }
}
