package com.fintrack.controller;

import com.fintrack.dto.RegistrationRequest;
import com.fintrack.exception.ConflictException;
import com.fintrack.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {
    private final UserService users;
    public AuthController(UserService users) {this.users=users;}
    @GetMapping("/") String home() {return "index";}
    @GetMapping("/login") String login() {return "login";}
    @GetMapping("/register") String registration(Model model) {
        model.addAttribute("registrationRequest",new RegistrationRequest("","","","",""));
        return "register";
    }
    @PostMapping("/register")
    String register(@Valid @ModelAttribute RegistrationRequest request,BindingResult errors,
                    @RequestParam(defaultValue="") String confirmPassword,RedirectAttributes flash) {
        if(!confirmPassword.equals(request.password())) errors.reject("confirmation","Passwords must match");
        if(!errors.hasErrors()) {
            try {users.register(request);}
            catch(ConflictException e) {errors.reject("duplicate",e.getMessage());}
            catch(IllegalArgumentException e) {errors.reject("password",e.getMessage());}
        }
        if(errors.hasErrors()) return "register";
        flash.addFlashAttribute("success","Account created. Please sign in.");
        return "redirect:/login?registered";
    }
}
