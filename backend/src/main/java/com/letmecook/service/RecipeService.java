package com.letmecook.service;

import com.letmecook.model.Ingredient;
import com.letmecook.model.Recipe;
import com.letmecook.model.RecipeStep;
import com.letmecook.model.Technique;
import com.letmecook.repository.RecipeRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class RecipeService {

    private final RecipeRepository recipeRepository;
    private final TechniqueService techniqueService;

    public RecipeService(RecipeRepository recipeRepository, TechniqueService techniqueService) {
        this.recipeRepository = recipeRepository;
        this.techniqueService = techniqueService;
    }

    public Optional<Recipe> getRecipe(String recipeId) {
        return recipeRepository.findById(recipeId);
    }

    public List<Recipe> listRecipes(int page, int perPage, String cuisine, String category) {
        return recipeRepository.findAll(page, perPage, cuisine, category, null);
    }

    public String buildRagContext(Recipe recipe, Integer stepNumber) {
        if (recipe == null) {
            return "No recipe context provided.";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Recipe: ").append(recipe.getName()).append("\n");
        sb.append("Difficulty: ").append(recipe.getDifficulty()).append("\n");
        sb.append("Total Time: ").append(recipe.getTotalTimeMinutes()).append(" mins\n\n");

        sb.append("Ingredients:\n");
        for (Ingredient ing : recipe.getIngredients()) {
            sb.append("- ").append(ing.getQuantity() != null ? ing.getQuantity() : "")
              .append(" ").append(ing.getUnit() != null ? ing.getUnit() : "")
              .append(" ").append(ing.getName());
            if (ing.getSubstitutes() != null && !ing.getSubstitutes().isEmpty()) {
                sb.append(" (Subs: ").append(String.join(", ", ing.getSubstitutes())).append(")");
            }
            sb.append("\n");
        }

        sb.append("\nSteps:\n");
        for (RecipeStep step : recipe.getSteps()) {
            boolean isCurrent = stepNumber != null && stepNumber == step.getStepNumber();
            if (isCurrent) {
                sb.append(">>> CURRENT STEP <<< ");
            }
            sb.append("Step ").append(step.getStepNumber()).append(": ").append(step.getInstruction()).append("\n");
            if (step.getDurationMinutes() != null) {
                sb.append("  Duration: ").append(step.getDurationMinutes()).append(" mins\n");
            }
            if (step.getTemperature() != null) {
                sb.append("  Temp: ").append(step.getTemperature()).append("\n");
            }
            if (step.getVisualCue() != null) {
                sb.append("  Visual Cue: ").append(step.getVisualCue()).append("\n");
            }
        }

        List<String> techIds = recipe.getTechniquesReferenced();
        if (techIds != null && !techIds.isEmpty()) {
            List<Technique> techniques = techniqueService.getTechniquesForRecipe(techIds);
            if (!techniques.isEmpty()) {
                sb.append("\nSpecial Culinary Techniques (EXPLAIN THESE THOROUGHLY TO THE USER):\n");
                for (Technique t : techniques) {
                    sb.append("### Technique: ").append(t.getName()).append("\n");
                    sb.append("- What it is: ").append(t.getDefinition()).append("\n");
                    if (t.getWhyItsDone() != null) {
                        sb.append("- Why it is done: ").append(t.getWhyItsDone()).append("\n");
                    }
                    if (t.getHowTo() != null && !t.getHowTo().isEmpty()) {
                        sb.append("- How to do it: ").append(String.join("; ", t.getHowTo())).append("\n");
                    }
                    if (t.getCommonMistakes() != null && !t.getCommonMistakes().isEmpty()) {
                        sb.append("- Mistakes to avoid: ").append(String.join("; ", t.getCommonMistakes())).append("\n");
                    }
                }
            }
        }

        if (recipe.getSafetyNotes() != null && !recipe.getSafetyNotes().isEmpty()) {
            sb.append("\nSafety Notes:\n");
            for (String note : recipe.getSafetyNotes()) {
                sb.append("- ").append(note).append("\n");
            }
        }

        return sb.toString();
    }
}
