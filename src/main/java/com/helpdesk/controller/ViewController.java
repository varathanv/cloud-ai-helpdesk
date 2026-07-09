package com.helpdesk.controller;

import com.helpdesk.model.User;
import com.helpdesk.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.Optional;

@Controller
public class ViewController {

    @Autowired
    private UserRepository userRepository;

    @GetMapping("/")
    public String index() {
        User currentUser = getCurrentUser();
        if (currentUser == null) {
            return "redirect:/login";
        }
        if (currentUser.getRole().equals("ADMIN")) {
            return "redirect:/admin";
        }
        return "redirect:/dashboard";
    }

    @GetMapping("/login")
    public String login() {
        User currentUser = getCurrentUser();
        if (currentUser != null) {
            return currentUser.getRole().equals("ADMIN") ? "redirect:/admin" : "redirect:/dashboard";
        }
        return "login";
    }

    @GetMapping("/register")
    public String register() {
        User currentUser = getCurrentUser();
        if (currentUser != null) {
            return currentUser.getRole().equals("ADMIN") ? "redirect:/admin" : "redirect:/dashboard";
        }
        return "register";
    }

    @GetMapping("/dashboard")
    public String employeeDashboard(Model model) {
        User currentUser = getCurrentUser();
        if (currentUser == null) {
            return "redirect:/login";
        }
        if (currentUser.getRole().equals("ADMIN")) {
            return "redirect:/admin";
        }
        model.addAttribute("username", currentUser.getUsername());
        model.addAttribute("email", currentUser.getEmail());
        return "dashboard";
    }

    @GetMapping("/admin")
    public String adminDashboard(Model model) {
        User currentUser = getCurrentUser();
        if (currentUser == null) {
            return "redirect:/login";
        }
        if (currentUser.getRole().equals("EMPLOYEE")) {
            return "redirect:/dashboard";
        }
        model.addAttribute("username", currentUser.getUsername());
        model.addAttribute("email", currentUser.getEmail());
        return "admin";
    }

    @GetMapping("/create-ticket")
    public String createTicket(Model model) {
        User currentUser = getCurrentUser();
        if (currentUser == null) {
            return "redirect:/login";
        }
        model.addAttribute("username", currentUser.getUsername());
        model.addAttribute("email", currentUser.getEmail());
        return "create-ticket";
    }

    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() 
                || authentication.getName().equals("anonymousUser")) {
            return null;
        }
        String username = authentication.getName();
        return userRepository.findByUsername(username).orElse(null);
    }
}
