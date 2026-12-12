package com.fintrack.controller;

import com.fintrack.dto.*;
import com.fintrack.exception.ConflictException;
import com.fintrack.security.FintrackPrincipal;
import com.fintrack.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/account")
public class AccountController {
    private final AccountService accounts;
    public AccountController(AccountService accounts) {this.accounts=accounts;}
    @GetMapping
    String view(@AuthenticationPrincipal FintrackPrincipal user,Model model) {
        var account=accounts.account(user.getUsername());
        model.addAttribute("account",account);
        if(!model.containsAttribute("profileRequest"))model.addAttribute("profileRequest",new ProfileRequest(account.getClient().getFirstName(),
                account.getClient().getLastName(),account.getClient().getEmail()));
        return "account";
    }
    @PostMapping
    String save(@AuthenticationPrincipal FintrackPrincipal user,@Valid @ModelAttribute ProfileRequest profileRequest,
                BindingResult errors,Model model,RedirectAttributes flash) {
        if(!errors.hasErrors()) {
            try {accounts.update(user.getUsername(),profileRequest);}
            catch(ConflictException e) {errors.rejectValue("email","duplicate",e.getMessage());}
        }
        if(errors.hasErrors())return view(user,model);
        flash.addFlashAttribute("success","Profile saved");
        return "redirect:/account";
    }
    @PostMapping("/password")
    String password(@AuthenticationPrincipal FintrackPrincipal user,@Valid @ModelAttribute PasswordRequest passwordRequest,
            BindingResult errors,Model model,RedirectAttributes flash) {
        if(!errors.hasErrors()) {
            try {accounts.changePassword(user.getUsername(),passwordRequest);}
            catch(IllegalArgumentException e) {errors.reject("password",e.getMessage());}
        }
        if(errors.hasErrors()) {model.addAttribute("passwordErrors",errors.getAllErrors());return view(user,model);}
        flash.addFlashAttribute("success","Password changed");
        return "redirect:/account";
    }
}
