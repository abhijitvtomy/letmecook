package com.letmecook.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;

public class Ingredient {
    private String name;
    private Double quantity;
    private String unit;
    private String category;
    private List<String> substitutes = new ArrayList<>();
    
    @JsonProperty("prep_note")
    private String prepNote;

    public Ingredient() {}

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Double getQuantity() { return quantity; }
    public void setQuantity(Double quantity) { this.quantity = quantity; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public List<String> getSubstitutes() { return substitutes; }
    public void setSubstitutes(List<String> substitutes) { this.substitutes = substitutes != null ? substitutes : new ArrayList<>(); }

    public String getPrepNote() { return prepNote; }
    public void setPrepNote(String prepNote) { this.prepNote = prepNote; }
}
