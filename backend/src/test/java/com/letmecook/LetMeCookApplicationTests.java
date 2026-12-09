package com.letmecook;

import com.letmecook.model.Recipe;
import com.letmecook.repository.RecipeRepository;
import com.letmecook.service.RecipeService;
import com.letmecook.service.SafetyService;
import com.letmecook.service.TechniqueService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class LetMeCookApplicationTests {

    @Autowired
    private RecipeRepository recipeRepository;

    @Autowired
    private TechniqueService techniqueService;

    @Autowired
    private SafetyService safetyService;

    @Autowired
    private RecipeService recipeService;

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

    @Test
    void testParseGeneratedRecipeEnablesCookWithMe() {
        String sampleMarkdown = """
                ## Pressure Cooker Vegetable Pulao

                ### Ingredients
                - 1 cup basmati rice
                - 1 cup mixed vegetables

                ### Steps
                1. **Saute Spices**
                * **Action**: Heat ghee and saute whole spices in the pressure cooker.
                * **Exact Time/Duration**: 2 minutes
                * **Heat Level / Temperature**: Medium heat
                * **Visual Cue**: Spices crackle and turn fragrant.

                2. **Pressure Cook**
                * **Action**: Add rice, vegetables, and water, then close the lid.
                * **Exact Time/Duration**: 8-10 minutes
                * **Heat Level / Temperature**: Medium-high heat
                * **Visual Cue**: 2 whistles followed by natural pressure release.
                """;

        Optional<Recipe> parsed = recipeService.parseGeneratedRecipe(sampleMarkdown, "Pulao", "https://example.com/pulao.jpg");
        assertTrue(parsed.isPresent(), "AI-generated recipe markdown should parse into a Recipe");
        assertEquals("Pressure Cooker Vegetable Pulao", parsed.get().getName());
        assertEquals(2, parsed.get().getIngredients().size());
        assertEquals(2, parsed.get().getSteps().size());
        assertEquals("2 minutes", parsed.get().getSteps().get(0).getDuration());
        assertEquals("Medium heat", parsed.get().getSteps().get(0).getTemperature());
        assertEquals("Spices crackle and turn fragrant.", parsed.get().getSteps().get(0).getVisualCue());
        assertEquals(10, parsed.get().getSteps().get(1).getDurationMinutes());

        Optional<Recipe> nonRecipe = recipeService.parseGeneratedRecipe("Yes, you can reduce the water to 1.5 cups in a pressure cooker.", "Pulao", null);
        assertTrue(nonRecipe.isEmpty(), "Short Q&A without multi-step recipe should not produce a Recipe card");
    }
}
