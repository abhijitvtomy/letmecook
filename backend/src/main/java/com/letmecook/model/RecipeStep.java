package com.letmecook.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;

public class RecipeStep {
    @JsonProperty("step_number")
    private int stepNumber;

    private String phase;
    private String instruction;

    @JsonProperty("duration_minutes")
    private Integer durationMinutes;

    private String duration;

    @JsonProperty("wait_time_minutes")
    private Integer waitTimeMinutes;

    private String temperature;

    @JsonProperty("heat_level")
    private String heatLevel;

    @JsonProperty("visual_cue")
    private String visualCue;

    private List<String> equipment = new ArrayList<>();

    @JsonProperty("techniques_used")
    private List<String> techniquesUsed = new ArrayList<>();

    private String tips;

    @JsonProperty("common_mistakes")
    private List<String> commonMistakes = new ArrayList<>();

    public RecipeStep() {}

    public int getStepNumber() { return stepNumber; }
    public void setStepNumber(int stepNumber) { this.stepNumber = stepNumber; }

    public String getPhase() { return phase; }
    public void setPhase(String phase) { this.phase = phase; }

    public String getInstruction() { return instruction; }
    public void setInstruction(String instruction) { this.instruction = instruction; }

    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }

    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }

    public Integer getWaitTimeMinutes() { return waitTimeMinutes; }
    public void setWaitTimeMinutes(Integer waitTimeMinutes) { this.waitTimeMinutes = waitTimeMinutes; }

    public String getTemperature() { return temperature; }
    public void setTemperature(String temperature) { this.temperature = temperature; }

    public String getHeatLevel() { return heatLevel; }
    public void setHeatLevel(String heatLevel) { this.heatLevel = heatLevel; }

    public String getVisualCue() { return visualCue; }
    public void setVisualCue(String visualCue) { this.visualCue = visualCue; }

    public List<String> getEquipment() { return equipment; }
    public void setEquipment(List<String> equipment) { this.equipment = equipment != null ? equipment : new ArrayList<>(); }

    public List<String> getTechniquesUsed() { return techniquesUsed; }
    public void setTechniquesUsed(List<String> techniquesUsed) { this.techniquesUsed = techniquesUsed != null ? techniquesUsed : new ArrayList<>(); }

    public String getTips() { return tips; }
    public void setTips(String tips) { this.tips = tips; }

    public List<String> getCommonMistakes() { return commonMistakes; }
    public void setCommonMistakes(List<String> commonMistakes) { this.commonMistakes = commonMistakes != null ? commonMistakes : new ArrayList<>(); }
}
