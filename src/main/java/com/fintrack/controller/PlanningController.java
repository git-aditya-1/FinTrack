package com.fintrack.controller;

import com.fintrack.dto.*;
import com.fintrack.entity.*;
import com.fintrack.security.FintrackPrincipal;
import com.fintrack.service.*;
import jakarta.validation.Valid;
import org.springframework.validation.BindingResult;
import org.springframework.validation.BindException;
import java.time.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Controller
public class PlanningController {
    private final ClientService clients;
    private final CategoryService categories;
    private final BudgetService budgets;
    private final RecurringTransactionService recurring;
    private final DashboardService reports;

    public PlanningController(ClientService clients, CategoryService categories, BudgetService budgets,
                              RecurringTransactionService recurring, DashboardService reports) {
        this.clients = clients;
        this.categories = categories;
        this.budgets = budgets;
        this.recurring = recurring;
        this.reports = reports;
    }

    private void categoryOptions(Long owner, Model model) {
        model.addAttribute("expenseCategories", categories.list(owner, TransactionType.EXPENSE));
        model.addAttribute("incomeCategories", categories.list(owner, TransactionType.INCOME));
    }

    @GetMapping("/categories")
    String categories(@AuthenticationPrincipal FintrackPrincipal user, Model model) {
        model.addAttribute("allCategories",categories.all(user.clientId()));
        return "categories";
    }

    @PostMapping("/categories")
    String createCategory(@AuthenticationPrincipal FintrackPrincipal user, @Valid @ModelAttribute CategoryRequest request,BindingResult errors) throws BindException {
        if(errors.hasErrors())throw new BindException(errors);
        categories.create(clients.authenticated(user.getUsername()), request);
        return "redirect:/categories";
    }

    @PostMapping("/categories/{id}/archive")
    String archive(@AuthenticationPrincipal FintrackPrincipal user, @PathVariable Long id) {
        categories.deactivate(user.clientId(), id);
        return "redirect:/categories";
    }

    @GetMapping("/budgets")
    String budgets(@AuthenticationPrincipal FintrackPrincipal user, @RequestParam(required=false) YearMonth month, Model model) {
        if (month == null) month = YearMonth.now();
        categoryOptions(user.clientId(), model);
        model.addAttribute("month", month);
        model.addAttribute("budgets", budgets.views(user.clientId(),month));
        return "budgets";
    }



    @PostMapping("/budgets")
    String saveBudget(@AuthenticationPrincipal FintrackPrincipal user, @Valid @ModelAttribute BudgetRequest request,BindingResult errors) throws BindException {
        if(errors.hasErrors())throw new BindException(errors);
        budgets.save(clients.authenticated(user.getUsername()), request);
        return "redirect:/budgets?month=" + YearMonth.of(request.year(),request.month());
    }

    @GetMapping("/recurring")
    String recurring(@AuthenticationPrincipal FintrackPrincipal user, Model model) {
        categoryOptions(user.clientId(), model);
        model.addAttribute("templates", recurring.list(user.clientId()));
        model.addAttribute("today", LocalDate.now());
        return "recurring";
    }

    @PostMapping("/recurring")
    String addTemplate(@AuthenticationPrincipal FintrackPrincipal user, @Valid @ModelAttribute RecurringRequest request,BindingResult errors) throws BindException {
        if(errors.hasErrors())throw new BindException(errors);
        recurring.create(clients.authenticated(user.getUsername()),request);
        return "redirect:/recurring";
    }

    @PostMapping("/recurring/{id}/apply")
    String apply(@AuthenticationPrincipal FintrackPrincipal user, @PathVariable Long id, @RequestParam LocalDate due) {
        recurring.apply(user.clientId(), id, due);
        return "redirect:/recurring";
    }

    @PostMapping("/recurring/{id}/archive")
    String stop(@AuthenticationPrincipal FintrackPrincipal user, @PathVariable Long id) {
        recurring.deactivate(user.clientId(),id);
        return "redirect:/recurring";
    }

    @PostMapping("/categories/{id}/rename")
    String rename(@AuthenticationPrincipal FintrackPrincipal user,@PathVariable Long id,@Valid @ModelAttribute CategoryRequest request,BindingResult errors) throws BindException {
        if(errors.hasErrors())throw new BindException(errors);
        categories.rename(user.clientId(),id,request);
        return "redirect:/categories";
    }
    @PostMapping("/categories/{id}/activate")
    String activateCategory(@AuthenticationPrincipal FintrackPrincipal user,@PathVariable Long id) {
        categories.activate(user.clientId(),id);return "redirect:/categories";
    }
    @PostMapping("/budgets/{id}/delete")
    String deleteBudget(@AuthenticationPrincipal FintrackPrincipal user,@PathVariable Long id) {
        budgets.delete(user.clientId(),id);return "redirect:/budgets";
    }
    @GetMapping("/recurring/{id}/edit")
    String editTemplate(@AuthenticationPrincipal FintrackPrincipal user,@PathVariable Long id,Model model) {
        var template=recurring.get(user.clientId(),id);
        categoryOptions(user.clientId(),model);
        model.addAttribute("id",id);
        model.addAttribute("recurringRequest",new RecurringRequest(template.getCategory().getId(),template.getTransactionType(),
                template.getAmount(),template.getDescription(),template.getFrequency(),template.getNextDueDate()));
        return "recurring-edit";
    }
    @PostMapping("/recurring/{id}")
    String updateTemplate(@AuthenticationPrincipal FintrackPrincipal user,@PathVariable Long id,
            @Valid @ModelAttribute RecurringRequest request,BindingResult errors) throws BindException {
        if(errors.hasErrors())throw new BindException(errors);
        recurring.update(user.clientId(),id,request);return "redirect:/recurring";
    }
    @PostMapping("/recurring/{id}/activate")
    String activateTemplate(@AuthenticationPrincipal FintrackPrincipal user,@PathVariable Long id) {
        recurring.activate(user.clientId(),id);return "redirect:/recurring";
    }
    @PostMapping("/recurring/{id}/delete")
    String deleteTemplate(@AuthenticationPrincipal FintrackPrincipal user,@PathVariable Long id) {
        recurring.delete(user.clientId(),id);return "redirect:/recurring";
    }

    @GetMapping("/reports")
    String report(@AuthenticationPrincipal FintrackPrincipal user, @RequestParam(required=false) YearMonth month,@RequestParam(required=false) LocalDate start,@RequestParam(required=false) LocalDate end, Model model) {
        if (month == null) month = YearMonth.now();
        if(start==null)start=month.atDay(1);if(end==null)end=month.atEndOfMonth();
        model.addAttribute("start",start);model.addAttribute("end",end);
        model.addAttribute("budgets",budgets.views(user.clientId(),month));
        model.addAttribute("month", month);
        model.addAttribute("summary", reports.range(user.clientId(),start,end));
        return "reports";
    }
}
