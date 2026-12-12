package com.fintrack.config;

import com.fintrack.dto.TransactionFilter;
import com.fintrack.entity.TransactionType;
import com.fintrack.repository.*;
import com.fintrack.service.*;
import java.time.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DemoHistoryTests {
    @Autowired AutowireCapableBeanFactory factory;
    @Autowired JdbcTemplate db;
    @Autowired UserService users;
    @Autowired UserRepository accounts;
    @Autowired CategoryService categories;
    @Autowired IncomeService income;
    @Autowired ExpenseService expenses;

    @Test void expansionIsAtomicRepeatableAndSpansThreeMonths() {
        assertThat(db.queryForObject("select count(*) from users where username like 'demo.%'",Integer.class)).isZero();
        var seed = new DemoDataInitializer(accounts, users, categories, income, expenses, new DemoHistory(categories,income,expenses,factory.getBean(BudgetService.class),factory.getBean(BudgetRepository.class),factory.getBean(RecurringTransactionService.class),factory.getBean(AuditEventRepository.class),factory.createBean(DemoPhaseTwo.class)));
        seed.run(null);
        seed.run(null);
        for (var name : new String[]{"demo.asha","demo.dev"}) {
            var client = users.byUsername(name).getClient().getId();
            assertThat(count("expenses",client)).isEqualTo(40);
            assertThat(count("incomes",client)).isEqualTo(10);
            assertThat(count("budgets",client)).isEqualTo(6);
            assertThat(count("recurring_transactions",client)).isEqualTo(5);
            assertThat(categories.list(client,TransactionType.EXPENSE)).hasSize(11);
            assertThat(categories.list(client,TransactionType.INCOME)).hasSize(5);
            for (int n=0; n<3; n++) {
                var month = YearMonth.now().minusMonths(n);
                var filter = new TransactionFilter(null,month.atDay(1).atStartOfDay(),month.atEndOfMonth().atTime(23,59),
                        null,null,1,5,"amount");
                var page = expenses.filter(client,filter);
                assertThat(page.getTotalElements()).isGreaterThanOrEqualTo(10);
                assertThat(page.getContent()).hasSize(5);
            }
        }
    }

    @Test void seedDoesNotRestoreDeletedTransactionsOrResetPasswords() {
        assertThat(factory.containsBean("demoDataInitializer")).isFalse();
        var seed=new DemoDataInitializer(accounts,users,categories,income,expenses,
                new DemoHistory(categories,income,expenses,factory.getBean(BudgetService.class),factory.getBean(BudgetRepository.class),
                factory.getBean(RecurringTransactionService.class),factory.getBean(AuditEventRepository.class),factory.createBean(DemoPhaseTwo.class)));
        seed.run(null);
        var user=users.byUsername("demo.asha");
        String originalHash=user.getPasswordHash();
        long id=db.queryForObject("select min(id) from expenses where client_id=?",Long.class,user.getClient().getId());
        expenses.delete(user.getClient().getId(),id);
        factory.getBean(jakarta.persistence.EntityManager.class).flush();
        seed.run(null);
        assertThat(count("expenses",user.getClient().getId())).isEqualTo(39);
        assertThat(users.byUsername("demo.asha").getPasswordHash()).isEqualTo(originalHash);
    }

    private int count(String table,Long client) {
        return db.queryForObject("select count(*) from "+table+" where client_id=?", Integer.class, client);
    }
}
