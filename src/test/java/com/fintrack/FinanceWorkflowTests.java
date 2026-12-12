package com.fintrack;

import com.fintrack.dto.*;
import com.fintrack.entity.*;
import com.fintrack.repository.*;
import com.fintrack.security.FintrackPrincipal;
import com.fintrack.service.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.UUID;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class FinanceWorkflowTests {
    @Autowired WebApplicationContext context;
    @Autowired UserService users;
    @Autowired CategoryService categories;
    @Autowired DashboardService dashboard;
    @Autowired JdbcTemplate db;
    @Autowired PasswordEncoder passwords;
    MockMvc mvc;
    User owner;
    User other;

    @BeforeEach void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        owner = account();
        other = account();
    }

    User account() {
        String name = "test" + UUID.randomUUID();
        return users.register(new RegistrationRequest("Test", "Owner", name + "@example.invalid", name, "sample-pass"));
    }
    ResultActions send(MockHttpServletRequestBuilder req, User actor) throws Exception {
        return mvc.perform(req.with(user(FintrackPrincipal.from(actor))).with(csrf()));
    }
    long category(TransactionType type) { return categories.list(owner.getClient().getId(), type).get(0).getId(); }
    int count(String sql,Object... args) {return db.queryForObject(sql,Integer.class,args);}
    MockHttpServletRequestBuilder entry(String url, long category, String amount) {
        return post(url).param("categoryId",String.valueOf(category)).param("dateTime","2025-06-15T09:00")
                .param("amount",amount).param("description","=SUM(1,2)");
    }

    @ParameterizedTest @ValueSource(strings={"/","/login","/register","/actuator/health","/fintrack.css"})
    void publicPage(String route) throws Exception { mvc.perform(get(route)).andExpect(status().isOk()); }

    @ParameterizedTest @ValueSource(strings={"/dashboard","/transactions/EXPENSE","/transactions/INCOME","/categories","/budgets","/recurring","/reports"})
    void protectedPage(String route) throws Exception {
        mvc.perform(get(route)).andExpect(status().is3xxRedirection());
        send(get(route),owner).andExpect(status().isOk());
    }

    @Test void registrationLoginCsrfLogout() throws Exception {
        String username = "REG" + UUID.randomUUID();
        var request = post("/register").param("username",username).param("email",username+"@example.invalid")
                .param("confirmPassword","registration-pass").param("password","registration-pass").param("firstName","Sam").param("lastName","Lin");
        mvc.perform(request).andExpect(status().isForbidden());
        mvc.perform(request.with(csrf())).andExpect(redirectedUrl("/login?registered"));
        mvc.perform(request.with(csrf())).andExpect(model().hasErrors());
        String hash = users.byUsername(username).getPasswordHash();
        assertThat(passwords.matches("registration-pass",hash)).isTrue();
        var session = (org.springframework.mock.web.MockHttpSession)mvc.perform(post("/login").with(csrf())
                .param("username",username).param("password","registration-pass")).andExpect(redirectedUrl("/dashboard"))
                .andReturn().getRequest().getSession(false);
        mvc.perform(get("/dashboard").session(session)).andExpect(status().isOk());
        mvc.perform(post("/logout").session(session).with(csrf())).andExpect(redirectedUrl("/"));
        assertThat(session.isInvalid()).isTrue();
        mvc.perform(post("/register").with(csrf()).param("email","bad")).andExpect(view().name("register")).andExpect(model().hasErrors());
    }

    @ParameterizedTest @EnumSource(TransactionType.class)
    void transactionLifecycle(TransactionType type) throws Exception {
        long cat = category(type);
        String path = "/transactions/" + type;
        String table = type == TransactionType.EXPENSE ? "expenses" : "incomes";
        long client = owner.getClient().getId();
        send(entry(path,cat,"8.123"),owner).andExpect(model().hasErrors());
        send(entry(path,cat,"0"),owner).andExpect(model().hasErrors());
        send(entry(path,cat,"8.12"),owner).andExpect(status().is3xxRedirection());
        long id = db.queryForObject("select id from " + table + " where client_id=?", Long.class,client);
        send(get(path+"/"+id+"/edit"),owner).andExpect(content().string(containsString("8.12")));
        send(get(path+"/"+id+"/edit"),other).andExpect(status().isNotFound());
        send(entry(path+"/"+id,cat,"9.82"),other).andExpect(status().isNotFound());
        send(post(path+"/"+id+"/delete"),other).andExpect(status().isNotFound());
        send(entry(path+"/"+id,cat,"9.82"),owner).andExpect(status().is3xxRedirection());
        send(get(path+"/export").param("start","2025-06-15").param("end","2025-06-15"),owner)
                .andExpect(content().string(containsString("9.82,\"'=SUM(1,2)\"")));
        send(get(path+"/export").param("minAmount","10"),owner).andExpect(content().string("Date,Category,Amount,Description\r\n"));
        send(get(path+"/export"),other).andExpect(content().string("Date,Category,Amount,Description\r\n"));
        send(post(path+"/"+id+"/delete"),owner).andExpect(status().is3xxRedirection());
        assertThat(count("select count(*) from "+table+" where id=?",id)).isZero();
        assertThat(count("select count(*) from audit_events where client_id=? and event_type='DELETED'",client)).isEqualTo(1);
    }

    @Test void privateCategoriesAndTypes() throws Exception {
        send(post("/categories").param("name","Coffee").param("transactionType","EXPENSE"),owner).andExpect(status().is3xxRedirection());
        long id = db.queryForObject("select id from categories where owner_id=? and name='Coffee'",Long.class,owner.getClient().getId());
        send(entry("/transactions/EXPENSE",id,"1.00"),other).andExpect(status().isForbidden());
        send(entry("/transactions/INCOME",id,"1.00"),owner).andExpect(status().isBadRequest());
        send(post("/categories/"+id+"/archive"),other).andExpect(status().isForbidden());
        send(post("/categories/"+id+"/archive"),owner).andExpect(status().is3xxRedirection());
        send(entry("/transactions/EXPENSE",id,"1.00"),owner).andExpect(status().isForbidden());
    }

    @Test void budgetsAndMonthlyReport() throws Exception {
        long cat = category(TransactionType.EXPENSE);
        var second = categories.list(owner.getClient().getId(),TransactionType.EXPENSE).get(1);
        send(entry("/transactions/EXPENSE",cat,"90.00"),owner);
        send(entry("/transactions/EXPENSE",second.getId(),"20.00"),owner);
        send(entry("/transactions/INCOME",category(TransactionType.INCOME),"200.00"),owner);
        var limit = post("/budgets").param("categoryId",""+cat).param("year","2025").param("month","6");
        send(limit.param("limitAmount","100.00"),owner).andExpect(status().is3xxRedirection());
        send(get("/budgets?month=2025-06"),owner).andExpect(content().string(containsString("90.00% used")));
        send(post("/budgets").param("categoryId",""+cat).param("year","2025").param("month","6").param("limitAmount","50"),owner);
        send(get("/budgets?month=2025-06"),owner).andExpect(content().string(containsString("180.00% used")));
        assertThat(count("select count(*) from budgets where client_id=?",owner.getClient().getId())).isOne();
        send(entry("/transactions/INCOME",category(TransactionType.INCOME),"50.00").with(r->{r.setParameter("dateTime","2025-05-01T00:00");return r;}),owner);
        var summary=dashboard.month(owner.getClient().getId(),YearMonth.of(2025,6));
        assertThat(summary.balance()).isEqualByComparingTo("90.00");
        assertThat(summary.previousBalance()).isEqualByComparingTo("50");
        assertThat(summary.monthOverMonthPercent()).isEqualByComparingTo("80");
        assertThat(summary.categorySpending()).hasSize(2);
        send(get("/reports?month=2025-06"),owner).andExpect(content().string(containsString("80.00%")));
    }

    @Test void recurringOnlyAppliesSubmittedOccurrenceOnce() throws Exception {
        String due=LocalDate.now().minusMonths(2).toString();
        long cat=category(TransactionType.EXPENSE);
        send(post("/recurring").param("categoryId",""+cat).param("transactionType","EXPENSE").param("amount","50")
                .param("frequency","MONTHLY").param("nextDueDate",due),owner).andExpect(status().is3xxRedirection());
        long id=db.queryForObject("select id from recurring_transactions where client_id=?",Long.class,owner.getClient().getId());
        var apply=post("/recurring/"+id+"/apply").param("due",due);
        send(apply,other).andExpect(status().isNotFound());
        send(apply,owner).andExpect(status().is3xxRedirection());
        send(apply,owner).andExpect(status().isConflict());
        assertThat(count("select count(*) from recurring_applications where recurring_id=?",id)).isOne();
        assertThat(count("select count(*) from expenses where client_id=?",owner.getClient().getId())).isOne();
        send(post("/recurring/"+id+"/archive"),owner).andExpect(status().is3xxRedirection());
        send(get("/recurring"),owner).andExpect(content().string(containsString("Archived")));
    }

    @Test void profileAndPasswordChangesValidateAndAudit() throws Exception {
        send(get("/account"),owner).andExpect(status().isOk());
        send(post("/account").param("firstName","Alex").param("lastName","Rao").param("email",other.getClient().getEmail()),owner)
                .andExpect(model().hasErrors());
        send(post("/account").param("firstName","Alex").param("lastName","Rao").param("email","changed-"+owner.getUsername()+"@example.invalid"),owner)
                .andExpect(redirectedUrl("/account"));
        send(post("/account/password").param("currentPassword","wrong").param("newPassword","a-new-pass").param("confirmPassword","a-new-pass"),owner)
                .andExpect(content().string(containsString("Current password is incorrect")));
        send(post("/account/password").param("currentPassword","sample-pass").param("newPassword","a-new-pass").param("confirmPassword","different-pass"),owner)
                .andExpect(content().string(containsString("New passwords must match")));
        send(post("/account/password").param("currentPassword","sample-pass").param("newPassword","a-new-pass").param("confirmPassword","a-new-pass"),owner)
                .andExpect(redirectedUrl("/account"));
        assertThat(passwords.matches("a-new-pass",users.byUsername(owner.getUsername()).getPasswordHash())).isTrue();
        mvc.perform(post("/login").with(csrf()).param("username",owner.getUsername()).param("password","sample-pass")).andExpect(redirectedUrl("/login?error"));
        mvc.perform(post("/login").with(csrf()).param("username",owner.getUsername()).param("password","a-new-pass")).andExpect(redirectedUrl("/dashboard"));
        assertThat(count("select count(*) from audit_events where client_id=? and event_type='PASSWORD_CHANGED'",owner.getClient().getId())).isOne();
        send(get("/account"),owner).andExpect(content().string(org.hamcrest.Matchers.not(containsString("a-new-pass"))));
    }

    @Test void categoriesRenameReactivateAndSystemProtection() throws Exception {
        send(post("/categories").param("name","Cycling").param("transactionType","EXPENSE"),owner).andExpect(status().is3xxRedirection());
        long id=db.queryForObject("select id from categories where owner_id=? and name='Cycling'",Long.class,owner.getClient().getId());
        send(post("/categories/"+id+"/rename").param("name","Bicycle").param("transactionType","EXPENSE"),other).andExpect(status().isForbidden());
        send(post("/categories/"+id+"/rename").param("name","Bicycle").param("transactionType","EXPENSE"),owner).andExpect(status().is3xxRedirection());
        send(post("/categories/"+id+"/archive"),owner);
        send(get("/categories"),owner).andExpect(content().string(containsString("Inactive")));
        send(post("/categories/"+id+"/activate"),owner).andExpect(status().is3xxRedirection());
        send(entry("/transactions/EXPENSE",id,"10"),owner).andExpect(status().is3xxRedirection());
        send(post("/categories").param("name","bicycle").param("transactionType","EXPENSE"),owner).andExpect(status().isConflict());
        send(post("/categories/"+categories.list(owner.getClient().getId(),TransactionType.EXPENSE).stream().filter(c->c.getOwner()==null).findFirst().orElseThrow().getId()+"/rename").param("name","changed").param("transactionType","EXPENSE"),owner).andExpect(status().isForbidden());
    }

    @Test void budgetsRejectOtherOwnersAndIncomeCategories() throws Exception {
        long cat=category(TransactionType.EXPENSE);
        send(post("/budgets").param("categoryId",""+cat).param("month","2").param("year","2026").param("limitAmount","100"),owner);
        long id=db.queryForObject("select id from budgets where client_id=?",Long.class,owner.getClient().getId());
        send(post("/budgets/"+id+"/delete"),other).andExpect(status().isNotFound());
        send(post("/budgets").param("categoryId",""+category(TransactionType.INCOME)).param("month","2").param("year","2026").param("limitAmount","100"),owner)
                .andExpect(status().isBadRequest());
        send(post("/budgets/"+id+"/delete"),owner).andExpect(status().is3xxRedirection());
        assertThat(count("select count(*) from budgets where id=?",id)).isZero();
    }

    @Test void searchSortAndPaginationPreserveFilters() throws Exception {
        long cat=category(TransactionType.EXPENSE);
        for(int i=1;i<=12;i++)send(entry("/transactions/EXPENSE",cat,""+i).with(r->{r.setParameter("description","Needle transaction");return r;}),owner);
        var page=send(get("/transactions/EXPENSE").param("search","needle").param("sort","amount").param("direction","ASC"),owner)
                .andExpect(status().isOk()).andReturn();
        var rows=(org.springframework.data.domain.Page<?>)page.getModelAndView().getModel().get("rows");
        assertThat(rows.getSize()).isEqualTo(10);
        assertThat(rows.getTotalElements()).isEqualTo(12);
        assertThat(((FinancialTransaction)rows.getContent().get(0)).getAmount()).isEqualByComparingTo("1");
        assertThat(page.getResponse().getContentAsString()).contains("search=needle");
        send(get("/transactions/EXPENSE/export").param("search","no-match"),owner)
                .andExpect(content().string("Date,Category,Amount,Description\r\n"));
        send(get("/transactions/EXPENSE?start=2026-02-01&end=2025-01-01"),owner).andExpect(status().isBadRequest());
        send(get("/reports?start=2026-02-01&end=2025-01-01"),owner).andExpect(status().isBadRequest());
    }

    @Test void reportsHandleZeroNegativeAndInclusiveDayBoundaries() throws Exception {
        var empty=dashboard.month(owner.getClient().getId(),YearMonth.of(2025,6));
        assertThat(empty.count()).isZero();
        assertThat(empty.savingsRate()).isNull();
        assertThat(empty.monthOverMonthPercent()).isNull();
        send(entry("/transactions/EXPENSE",category(TransactionType.EXPENSE),"10.01"),owner);
        var negative=dashboard.month(owner.getClient().getId(),YearMonth.of(2025,6));
        assertThat(negative.balance()).isEqualByComparingTo("-10.01");
        assertThat(negative.savingsRate()).isNull();
        send(entry("/transactions/INCOME",category(TransactionType.INCOME),"20.02").with(r->{r.setParameter("dateTime","2025-06-30T23:59:59.999999");return r;}),owner);
        var total=dashboard.month(owner.getClient().getId(),YearMonth.of(2025,6));
        assertThat(total.balance()).isEqualByComparingTo("10.01");
        assertThat(total.savingsRate()).isEqualByComparingTo("50");
        assertThat(total.count()).isEqualTo(2);
        assertThat(dashboard.month(other.getClient().getId(),YearMonth.of(2025,6)).count()).isZero();
        send(get("/reports?start=2025-06-30&end=2025-06-30"),owner)
                .andExpect(content().string(containsString("₹20.02"))).andExpect(status().isOk());
    }

    @Test void recurringEditActivateDeleteAndMonthEnd() throws Exception {
        var service=context.getBean(RecurringTransactionService.class);
        var template=service.create(owner.getClient(),new RecurringRequest(category(TransactionType.INCOME),TransactionType.INCOME,
                new BigDecimal("50.50"),"Test payroll",RecurringFrequency.MONTHLY,LocalDate.of(2024,1,31)));
        send(get("/recurring/"+template.getId()+"/edit"),owner).andExpect(status().isOk());
        send(post("/recurring/"+template.getId()+"/activate"),other).andExpect(status().isNotFound());
        send(post("/recurring/"+template.getId()).param("categoryId",""+category(TransactionType.INCOME)).param("transactionType","INCOME")
                .param("amount","75.25").param("frequency","MONTHLY").param("nextDueDate","2024-01-31"),owner).andExpect(status().is3xxRedirection());
        service.apply(owner.getClient().getId(),template.getId(),LocalDate.of(2024,1,31));
        assertThat(service.list(owner.getClient().getId()).get(0).getNextDueDate()).isEqualTo(LocalDate.of(2024,2,29));
        service.apply(owner.getClient().getId(),template.getId(),LocalDate.of(2024,2,29));
        assertThat(service.list(owner.getClient().getId()).get(0).getNextDueDate()).isEqualTo(LocalDate.of(2024,3,31));
        send(post("/recurring/"+template.getId()+"/delete"),owner).andExpect(status().isConflict());
        var unused=service.create(owner.getClient(),new RecurringRequest(category(TransactionType.EXPENSE),TransactionType.EXPENSE,new BigDecimal("20"),"Unused",
                RecurringFrequency.WEEKLY,LocalDate.now().plusDays(1)));
        send(post("/recurring/"+unused.getId()+"/delete"),other).andExpect(status().isNotFound());
        send(post("/recurring/"+unused.getId()+"/delete"),owner).andExpect(status().is3xxRedirection());
    }


    @Test void concurrentRecurringApplicationCreatesOneFinancialRecord() throws Exception {
        var service=context.getBean(RecurringTransactionService.class);
        var due=LocalDate.now().minusDays(1);
        var template=service.create(owner.getClient(),new RecurringRequest(category(TransactionType.EXPENSE),TransactionType.EXPENSE,
                new BigDecimal("111.11"),"Concurrent check",RecurringFrequency.MONTHLY,due));
        var executor=java.util.concurrent.Executors.newFixedThreadPool(2);
        var start=new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.Callable<Boolean> task=()->{
            start.await();
            try {service.apply(owner.getClient().getId(),template.getId(),due);return true;}
            catch(com.fintrack.exception.ConflictException expected) {return false;}
        };
        try {
            var first=executor.submit(task);
            var second=executor.submit(task);
            start.countDown();
            assertThat(java.util.List.of(first.get(15,java.util.concurrent.TimeUnit.SECONDS),second.get(15,java.util.concurrent.TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(true,false);
        } finally {executor.shutdownNow();}
        assertThat(count("select count(*) from expenses where client_id=?",owner.getClient().getId())).isOne();
        assertThat(count("select count(*) from recurring_applications where recurring_id=?",template.getId())).isOne();
    }


    @Test void fullMonthComparisonIncludesAllDaysOfPreviousMonth() throws Exception {
        send(entry("/transactions/INCOME",category(TransactionType.INCOME),"100").with(r->{r.setParameter("dateTime","2025-01-31T23:59:59");return r;}),owner);
        send(entry("/transactions/INCOME",category(TransactionType.INCOME),"150").with(r->{r.setParameter("dateTime","2025-02-28T23:59:59");return r;}),owner);
        var result=dashboard.month(owner.getClient().getId(),YearMonth.of(2025,2));
        assertThat(result.previousBalance()).isEqualByComparingTo("100");
        assertThat(result.monthOverMonthPercent()).isEqualByComparingTo("50");
    }

    @Test void duplicateEmailAndPasswordConfirmationProduceSafeFormFeedback() throws Exception {
        var duplicate=post("/register").with(csrf()).param("firstName","New").param("lastName","User").param("username","unique-"+UUID.randomUUID())
                .param("email",owner.getClient().getEmail()).param("password","secret-test-pass").param("confirmPassword","secret-test-pass");
        mvc.perform(duplicate).andExpect(model().hasErrors()).andExpect(content().string(containsString("Email is already registered")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("secret-test-pass"))));
        mvc.perform(post("/register").with(csrf()).param("firstName","New").param("lastName","User")
                .param("username","new-user").param("email","new@example.invalid").param("password","secret-test-pass").param("confirmPassword","different-pass"))
                .andExpect(model().hasErrors()).andExpect(content().string(containsString("Passwords must match")));
    }

}
