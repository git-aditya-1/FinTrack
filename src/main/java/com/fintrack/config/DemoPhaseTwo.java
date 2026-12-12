package com.fintrack.config;

import com.fintrack.dto.*;
import com.fintrack.entity.*;
import com.fintrack.repository.*;
import com.fintrack.service.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("demo & !mysql & !prod & !test")
class DemoPhaseTwo {
    private static final String VERSION="DEMO_PHASE_TWO_1";
    private final AuditEventRepository audit;
    private final CategoryService categories;
    private final ExpenseService expenses;
    private final IncomeService incomes;
    private final BudgetService budgets;
    private final BudgetRepository budgetRepository;
    private final RecurringTransactionService recurring;

    DemoPhaseTwo(AuditEventRepository audit,CategoryService categories,ExpenseService expenses,IncomeService incomes,
                 BudgetService budgets,BudgetRepository budgetRepository,RecurringTransactionService recurring) {
        this.audit=audit;this.categories=categories;this.expenses=expenses;this.incomes=incomes;
        this.budgets=budgets;this.budgetRepository=budgetRepository;this.recurring=recurring;
    }

    void expand(Client client) {
        if(audit.existsByClientIdAndEventType(client.getId(),VERSION))return;
        boolean asha=client.getEmail().startsWith("demo.asha@");
        LocalDate today=LocalDate.now();
        for(int offset=0;offset<3;offset++) {
            YearMonth month=YearMonth.from(today).minusMonths(offset);
            LocalDate day=month.atDay(Math.min(5,offset==0?today.getDayOfMonth():month.lengthOfMonth()));
            String[] groups=asha?new String[]{"Rent","Food","Shopping"}:new String[]{"Food","Entertainment","Shopping"};
            String[] notes=asha?new String[]{"Fictional apartment rent","Fresh produce and pantry items","Household essentials"}
                    :new String[]{"Neighbourhood grocery run","Cinema and weekend tickets","Desk accessories"};
            String[] values=asha?new String[]{"12500.00","2250.50","1350.75"}:new String[]{"1950.50","850.25","1460.75"};
            for(int i=0;i<groups.length;i++) {
                expenses.create(client,new TransactionRequest(category(client,TransactionType.EXPENSE,groups[i]),
                        new BigDecimal(values[i]),day.atStartOfDay(),notes[i]));
            }
            String name=asha?(offset==0?"Freelancing":"Salary"):"Business";
            incomes.create(client,new TransactionRequest(category(client,TransactionType.INCOME,name),
                    new BigDecimal(asha?(offset==0?"8000.00":"48000.00"):"9500.00"),day.atStartOfDay(),
                    asha?(offset==0?"Fictional design project":"Fictional employer payroll"):"Fictional digital print sales"));
        }
        Long empty=category(client,TransactionType.EXPENSE,"Other Expenses");
        if(budgetRepository.findByClientIdAndCategoryIdAndMonthAndYear(client.getId(),empty,today.getMonthValue(),today.getYear()).isEmpty())
            budgets.save(client,new BudgetRequest(empty,today.getMonthValue(),today.getYear(),new BigDecimal("1500.00")));
        recurring.create(client,new RecurringRequest(category(client,TransactionType.INCOME,asha?"Salary":"Freelancing"),
                TransactionType.INCOME,new BigDecimal(asha?"48000.00":"24000.00"),"Fictional monthly earnings",
                RecurringFrequency.MONTHLY,today.withDayOfMonth(1)));
        recurring.create(client,new RecurringRequest(category(client,TransactionType.EXPENSE,asha?"Food":"Transport"),
                TransactionType.EXPENSE,new BigDecimal("450.50"),"Fictional weekly essentials",
                RecurringFrequency.WEEKLY,today.plusDays(3)));
        audit.save(new AuditEvent(client.getId(),VERSION,"Client",client.getId()));
    }

    private Long category(Client client,TransactionType type,String name) {
        return categories.list(client.getId(),type).stream().filter(c->c.getOwner()==null&&c.getName().equals(name))
                .findFirst().orElseThrow().getId();
    }
}
