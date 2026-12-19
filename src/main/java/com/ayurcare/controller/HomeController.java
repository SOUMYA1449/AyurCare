package com.ayurcare.controller;

import com.ayurcare.entity.User;
import com.ayurcare.repository.UserRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final UserRepository users;

    public HomeController(UserRepository users) {
        this.users = users;
    }

    @GetMapping({"/", "/index.html"})
    public String home(Authentication authentication, Model model) {
        if (authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)
                && authentication.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()))) {
            return "redirect:/admin";
        }
        addLoggedInUserName(authentication, model);
        return "index";
    }

    @GetMapping("/consult")
    public String consultPage(Authentication authentication, Model model) {
        addLoggedInUserName(authentication, model);
        return "consult";
    }

    @GetMapping("/consult.html")
    public String redirectConsultHtml() {
        return "redirect:/consult";
    }

    private void addLoggedInUserName(Authentication authentication, Model model) {
        if (authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            String email = authentication.getName();
            String fullName = users.findByEmail(email)
                    .map(User::getFullName)
                    .orElse(email);
            model.addAttribute("loggedInUserName", fullName);
        }
    }
}