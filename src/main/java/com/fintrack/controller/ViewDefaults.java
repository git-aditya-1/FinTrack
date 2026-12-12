package com.fintrack.controller;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
@ControllerAdvice
public class ViewDefaults {
    private final Environment environment;
    public ViewDefaults(Environment environment) {this.environment=environment;}
    @ModelAttribute("demoMode") boolean demoMode() {return environment.matchesProfiles("demo & !mysql & !prod & !test");}
}
