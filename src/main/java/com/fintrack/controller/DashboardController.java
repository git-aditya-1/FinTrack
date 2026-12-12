package com.fintrack.controller;
import com.fintrack.security.FintrackPrincipal;
import com.fintrack.service.*;
import java.time.YearMonth;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class DashboardController {
    private final DashboardService dashboard;
    private final BudgetService budgets;
    public DashboardController(DashboardService dashboard,BudgetService budgets) {this.dashboard=dashboard;this.budgets=budgets;}
    @GetMapping("/dashboard")
    String view(@AuthenticationPrincipal FintrackPrincipal user,@RequestParam(required=false) YearMonth month,Model model) {
        if(month==null)month=YearMonth.now();
        model.addAttribute("month",month);
        model.addAttribute("summary",dashboard.month(user.clientId(),month));
        var trends=dashboard.trends(user.clientId(),month);
        model.addAttribute("trends",trends);
        model.addAttribute("trendMax",trends.stream().map(t->t.income().max(t.expenses())).max(java.math.BigDecimal::compareTo).orElse(java.math.BigDecimal.ONE).max(java.math.BigDecimal.ONE));
        model.addAttribute("recent",dashboard.recent(user.clientId(),month));
        model.addAttribute("budgets",budgets.views(user.clientId(),month));
        return "dashboard";
    }
}
