package com.letmecook.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class SearchResult {
    @JsonProperty("recipe_id")
    private String recipeId;

    private String name;
    private String cuisine;
    private String category;
    private String difficulty;

    @JsonProperty("total_time_minutes")
    private int totalTimeMinutes;

    @JsonProperty("match_score")
    private double matchScore;

    public SearchResult() {}

    public SearchResult(String recipeId, String name, String cuisine, String category, String difficulty, int totalTimeMinutes, double matchScore) {
        this.recipeId = recipeId;
        this.name = name;
        this.cuisine = cuisine;
        this.category = category;
        this.difficulty = difficulty;
        this.totalTimeMinutes = totalTimeMinutes;
        this.matchScore = matchScore;
    }

    public String getRecipeId() { return recipeId; }
    public void setRecipeId(String recipeId) { this.recipeId = recipeId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCuisine() { return cuisine; }
    public void setCuisine(String cuisine) { this.cuisine = cuisine; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public int getTotalTimeMinutes() { return totalTimeMinutes; }
    public void setTotalTimeMinutes(int totalTimeMinutes) { this.totalTimeMinutes = totalTimeMinutes; }

    public double getMatchScore() { return matchScore; }
    public void setMatchScore(double matchScore) { this.matchScore = matchScore; }
}
