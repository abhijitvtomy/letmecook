package com.letmecook.controller;

import com.letmecook.model.ImageIdentifyResponse;
import com.letmecook.model.ImageRequest;
import com.letmecook.model.Recipe;
import com.letmecook.service.GeminiService;
import com.letmecook.service.SearchService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/image")
public class ImageController {

    private final GeminiService geminiService;
    private final SearchService searchService;

    public ImageController(GeminiService geminiService, SearchService searchService) {
        this.geminiService = geminiService;
        this.searchService = searchService;
    }

    @PostMapping("/identify")
    public ImageIdentifyResponse identify(@RequestBody ImageRequest request) {
        Map<String, Object> dishInfo = geminiService.identifyDish(request.getImageBase64());
        String dishName = (String) dishInfo.getOrDefault("dish_name", "");
        double confidence = (double) dishInfo.getOrDefault("confidence", 0.0);
        String description = (String) dishInfo.getOrDefault("description", "");

        String recipeId = null;
        if (dishName != null && !dishName.isBlank() && !"Unknown".equalsIgnoreCase(dishName)) {
            List<Recipe> matches = searchService.searchRecipes(dishName, null, null, null, 1);
            if (!matches.isEmpty()) {
                recipeId = matches.get(0).getId();
            }
        }

        return new ImageIdentifyResponse(dishName, confidence, recipeId, description);
    }
}
