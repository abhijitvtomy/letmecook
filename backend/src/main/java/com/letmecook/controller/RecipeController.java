package com.letmecook.controller;

import com.letmecook.model.Recipe;
import com.letmecook.service.RecipeService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/recipes")
public class RecipeController {

    private final RecipeService recipeService;

    public RecipeController(RecipeService recipeService) {
        this.recipeService = recipeService;
    }

    @GetMapping({"", "/"})
    public List<Recipe> getRecipes(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10", name = "per_page") int perPage,
            @RequestParam(required = false) String cuisine,
            @RequestParam(required = false) String category) {
        return recipeService.listRecipes(page, perPage, cuisine, category);
    }

    @GetMapping("/{recipeId}")
    public Recipe getRecipeById(@PathVariable String recipeId) {
        return recipeService.getRecipe(recipeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipe not found"));
    }
}
