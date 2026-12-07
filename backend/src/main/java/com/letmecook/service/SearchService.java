package com.letmecook.service;

import com.letmecook.model.Recipe;
import com.letmecook.repository.RecipeRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SearchService {

    private final RecipeRepository recipeRepository;

    public SearchService(RecipeRepository recipeRepository) {
        this.recipeRepository = recipeRepository;
    }

    public List<Recipe> searchRecipes(String query, String cuisine, String category, String difficulty, Integer limit) {
        int effectiveLimit = (limit != null && limit > 0) ? limit : 10;
        return recipeRepository.searchFtsOrLike(query, cuisine, category, difficulty, effectiveLimit);
    }
}
