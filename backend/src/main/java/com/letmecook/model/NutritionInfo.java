package com.letmecook.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class NutritionInfo {
    private Double calories;

    @JsonProperty("protein_g")
    private Double proteinG;

    @JsonProperty("carbs_g")
    private Double carbsG;

    @JsonProperty("fat_g")
    private Double fatG;

    public NutritionInfo() {}

    public Double getCalories() { return calories; }
    public void setCalories(Double calories) { this.calories = calories; }

    public Double getProteinG() { return proteinG; }
    public void setProteinG(Double proteinG) { this.proteinG = proteinG; }

    public Double getCarbsG() { return carbsG; }
    public void setCarbsG(Double carbsG) { this.carbsG = carbsG; }

    public Double getFatG() { return fatG; }
    public void setFatG(Double fatG) { this.fatG = fatG; }
}
