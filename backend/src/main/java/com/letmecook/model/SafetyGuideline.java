package com.letmecook.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SafetyGuideline {
    private String id;
    private String category;
    private String title;
    private List<String> guidelines = new ArrayList<>();

    @JsonProperty("critical_temperatures")
    private Map<String, String> criticalTemperatures = new HashMap<>();

    public SafetyGuideline() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public List<String> getGuidelines() { return guidelines; }
    public void setGuidelines(List<String> guidelines) { this.guidelines = guidelines != null ? guidelines : new ArrayList<>(); }

    public Map<String, String> getCriticalTemperatures() { return criticalTemperatures; }
    public void setCriticalTemperatures(Map<String, String> criticalTemperatures) { this.criticalTemperatures = criticalTemperatures != null ? criticalTemperatures : new HashMap<>(); }
}
