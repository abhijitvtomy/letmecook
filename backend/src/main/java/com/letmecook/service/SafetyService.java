package com.letmecook.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.letmecook.model.SafetyGuideline;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.InputStream;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SafetyService {

    private final ObjectMapper objectMapper;
    private final Map<String, SafetyGuideline> safetyDb = new ConcurrentHashMap<>();

    public SafetyService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void init() {
        loadSafety();
    }

    public void loadSafety() {
        try {
            InputStream is = null;
            ClassPathResource cpr = new ClassPathResource("knowledge/safety.json");
            if (cpr.exists()) {
                is = cpr.getInputStream();
            } else {
                File file = new File("src/main/resources/knowledge/safety.json");
                if (file.exists()) {
                    is = file.toURI().toURL().openStream();
                } else {
                    File alt = new File("D:/letmecook/backend/app/knowledge/safety.json");
                    if (alt.exists()) {
                        is = alt.toURI().toURL().openStream();
                    }
                }
            }

            if (is != null) {
                try (InputStream in = is) {
                    List<SafetyGuideline> list = objectMapper.readValue(in, new TypeReference<List<SafetyGuideline>>() {});
                    for (SafetyGuideline g : list) {
                        safetyDb.put(g.getId(), g);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public SafetyGuideline getSafetyGuidelines(String category) {
        return safetyDb.get(category);
    }

    public List<SafetyGuideline> getAllGuidelines() {
        return new ArrayList<>(safetyDb.values());
    }

    public List<SafetyGuideline> getSafetyForIngredients(List<String> ingredientNames) {
        if (ingredientNames == null || ingredientNames.isEmpty()) return Collections.emptyList();
        List<SafetyGuideline> relevant = new ArrayList<>();
        String text = String.join(" ", ingredientNames).toLowerCase();

        if (containsAny(text, "chicken", "turkey", "duck", "poultry")) {
            if (safetyDb.containsKey("poultry")) relevant.add(safetyDb.get("poultry"));
        }
        if (containsAny(text, "beef", "pork", "lamb", "steak", "meat")) {
            if (safetyDb.containsKey("red_meat")) relevant.add(safetyDb.get("red_meat"));
        }
        if (containsAny(text, "fish", "salmon", "shrimp", "crab", "seafood")) {
            if (safetyDb.containsKey("seafood")) relevant.add(safetyDb.get("seafood"));
        }
        if (text.contains("egg")) {
            if (safetyDb.containsKey("eggs")) relevant.add(safetyDb.get("eggs"));
        }
        if (containsAny(text, "milk", "cheese", "cream", "butter")) {
            if (safetyDb.containsKey("dairy")) relevant.add(safetyDb.get("dairy"));
        }

        return relevant;
    }

    private boolean containsAny(String text, String... keywords) {
        for (String kw : keywords) {
            if (text.contains(kw)) return true;
        }
        return false;
    }
}
