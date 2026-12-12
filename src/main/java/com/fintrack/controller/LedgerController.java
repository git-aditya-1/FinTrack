package com.fintrack.controller;

import com.fintrack.dto.*;
import com.fintrack.entity.*;
import com.fintrack.security.FintrackPrincipal;
import com.fintrack.service.*;
import jakarta.validation.Valid;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/transactions/{type}")
public class LedgerController {
    private final ExpenseService expenses;
    private final IncomeService income;
    private final ClientService clients;
    private final CategoryService categories;
    private final CsvExportService csv;

    public LedgerController(ExpenseService expenses, IncomeService income, ClientService clients,
                            CategoryService categories, CsvExportService csv) {
        this.expenses = expenses;
        this.income = income;
        this.clients = clients;
        this.categories = categories;
        this.csv = csv;
    }

    @GetMapping
    String list(@AuthenticationPrincipal FintrackPrincipal user, @PathVariable TransactionType type,
                @ModelAttribute LedgerFilter filter, Model model) {
        var query = filter.query();
        model.addAttribute("rows", type == TransactionType.EXPENSE ? expenses.filter(user.clientId(), query)
                : income.filter(user.clientId(), query));
        model.addAttribute("categories", categories.list(user.clientId(), type));
        model.addAttribute("type", type);
        return "ledger";
    }

    @GetMapping("/new")
    String createForm(@AuthenticationPrincipal FintrackPrincipal user,@PathVariable TransactionType type,Model model) {
        model.addAttribute("type",type);
        model.addAttribute("transactionRequest",new TransactionRequest(null,null,java.time.LocalDateTime.now().withSecond(0).withNano(0),""));
        model.addAttribute("categories",categories.list(user.clientId(),type));
        return "transaction-edit";
    }

    @GetMapping("/{id}")
    String details(@AuthenticationPrincipal FintrackPrincipal user,@PathVariable TransactionType type,@PathVariable Long id,Model model) {
        model.addAttribute("entry",type==TransactionType.EXPENSE?expenses.get(user.clientId(),id):income.get(user.clientId(),id));
        model.addAttribute("type",type);
        return "transaction-details";
    }

    private String invalid(FintrackPrincipal user,TransactionType type,Long id,BindingResult errors,Model model) {
        model.addAttribute("type",type);
        model.addAttribute("id",id);
        model.addAttribute("categories",categories.list(user.clientId(),type));
        return "transaction-edit";
    }

    @GetMapping("/{id}/edit")
    String edit(@AuthenticationPrincipal FintrackPrincipal user, @PathVariable TransactionType type,
                @PathVariable Long id, Model model) {
        var entry=type == TransactionType.EXPENSE ? expenses.get(user.clientId(),id) : income.get(user.clientId(),id);
        model.addAttribute("entry",entry);
        model.addAttribute("id",id);
        model.addAttribute("transactionRequest",new TransactionRequest(entry.getCategory().getId(),entry.getAmount(),entry.getDateTime(),entry.getDescription()));
        model.addAttribute("categories", categories.list(user.clientId(), type));
        model.addAttribute("type", type);
        return "transaction-edit";
    }

    @PostMapping
    String create(@AuthenticationPrincipal FintrackPrincipal user, @PathVariable TransactionType type,
                  @Valid @ModelAttribute TransactionRequest request, BindingResult errors,Model model,RedirectAttributes flash) {
        if(errors.hasErrors()) return invalid(user,type,null,errors,model);
        Client client = clients.authenticated(user.getUsername());
        if (type == TransactionType.EXPENSE) expenses.create(client, request);
        else income.create(client, request);
        flash.addFlashAttribute("success","Transaction added");
        return "redirect:/transactions/" + type;
    }

    @PostMapping("/{id}")
    String update(@AuthenticationPrincipal FintrackPrincipal user, @PathVariable TransactionType type,
                  @PathVariable Long id, @Valid @ModelAttribute TransactionRequest request, BindingResult errors,Model model,RedirectAttributes flash) {
        if(errors.hasErrors()) return invalid(user,type,id,errors,model);
        if (type == TransactionType.EXPENSE) expenses.update(user.clientId(), id, request);
        else income.update(user.clientId(), id, request);
        flash.addFlashAttribute("success","Transaction updated");
        return "redirect:/transactions/" + type;
    }

    @PostMapping("/{id}/delete")
    String delete(@AuthenticationPrincipal FintrackPrincipal user, @PathVariable TransactionType type, @PathVariable Long id) {
        if (type == TransactionType.EXPENSE) expenses.delete(user.clientId(), id);
        else income.delete(user.clientId(), id);
        return "redirect:/transactions/" + type;
    }

    @GetMapping("/export")
    ResponseEntity<byte[]> download(@AuthenticationPrincipal FintrackPrincipal user, @PathVariable TransactionType type,
                                     @ModelAttribute LedgerFilter filter) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=fintrack-" + type + ".csv")
                .body(csv.export(user.clientId(), type, filter.query()));
    }
}
