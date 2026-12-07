package com.letmecook;

import com.letmecook.model.Recipe;
import com.letmecook.repository.RecipeRepository;
import com.letmecook.service.SafetyService;
import com.letmecook.service.TechniqueService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class LetMeCookApplicationTests {

    @Autowired
    private RecipeRepository recipeRepository;

    @Autowired
    private TechniqueService techniqueService;

    @Autowired
    private SafetyService safetyService;

    @Test
    void contextLoads() {
        assertNotNull(recipeRepository);
        assertNotNull(techniqueService);
        assertNotNull(safetyService);
    }

    @Test
    void testRecipesDatabaseLoaded() {
        List<Recipe> recipes = recipeRepository.findAll(1, 10, null, null, null);
        assertNotNull(recipes);
        assertFalse(recipes.isEmpty(), "Recipes should be loaded from SQLite database");
        System.out.println("Loaded " + recipes.size() + " sample recipes. First recipe: " + recipes.get(0).getName());
    }

    @Test
    void testTechniquesLoaded() {
        assertFalse(techniqueService.getAllTechniques().isEmpty(), "Techniques should be loaded from techniques.json");
        System.out.println("Loaded " + techniqueService.getAllTechniques().size() + " techniques.");
    }

    @Test
    void testSafetyLoaded() {
        assertFalse(safetyService.getAllGuidelines().isEmpty(), "Safety guidelines should be loaded from safety.json");
        System.out.println("Loaded " + safetyService.getAllGuidelines().size() + " safety guidelines.");
    }
}
