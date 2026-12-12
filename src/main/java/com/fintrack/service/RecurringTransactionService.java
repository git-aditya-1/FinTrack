package com.fintrack.service;

import com.fintrack.dto.RecurringRequest;
import com.fintrack.entity.*;
import com.fintrack.exception.*;
import com.fintrack.repository.*;
import jakarta.validation.Valid;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
@Transactional
public class RecurringTransactionService {
    private final RecurringTransactionRepository repo;
    private final RecurringApplicationRepository applications;
    private final CategoryService categories;
    private final ExpenseService expenses;
    private final IncomeService incomes;
    private final AuditService audit;
    public RecurringTransactionService(RecurringTransactionRepository repo,RecurringApplicationRepository applications,
            CategoryService categories,ExpenseService expenses,IncomeService incomes,AuditService audit) {
        this.repo=repo;this.applications=applications;this.categories=categories;this.expenses=expenses;this.incomes=incomes;this.audit=audit;
    }
    public RecurringTransaction create(Client client,@Valid RecurringRequest request) {
        RecurringTransaction template=repo.save(new RecurringTransaction(client,categories.require(request.categoryId(),client.getId(),request.transactionType()),
                request.transactionType(),request.amount(),request.description(),request.frequency(),request.nextDueDate()));
        audit.record(client.getId(),"CREATED","RecurringTransaction",template.getId());
        return template;
    }
    public List<RecurringTransaction> due(Long owner,LocalDate day) {return repo.findByClientIdAndActiveTrueAndNextDueDateLessThanEqual(owner,day);}
    public List<RecurringTransaction> list(Long owner) {return repo.findByClientIdOrderByNextDueDate(owner);}
    public RecurringTransaction get(Long owner,Long id) {
        return repo.findByIdAndClientId(id,owner).orElseThrow(() -> new NotFoundException("Recurring template not found"));
    }
    public void update(Long owner,Long id,@Valid RecurringRequest request) {
        get(owner,id).edit(categories.require(request.categoryId(),owner,request.transactionType()),request.transactionType(),
                request.amount(),request.description(),request.frequency(),request.nextDueDate());
        audit.record(owner,"UPDATED","RecurringTransaction",id);
    }
    public void deactivate(Long owner,Long id) {get(owner,id).deactivate();audit.record(owner,"DEACTIVATED","RecurringTransaction",id);}
    public void activate(Long owner,Long id) {get(owner,id).activate();audit.record(owner,"ACTIVATED","RecurringTransaction",id);}
    public void delete(Long owner,Long id) {
        RecurringTransaction template=get(owner,id);
        if(applications.existsByRecurringId(id))throw new ConflictException("Applied templates retain occurrence history. Deactivate this template.");
        repo.delete(template);
        audit.record(owner,"DELETED","RecurringTransaction",id);
    }
    public void apply(Long owner,Long id,LocalDate expectedDue) {
        RecurringTransaction template=get(owner,id);
        LocalDate due=template.getNextDueDate();
        if(!template.isActive()||due.isAfter(LocalDate.now())||!due.equals(expectedDue)
                ||applications.existsByRecurringIdAndDueDate(id,due))throw new ConflictException("This occurrence is unavailable or already applied");
        var request=new com.fintrack.dto.TransactionRequest(template.getCategory().getId(),template.getAmount(),due.atStartOfDay(),template.getDescription());
        if(template.getTransactionType()==TransactionType.EXPENSE)expenses.create(template.getClient(),request);
        else incomes.create(template.getClient(),request);
        applications.saveAndFlush(new RecurringApplication(template,due));
        template.advance();
        audit.record(owner,"APPLIED","RecurringTransaction",id);
    }
}
