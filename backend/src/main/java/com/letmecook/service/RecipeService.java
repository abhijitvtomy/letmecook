package com.letmecook.service;

import com.letmecook.model.Ingredient;
import com.letmecook.model.Recipe;
import com.letmecook.model.RecipeStep;
import com.letmecook.model.Technique;
import com.letmecook.repository.RecipeRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

    private static final Pattern HEADING_PATTERN = Pattern.compile("^#{1,4}\\s+(.+)$");
    private static final Pattern STEP_START_PATTERN = Pattern.compile(
            "^\\s*(?:#{1,4}\\s*)?(?:\\*{1,2})?(?:Step\\s+)?(\\d+)[.):\\-]+\\s*(.+)$",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern BULLET_PATTERN = Pattern.compile("^\\s*[-*•]\\s+(.+)$");
    private static final Pattern MINUTES_PATTERN = Pattern.compile("(\\d+)(?:\\s*[-–]\\s*(\\d+))?\\s*(?:min|mins|minute|minutes)\\b", Pattern.CASE_INSENSITIVE);

    /**
     * Parses a Markdown recipe response from Gemini into a structured Recipe object
     * so Cook With Me works even for dishes not stored in recipes.db.
     */
    public Optional<Recipe> parseGeneratedRecipe(String markdown, String fallbackTitle, String imageUrl) {
        if (markdown == null || markdown.isBlank()) {
            return Optional.empty();
        }

        String title = null;
        List<Ingredient> ingredients = new ArrayList<>();
        List<RecipeStep> steps = new ArrayList<>();
        List<String> safetyNotes = new ArrayList<>();

        String section = "intro";
        RecipeStep currentStep = null;

        for (String rawLine : markdown.split("\\r?\\n")) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.equals("---")) {
                continue;
            }

            Matcher headingMatcher = HEADING_PATTERN.matcher(line);
            if (headingMatcher.matches()) {
                String heading = stripMarkdown(headingMatcher.group(1));
                String lowerHeading = heading.toLowerCase();

                if (lowerHeading.contains("ingredient")) {
                    section = "ingredients";
                    continue;
                } else if (lowerHeading.contains("step") || lowerHeading.contains("instruction")
                        || lowerHeading.contains("method") || lowerHeading.contains("direction")
                        || lowerHeading.contains("preparation")) {
                    // Check if heading itself is "Step 1: ..."
                    Matcher stepInHeading = STEP_START_PATTERN.matcher(line);
                    if (stepInHeading.matches()) {
                        section = "steps";
                        currentStep = startNewStep(steps, stepInHeading.group(1), stepInHeading.group(2));
                    } else {
                        section = "steps";
                    }
                    continue;
                } else if (lowerHeading.contains("technique")) {
                    section = "techniques";
                    currentStep = null;
                    continue;
                } else if (lowerHeading.contains("safety")) {
                    section = "safety";
                    currentStep = null;
                    continue;
                } else if (lowerHeading.contains("finished presentation")) {
                    break;
                } else if (title == null && !lowerHeading.contains("note") && !lowerHeading.contains("tip")
                        && !lowerHeading.contains("equipment")) {
                    title = heading;
                    continue;
                }
            }

            if (section.equals("techniques") || section.equals("safety")) {
                if (section.equals("safety")) {
                    Matcher bullet = BULLET_PATTERN.matcher(line);
                    if (bullet.matches()) {
                        safetyNotes.add(stripMarkdown(bullet.group(1)));
                    }
                }
                continue;
            }

            Matcher stepMatcher = STEP_START_PATTERN.matcher(line);
            if (stepMatcher.matches()) {
                section = "steps";
                currentStep = startNewStep(steps, stepMatcher.group(1), stepMatcher.group(2));
                continue;
            }

            Matcher bulletMatcher = BULLET_PATTERN.matcher(line);
            if (bulletMatcher.matches()) {
                String bulletText = bulletMatcher.group(1).trim();
                if (section.equals("ingredients")) {
                    Ingredient ing = new Ingredient();
                    ing.setName(stripMarkdown(bulletText));
                    ing.setUnit("");
                    ingredients.add(ing);
                } else if (section.equals("steps") && currentStep != null) {
                    applyStepDetail(currentStep, bulletText);
                }
            } else if (section.equals("steps") && currentStep != null && !line.startsWith("#")) {
                String clean = stripMarkdown(line);
                if (!clean.isEmpty()) {
                    applyStepDetailOrAppend(currentStep, line, clean);
                }
            }
        }

        if (steps.size() < 2) {
            return Optional.empty();
        }

        Recipe recipe = new Recipe();
        recipe.setId("ai-" + UUID.randomUUID().toString().substring(0, 8));
        recipe.setName((title != null && !title.isBlank()) ? title : ((fallbackTitle != null && !fallbackTitle.isBlank()) ? fallbackTitle : "Custom Recipe"));
        recipe.setDifficulty("Guided");
        recipe.setImageUrl(imageUrl);
        recipe.setIngredients(ingredients);
        recipe.setSteps(steps);
        recipe.setSafetyNotes(safetyNotes);
        recipe.setTotalTimeMinutes(estimateTotalMinutes(steps));
        return Optional.of(recipe);
    }

    private RecipeStep startNewStep(List<RecipeStep> steps, String numStr, String rest) {
        RecipeStep step = new RecipeStep();
        try {
            step.setStepNumber(Integer.parseInt(numStr));
        } catch (NumberFormatException e) {
            step.setStepNumber(steps.size() + 1);
        }
        String cleanRest = stripMarkdown(rest);
        step.setInstruction(cleanRest);
        steps.add(step);
        return step;
    }

    private void applyStepDetail(RecipeStep step, String rawBullet) {
        String clean = stripMarkdown(rawBullet);
        String lower = clean.toLowerCase();
        if (lower.startsWith("action:")) {
            String action = clean.substring(clean.indexOf(':') + 1).trim();
            if (!action.isEmpty()) {
                if (step.getInstruction() == null || step.getInstruction().isBlank()
                        || step.getInstruction().length() < 40) {
                    step.setPhase(step.getInstruction());
                    step.setInstruction(action);
                } else {
                    step.setInstruction(step.getInstruction() + " — " + action);
                }
            }
        } else if (lower.startsWith("exact time") || lower.startsWith("time") || lower.startsWith("duration")) {
            String val = extractAfterColon(clean);
            if (!val.isEmpty()) {
                step.setDuration(val);
                Matcher m = MINUTES_PATTERN.matcher(val);
                if (m.find()) {
                    try {
                        step.setDurationMinutes(Integer.parseInt(m.group(m.group(2) != null ? 2 : 1)));
                    } catch (NumberFormatException ignored) {}
                }
            }
        } else if (lower.startsWith("heat") || lower.startsWith("temperature") || lower.startsWith("temp")) {
            String val = extractAfterColon(clean);
            if (!val.isEmpty()) {
                step.setTemperature(val);
            }
        } else if (lower.startsWith("visual cue") || lower.startsWith("cue")) {
            String val = extractAfterColon(clean);
            if (!val.isEmpty()) {
                step.setVisualCue(val);
            }
        } else if (lower.startsWith("tip")) {
            String val = extractAfterColon(clean);
            if (!val.isEmpty()) {
                step.setTips(val);
            }
        } else if (!clean.isEmpty()) {
            step.setInstruction((step.getInstruction() == null || step.getInstruction().isBlank())
                    ? clean
                    : step.getInstruction() + " " + clean);
        }
    }

    private void applyStepDetailOrAppend(RecipeStep step, String rawLine, String cleanLine) {
        String lower = cleanLine.toLowerCase();
        if (lower.startsWith("action:") || lower.startsWith("exact time") || lower.startsWith("duration:")
                || lower.startsWith("heat") || lower.startsWith("temperature:") || lower.startsWith("visual cue:")) {
            applyStepDetail(step, rawLine);
        } else {
            step.setInstruction((step.getInstruction() == null || step.getInstruction().isBlank())
                    ? cleanLine
                    : step.getInstruction() + " " + cleanLine);
        }
    }

    private String extractAfterColon(String text) {
        int idx = text.indexOf(':');
        return idx >= 0 ? text.substring(idx + 1).trim() : text.trim();
    }

    private String stripMarkdown(String text) {
        if (text == null) return "";
        return text.replaceAll("\\*\\*|__|`|\\*", "").trim();
    }

    private int estimateTotalMinutes(List<RecipeStep> steps) {
        int sum = 0;
        for (RecipeStep s : steps) {
            if (s.getDurationMinutes() != null) {
                sum += s.getDurationMinutes();
            }
        }
        return sum;
    }
}
