package com.letmecook.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.letmecook.model.Technique;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.InputStream;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TechniqueService {

    private final ObjectMapper objectMapper;
    private final Map<String, Technique> techniquesDb = new ConcurrentHashMap<>();

    public TechniqueService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void init() {
        loadTechniques();
    }

    public void loadTechniques() {
        try {
            InputStream is = null;
            ClassPathResource cpr = new ClassPathResource("knowledge/techniques.json");
            if (cpr.exists()) {
                is = cpr.getInputStream();
            } else {
                File file = new File("src/main/resources/knowledge/techniques.json");
                if (file.exists()) {
                    is = file.toURI().toURL().openStream();
                } else {
                    File alt = new File("D:/letmecook/backend/app/knowledge/techniques.json");
                    if (alt.exists()) {
                        is = alt.toURI().toURL().openStream();
                    }
                }
            }

            if (is != null) {
                try (InputStream in = is) {
                    List<Technique> list = objectMapper.readValue(in, new TypeReference<List<Technique>>() {});
                    for (Technique t : list) {
                        techniquesDb.put(t.getId(), t);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public Technique getTechnique(String techId) {
        return techniquesDb.get(techId);
    }

    public List<Technique> getAllTechniques() {
        return new ArrayList<>(techniquesDb.values());
    }

    public List<Technique> searchTechniques(String query) {
        if (query == null || query.isBlank()) return Collections.emptyList();
        String q = query.toLowerCase();
        List<Technique> results = new ArrayList<>();
        for (Technique t : techniquesDb.values()) {
            if ((t.getName() != null && t.getName().toLowerCase().contains(q)) ||
                (t.getDefinition() != null && t.getDefinition().toLowerCase().contains(q))) {
                results.add(t);
            }
        }
        return results;
    }

    public List<Technique> getTechniquesForRecipe(List<String> techniqueIds) {
        if (techniqueIds == null) return Collections.emptyList();
        List<Technique> result = new ArrayList<>();
        for (String id : techniqueIds) {
            Technique t = techniquesDb.get(id);
            if (t != null) {
                result.add(t);
            }
        }
        return result;
    }
}
