package com.letmecook.controller;

import com.letmecook.model.Recipe;
import com.letmecook.service.SearchService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping({"", "/"})
    public List<Recipe> search(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) String cuisine,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String difficulty,
            @RequestParam(defaultValue = "10") int limit) {
        return searchService.searchRecipes(q, cuisine, category, difficulty, limit);
    }
}
