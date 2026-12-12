package com.fintrack.service;

import com.fintrack.dto.*;
import com.fintrack.entity.*;
import com.fintrack.exception.NotFoundException;
import com.fintrack.repository.*;
import jakarta.validation.Valid;
import java.math.*;
import java.time.*;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
public class BudgetService {
    private final BudgetRepository repo;
    private final ExpenseRepository expenses;
    private final CategoryService cats;
    private final AuditService audit;
    public BudgetService(BudgetRepository repo,ExpenseRepository expenses,CategoryService cats,AuditService audit) {
        this.repo=repo; this.expenses=expenses; this.cats=cats; this.audit=audit;
    }
    @Transactional
    public Budget save(Client client,@Valid BudgetRequest request) {
        Category category=cats.require(request.categoryId(),client.getId(),TransactionType.EXPENSE);
        Budget budget=repo.findByClientIdAndCategoryIdAndMonthAndYear(client.getId(),category.getId(),request.month(),request.year())
                .orElseGet(() -> new Budget(client,category,request.month(),request.year(),request.limitAmount()));
        budget.updateLimit(request.limitAmount());
        budget=repo.save(budget);
        audit.record(client.getId(),"BUDGET_SAVED","Budget",budget.getId());
        return budget;
    }
    public List<Budget> list(Long owner,int month,int year) {if(year<2000||year>2100||month<1||month>12)throw new IllegalArgumentException("Invalid budget month");return repo.findByClientIdAndMonthAndYear(owner,month,year);}
    public BudgetView view(Budget budget) {
        LocalDateTime start=LocalDate.of(budget.getYear(),budget.getMonth(),1).atStartOfDay();
        BigDecimal spent=expenses.categoryTotal(budget.getClient().getId(),budget.getCategory().getId(),start,start.plusMonths(1));
        BigDecimal percent=spent.multiply(new BigDecimal("100")).divide(budget.getLimitAmount(),2,RoundingMode.HALF_UP);
        return new BudgetView(budget,spent,budget.getLimitAmount().subtract(spent),percent);
    }
    public List<BudgetView> views(Long owner,YearMonth month) {
        return list(owner,month.getMonthValue(),month.getYear()).stream().map(this::view).toList();
    }
    public BigDecimal utilization(Budget budget) {return view(budget).percent();}
    public boolean overspent(Budget budget) {return view(budget).overAmount().signum()>0;}
    @Transactional
    public void delete(Long owner,Long id) {
        Budget budget=repo.findByIdAndClientId(id,owner).orElseThrow(() -> new NotFoundException("Budget not found"));
        repo.delete(budget);
        audit.record(owner,"DELETED","Budget",id);
    }
}
