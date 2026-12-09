package com.letmecook.controller;

import com.letmecook.model.*;
import com.letmecook.service.GeminiService;
import com.letmecook.service.ImageService;
import com.letmecook.service.RecipeService;
import com.letmecook.service.SearchService;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final GeminiService geminiService;
    private final RecipeService recipeService;
    private final SearchService searchService;
    private final ImageService imageService;

    // In-memory conversation state
    public static class ConversationState {
        public List<ChatMessage> history = new ArrayList<>();
        public String currentRecipeId = null;
        public String currentDishName = null;
        public Integer currentStep = null;
    }

    private static final int MAX_HISTORY_MESSAGES = 8;
    private static final int MAX_HISTORY_ASSISTANT_CHARS = 1200;

    private final Map<String, ConversationState> conversations = new ConcurrentHashMap<>();

    private static final String SYSTEM_PROMPT = """
        You are LetMeCook, a strict and precise AI master cooking assistant. Your mission is to provide accurate, reliable, step-by-step recipes and answer culinary questions without guessing.

        Follow these rules with absolute discipline:

        1. **STRUCTURED & EXPLICIT STEPS**:
           - Provide each necessary step numbered clearly and explicitly.
           - For every step, specify:
             * **Action**: Exactly what to do in clear, direct language.
             * **Exact Time/Duration**: (e.g. "Cook for 8–10 minutes", "Marinate for 30 minutes"). Never write vague phrases like "cook until done".
             * **Heat Level / Temperature**: (e.g. "Medium-high heat (~375°F / 190°C)").
             * **Visual Cue**: Explicit physical indication that the step is finished (e.g. "The onions become deep golden brown with crispy edges, not burnt").

        2. **SPECIAL COOKING TECHNIQUES (MANDATORY)**:
           - If any specialized technique is involved (e.g. Double boiling, Dum cooking, Searing, Deglazing, Blanching, Tempering/Tadka, Emulsification):
             * Explain **WHAT IT IS**: Define the technique in plain language.
             * Explain **WHY IT IS DONE**: The culinary science/purpose (e.g. "Prevents chocolate from scorching by providing indirect, gentle steam heat").
             * Explain **HOW TO PERFORM IT PROPERLY**: Key steps and common mistakes to avoid.

        3. **CONVERSATIONAL Q&A & FOLLOW-UPS**:
           - Answer ANY follow-up question the user asks about the dish (substitutions, scaling, fixing mistakes like too much salt, equipment alternatives, storage, reheating).
           - Relate answers directly to the active recipe context.

        4. **FOOD SAFETY FIRST**:
           - Always state crucial safety notes (e.g. safe internal meat temperatures such as 165°F / 74°C for chicken, cross-contamination warnings, hot oil safety).

        5. **SOURCE OF TRUTH**:
           - Use the provided recipe database context as the primary source of truth. If the user asks for a recipe that is not in the database, you can formulate a strict, professional recipe using the same rigorous format, but explicitly note it is generated from culinary best practices.
        """;

    private static final Set<String> STOP_WORDS = Set.of(
            "how", "do", "can", "i", "make", "cook", "prepare", "recipe", "for", "the", "a", "an",
            "to", "of", "and", "in", "with", "on", "at", "by", "from", "up", "about", "into", "over",
            "after", "what", "is", "are", "was", "were", "tell", "show", "me", "give", "want", "please",
            "help", "hello", "hi", "hey", "good", "morning", "evening", "thanks", "thank", "you",
            "steps", "time", "temperature", "heat", "duration", "next", "step", "first", "last",
            "actually", "switch", "let", "us", "now", "instead", "another", "one", "best", "delicious"
    );

    private static final List<String> FOLLOW_UP_INDICATORS = List.of(
            "substitute", "instead of", "instead", "alternative", "replace", "without", "skip",
            "heat", "temperature", "flame", "next step", "step", "minutes", "how long", "how much",
            "leftover", "store", "freeze", "salt", "spicy", "sweet", "reheat", "cook for",
            "cooker", "pressure cooker", "instant pot", "air fryer", "oven", "microwave",
            "pan", "pot", "skillet", "wok", "grill", "blender", "mixer", "kettle",
            "what if", "wt if", "how about", "can i", "could i", "should i", "do i", "is it",
            "double", "half", "scale", "servings", "thick", "thin", "water", "oil", "butter",
            "burnt", "raw", "crispy", "soft", "tip", "why", "explain", "technique"
    );

    private static final Set<String> GREETING_WORDS = Set.of(
            "hey", "hi", "hello", "yo", "sup", "hola", "thanks", "thank you",
            "ok", "okay", "bye", "goodbye", "good morning", "good afternoon", "good evening"
    );

    public ChatController(GeminiService geminiService, RecipeService recipeService,
                          SearchService searchService, ImageService imageService) {
        this.geminiService = geminiService;
        this.recipeService = recipeService;
        this.searchService = searchService;
        this.imageService = imageService;
    }

    @PostMapping({"", "/"})
    public ChatResponse chat(@RequestBody ChatRequest request) {
        String convId = (request.getConversationId() != null && !request.getConversationId().isBlank())
                ? request.getConversationId()
                : UUID.randomUUID().toString();

        ConversationState state = conversations.computeIfAbsent(convId, k -> new ConversationState());
        String userMessage = request.getMessage() != null ? request.getMessage() : "";

        // Process Image if provided
        if (request.getImageBase64() != null && !request.getImageBase64().isBlank()) {
            Map<String, Object> dishInfo = geminiService.identifyDish(request.getImageBase64());
            String dishName = (String) dishInfo.getOrDefault("dish_name", "");
            List<Recipe> matches = searchService.searchRecipes(dishName, null, null, null, 1);
            if (!matches.isEmpty()) {
                state.currentRecipeId = matches.get(0).getId();
                state.currentStep = 1;
                userMessage = "I uploaded an image of " + dishName + ". " + userMessage;
            }
        }

        String msgLower = userMessage.toLowerCase();

        // Smart dish / recipe detection from user message
        String matchedId = null;
        List<Recipe> allRecipes = recipeService.listRecipes(1, 1000, null, null);
        List<Recipe> sortedRecipes = allRecipes.stream()
                .sorted((a, b) -> Integer.compare(b.getName().length(), a.getName().length()))
                .toList();

        // Priority 1: Exact dish name or alias in user message
        for (Recipe rec : sortedRecipes) {
            String recNameLower = rec.getName().toLowerCase();
            if (recNameLower.length() >= 4 && msgLower.contains(recNameLower)) {
                matchedId = rec.getId();
                break;
            }
            if (rec.getAliases() != null) {
                for (String alias : rec.getAliases()) {
                    if (alias.length() >= 4 && msgLower.contains(alias.toLowerCase())) {
                        matchedId = rec.getId();
                        break;
                    }
                }
            }
            if (matchedId != null) break;
        }

        // Priority 2: Smart multi-word overlap matching
        if (matchedId == null) {
            String cleaned = msgLower.replaceAll("[^a-zA-Z0-9\\s]", " ").trim();
            Set<String> userWords = Arrays.stream(cleaned.split("\\s+"))
                    .filter(w -> !STOP_WORDS.contains(w) && w.length() > 2)
                    .collect(Collectors.toSet());

            if (userWords.size() >= 2) {
                double bestScore = 0.0;
                String bestId = null;

                for (Recipe rec : allRecipes) {
                    Set<String> recWords = Arrays.stream(rec.getName().toLowerCase().split("\\s+"))
                            .filter(w -> w.length() > 2)
                            .collect(Collectors.toSet());

                    if (!recWords.isEmpty()) {
                        long intersectionCount = userWords.stream().filter(recWords::contains).count();
                        double score = (double) intersectionCount / recWords.size();
                        if (score >= 0.75 && score > bestScore) {
                            bestScore = score;
                            bestId = rec.getId();
                        }
                    }
                }
                if (bestId != null) {
                    matchedId = bestId;
                }
            }
        }

        // Check if follow up (for either DB recipe or previously generated AI dish)
        boolean hasActiveDish = state.currentRecipeId != null || state.currentDishName != null;
        boolean explicitNewRecipeRequest = msgLower.contains("recipe for ") || msgLower.contains("how to make ")
                || msgLower.contains("how do i make ") || msgLower.contains("how can i make ");
        boolean mentionsActiveDish = state.currentDishName != null && msgLower.contains(state.currentDishName.toLowerCase());

        boolean isFollowUp = false;
        if (hasActiveDish && (!explicitNewRecipeRequest || mentionsActiveDish)) {
            isFollowUp = mentionsActiveDish || FOLLOW_UP_INDICATORS.stream().anyMatch(msgLower::contains);
            if (!isFollowUp && state.currentRecipeId != null) {
                Optional<Recipe> currRecOpt = recipeService.getRecipe(state.currentRecipeId);
                if (currRecOpt.isPresent()) {
                    Recipe currRec = currRecOpt.get();
                    String currName = currRec.getName().toLowerCase();
                    if (msgLower.contains(currName) || (currRec.getAliases() != null && currRec.getAliases().stream().anyMatch(a -> msgLower.contains(a.toLowerCase())))) {
                        isFollowUp = true;
                    }
                }
            }
        }

        if (matchedId != null) {
            state.currentRecipeId = matchedId;
            state.currentDishName = null;
            state.currentStep = 1;
        } else if (!isFollowUp) {
            // User switched to a new topic
            state.currentRecipeId = null;
            state.currentDishName = null;
            state.currentStep = null;
        }

        // RAG Context
        String recipeContext = "";
        Recipe activeRecipe = null;
        if (state.currentRecipeId != null) {
            Optional<Recipe> recOpt = recipeService.getRecipe(state.currentRecipeId);
            if (recOpt.isPresent()) {
                activeRecipe = recOpt.get();
                state.currentDishName = activeRecipe.getName();
                recipeContext = recipeService.buildRagContext(activeRecipe, state.currentStep);
            }
        } else if (isFollowUp && state.currentDishName != null && !state.currentDishName.isBlank()) {
            recipeContext = "Active Dish Topic: " + state.currentDishName;
        }

        String responseText = geminiService.chat(
                userMessage,
                state.history,
                recipeContext,
                SYSTEM_PROMPT
        );

        String normalizedPrompt = msgLower.replaceAll("[^a-zA-Z0-9\\s]", "").trim();
        boolean isGreeting = GREETING_WORDS.contains(normalizedPrompt);
        boolean hasAiError = responseText.startsWith("⚠️");

        // Update History only on valid replies so errors never poison subsequent turns
        if (!hasAiError) {
            state.history.add(new ChatMessage("user", userMessage));
            String trimmedAssistant = responseText.length() > MAX_HISTORY_ASSISTANT_CHARS
                    ? responseText.substring(0, MAX_HISTORY_ASSISTANT_CHARS) + "\n...(truncated)"
                    : responseText;
            state.history.add(new ChatMessage("assistant", trimmedAssistant));
            if (state.history.size() > MAX_HISTORY_MESSAGES) {
                state.history = new ArrayList<>(state.history.subList(state.history.size() - MAX_HISTORY_MESSAGES, state.history.size()));
            }
        }

        // Image enrichment & structured RecipeCard generation (for Cook With Me on all recipes)
        String dishImageUrl = null;
        String dishTitle = state.currentDishName;

        if (!isGreeting && !hasAiError && (activeRecipe != null || normalizedPrompt.length() >= 3)) {
            String imageQueryHint = activeRecipe != null ? activeRecipe.getName() : (isFollowUp ? state.currentDishName : null);
            ImageService.ImageResult imageResult = imageService.fetchDishImage(userMessage, imageQueryHint);
            dishTitle = imageResult.title();
            dishImageUrl = imageResult.imageUrl();

            if (activeRecipe == null) {
                Optional<Recipe> parsedOpt = recipeService.parseGeneratedRecipe(responseText, dishTitle, dishImageUrl);
                if (parsedOpt.isPresent()) {
                    activeRecipe = parsedOpt.get();
                    state.currentDishName = activeRecipe.getName();
                }
            }

            if (dishImageUrl != null && !responseText.contains("![")) {
                responseText += "\n\n---\n\n### 🍽️ " + dishTitle + " — Finished Presentation\n\n![" + dishTitle + "](" + dishImageUrl + ")\n";
            }
        }

        ChatResponse response = new ChatResponse();
        response.setResponse(responseText);
        response.setRecipe(activeRecipe);
        response.setImageUrl(dishImageUrl);
        response.setCurrentStep(state.currentStep);
        response.setConversationId(convId);
        return response;
    }
}
