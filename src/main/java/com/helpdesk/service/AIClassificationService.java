package com.helpdesk.service;

import com.helpdesk.model.KnowledgeBase;
import com.helpdesk.repository.KnowledgeBaseRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class AIClassificationService {

    @Autowired
    private KnowledgeBaseRepository knowledgeBaseRepository;

    public static class ClassificationResult {
        public String category;
        public String priority;
        public String assignedTeam;
        public List<KnowledgeBase> suggestedSolutions;

        public ClassificationResult(String category, String priority, String assignedTeam, List<KnowledgeBase> suggestedSolutions) {
            this.category = category;
            this.priority = priority;
            this.assignedTeam = assignedTeam;
            this.suggestedSolutions = suggestedSolutions;
        }
    }

    public ClassificationResult analyze(String description) {
        if (description == null || description.trim().isEmpty()) {
            return new ClassificationResult("Other", "LOW", "General Support Team", Collections.emptyList());
        }

        String descLower = description.toLowerCase();

        // 1. Predict Category and Route Team
        String category = "Other";
        String assignedTeam = "General Support Team";

        if (containsAny(descLower, "wifi", "connect", "internet", "network", "offline", "router", "vpn")) {
            category = "Network Problem";
            assignedTeam = "Network Support";
        } else if (containsAny(descLower, "password", "reset", "login", "locked", "access", "credentials", "sign in")) {
            category = "Account Access";
            assignedTeam = "Security Team";
        } else if (containsAny(descLower, "printer", "print", "toner", "jam", "copier", "scanner")) {
            category = "Printer Issue";
            assignedTeam = "Hardware Support";
        } else if (containsAny(descLower, "error", "bug", "crash", "application", "software", "windows", "excel", "outlook")) {
            category = "Software Issue";
            assignedTeam = "Application Support";
        } else if (containsAny(descLower, "laptop", "computer", "keyboard", "mouse", "monitor", "screen", "hardware", "charger")) {
            category = "Hardware Issue";
            assignedTeam = "Hardware Support";
        }

        // 2. Predict Priority
        String priority = "LOW";
        if (containsAny(descLower, "urgent", "critical", "service down", "business stopped", "system failure", "not working", "blocker")) {
            priority = "HIGH";
        } else if (containsAny(descLower, "error", "slow", "problem", "issue", "fail", "broken", "warning")) {
            priority = "MEDIUM";
        }

        // 3. Search Knowledge Base for keyword suggestions
        List<KnowledgeBase> allKb = knowledgeBaseRepository.findAll();
        List<KnowledgeBase> suggestedSolutions = new ArrayList<>();

        for (KnowledgeBase kb : allKb) {
            String keyword = kb.getProblemKeyword().toLowerCase();
            // Match if keyword is found in description as a substring or word
            if (descLower.contains(keyword)) {
                suggestedSolutions.add(kb);
            }
        }

        return new ClassificationResult(category, priority, assignedTeam, suggestedSolutions);
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }
}
