package com.letmecook.controller;

import com.letmecook.config.GeminiConfig;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;

@RestController
public class HealthController {

    private final GeminiConfig geminiConfig;

    public HealthController(GeminiConfig geminiConfig) {
        this.geminiConfig = geminiConfig;
    }

    @GetMapping("/")
    public Map<String, String> root() {
        return Map.of(
                "name", "LetMeCook Java API",
                "version", "1.0.0",
                "status", "healthy"
        );
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "healthy");
    }

    @GetMapping("/api/debug-env")
    public Map<String, Object> debugEnv() {
        Map<String, String> checked = new HashMap<>();
        String[] vars = {"GEMINI_API_KEY", "GOOGLE_API_KEY", "GEMINI_KEY", "API_KEY"};

        String resolvedKey = geminiConfig.getApiKey();
        for (String var : vars) {
            String val = System.getenv(var);
            if (val != null && !val.isBlank()) {
                checked.put(var, "Present (starts with " + val.substring(0, Math.min(4, val.length())) + "..., len " + val.length() + ")");
            } else {
                checked.put(var, "Not Set in OS env");
            }
        }

        checked.put("RESOLVED_KEY", !resolvedKey.isBlank() ? "Resolved successfully (len " + resolvedKey.length() + ")" : "Not Resolved");

        List<String> matching = new ArrayList<>();
        for (String k : System.getenv().keySet()) {
            String u = k.toUpperCase();
            if (u.contains("KEY") || u.contains("GEMINI") || u.contains("GOOGLE") || u.contains("API")) {
                matching.add(k);
            }
        }

        return Map.of(
                "checked", checked,
                "matching_system_vars", matching
        );
    }
}
