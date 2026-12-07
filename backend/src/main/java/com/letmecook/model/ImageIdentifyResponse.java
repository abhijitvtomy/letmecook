package com.letmecook.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ImageIdentifyResponse {
    @JsonProperty("dish_name")
    private String dishName;

    private double confidence;

    @JsonProperty("recipe_id")
    private String recipeId;

    private String message;

    public ImageIdentifyResponse() {}

    public ImageIdentifyResponse(String dishName, double confidence, String recipeId, String message) {
        this.dishName = dishName;
        this.confidence = confidence;
        this.recipeId = recipeId;
        this.message = message;
    }

    public String getDishName() { return dishName; }
    public void setDishName(String dishName) { this.dishName = dishName; }

    public double getConfidence() { return confidence; }
    public void setConfidence(double confidence) { this.confidence = confidence; }

    public String getRecipeId() { return recipeId; }
    public void setRecipeId(String recipeId) { this.recipeId = recipeId; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
