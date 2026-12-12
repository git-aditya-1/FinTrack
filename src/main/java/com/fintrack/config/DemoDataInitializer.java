package com.fintrack.config;

import com.fintrack.dto.RegistrationRequest;
import com.fintrack.dto.TransactionRequest;
import com.fintrack.entity.Client;
import com.fintrack.entity.TransactionType;
import com.fintrack.repository.UserRepository;
import com.fintrack.service.CategoryService;
import com.fintrack.service.ExpenseService;
import com.fintrack.service.IncomeService;
import com.fintrack.service.UserService;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("demo & !mysql & !prod & !test")
public class DemoDataInitializer implements ApplicationRunner {
    private final DemoHistory history;
    private final UserRepository accounts;
    private final UserService users;
    private final CategoryService categories;
    private final IncomeService income;
    private final ExpenseService expenses;

    public DemoDataInitializer(UserRepository accounts, UserService users, CategoryService categories,
                               IncomeService income, ExpenseService expenses, DemoHistory history) {
        this.history = history;
        this.accounts = accounts;
        this.users = users;
        this.categories = categories;
        this.income = income;
        this.expenses = expenses;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seed("demo.asha", "Asha", "Rao", "Salary", "Monthly payroll", "48000.00",
                "Food", "Weekly groceries", "1850.75");
        seed("demo.dev", "Dev", "Sen", "Freelancing", "Illustration commission", "21500.00",
                "Transport", "Monthly transit pass", "950.00");
    }

    private void seed(String username, String firstName, String lastName,
                      String incomeCategory, String incomeDescription, String earned,
                      String expenseCategory, String expenseDescription, String spent) {
        // Account and ledger are committed together. Preserve all subsequent edits on restart.
        if (accounts.existsByUsername(username)) {
            Client existing = users.byUsername(username).getClient();
            if (existing.getEmail().equals(username + "@example.invalid")) history.expand(existing);
            return;
        }
        var registration = new RegistrationRequest(firstName, lastName, username + "@example.invalid",
                username, username + "-local");
        Client client = users.register(registration).getClient();
        LocalDate today = LocalDate.now();
        income.create(client, entry(client, TransactionType.INCOME, incomeCategory, incomeDescription,
                earned, today.withDayOfMonth(1)));
        expenses.create(client, entry(client, TransactionType.EXPENSE, expenseCategory,
                expenseDescription, spent, today));
    }

    private TransactionRequest entry(Client client, TransactionType type, String categoryName,
                                     String description, String amount, LocalDate date) {
        var category = categories.list(client.getId(), type).stream()
                .filter(item -> item.getOwner() == null && item.getName().equals(categoryName))
                .findFirst().orElseThrow(() -> new IllegalStateException("Missing demo category " + categoryName));
        return new TransactionRequest(category.getId(), new BigDecimal(amount), date.atStartOfDay(), description);
    }
}
