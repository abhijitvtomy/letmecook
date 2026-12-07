package com.letmecook.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;

public class Recipe {
    private String id;
    private String name;
    private List<String> aliases = new ArrayList<>();
    private String cuisine;
    private String category;

    @JsonProperty("sub_category")
    private String subCategory;

    private String difficulty;
    private int servings;

    @JsonProperty("prep_time_minutes")
    private int prepTimeMinutes;

    @JsonProperty("cook_time_minutes")
    private int cookTimeMinutes;

    @JsonProperty("total_time_minutes")
    private int totalTimeMinutes;

    @JsonProperty("dietary_tags")
    private List<String> dietaryTags = new ArrayList<>();

    private List<Ingredient> ingredients = new ArrayList<>();
    private List<RecipeStep> steps = new ArrayList<>();

    @JsonProperty("techniques_referenced")
    private List<String> techniquesReferenced = new ArrayList<>();

    @JsonProperty("nutrition_per_serving")
    private NutritionInfo nutritionPerServing;

    @JsonProperty("safety_notes")
    private List<String> safetyNotes = new ArrayList<>();

    private String source;

    @JsonProperty("image_url")
    private String imageUrl;

    public Recipe() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public List<String> getAliases() { return aliases; }
    public void setAliases(List<String> aliases) { this.aliases = aliases != null ? aliases : new ArrayList<>(); }

    public String getCuisine() { return cuisine; }
    public void setCuisine(String cuisine) { this.cuisine = cuisine; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getSubCategory() { return subCategory; }
    public void setSubCategory(String subCategory) { this.subCategory = subCategory; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public int getServings() { return servings; }
    public void setServings(int servings) { this.servings = servings; }

    public int getPrepTimeMinutes() { return prepTimeMinutes; }
    public void setPrepTimeMinutes(int prepTimeMinutes) { this.prepTimeMinutes = prepTimeMinutes; }

    public int getCookTimeMinutes() { return cookTimeMinutes; }
    public void setCookTimeMinutes(int cookTimeMinutes) { this.cookTimeMinutes = cookTimeMinutes; }

    public int getTotalTimeMinutes() { return totalTimeMinutes; }
    public void setTotalTimeMinutes(int totalTimeMinutes) { this.totalTimeMinutes = totalTimeMinutes; }

    public List<String> getDietaryTags() { return dietaryTags; }
    public void setDietaryTags(List<String> dietaryTags) { this.dietaryTags = dietaryTags != null ? dietaryTags : new ArrayList<>(); }

    public List<Ingredient> getIngredients() { return ingredients; }
    public void setIngredients(List<Ingredient> ingredients) { this.ingredients = ingredients != null ? ingredients : new ArrayList<>(); }

    public List<RecipeStep> getSteps() { return steps; }
    public void setSteps(List<RecipeStep> steps) { this.steps = steps != null ? steps : new ArrayList<>(); }

    public List<String> getTechniquesReferenced() { return techniquesReferenced; }
    public void setTechniquesReferenced(List<String> techniquesReferenced) { this.techniquesReferenced = techniquesReferenced != null ? techniquesReferenced : new ArrayList<>(); }

    public NutritionInfo getNutritionPerServing() { return nutritionPerServing; }
    public void setNutritionPerServing(NutritionInfo nutritionPerServing) { this.nutritionPerServing = nutritionPerServing; }

    public List<String> getSafetyNotes() { return safetyNotes; }
    public void setSafetyNotes(List<String> safetyNotes) { this.safetyNotes = safetyNotes != null ? safetyNotes : new ArrayList<>(); }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
}
