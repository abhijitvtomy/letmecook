package com.letmecook.repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.letmecook.model.Ingredient;
import com.letmecook.model.NutritionInfo;
import com.letmecook.model.Recipe;
import com.letmecook.model.RecipeStep;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.io.File;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

@Repository
public class RecipeRepository {

    private final String dbUrl;
    private final ObjectMapper objectMapper;

    public RecipeRepository(@Value("${letmecook.database.path:data/recipes.db}") String dbPath, ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        // Resolve absolute path or fallback to D:/letmecook/backend/app/data/recipes.db if needed
        File dbFile = new File(dbPath);
        if (!dbFile.exists()) {
            File alt = new File("D:/letmecook/backend/app/data/recipes.db");
            if (alt.exists()) {
                dbFile = alt;
            }
        }
        this.dbUrl = "jdbc:sqlite:" + dbFile.getAbsolutePath();
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(dbUrl);
    }

    public Optional<Recipe> findById(String id) {
        String sql = "SELECT * FROM recipes WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.ofNullable(mapRowToRecipe(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return Optional.empty();
    }

    public List<Recipe> findAll(int page, int perPage, String cuisine, String category, String difficulty) {
        StringBuilder sql = new StringBuilder("SELECT * FROM recipes WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (cuisine != null && !cuisine.isBlank()) {
            sql.append(" AND LOWER(cuisine) = LOWER(?)");
            params.add(cuisine);
        }
        if (category != null && !category.isBlank()) {
            sql.append(" AND LOWER(category) = LOWER(?)");
            params.add(category);
        }
        if (difficulty != null && !difficulty.isBlank()) {
            sql.append(" AND LOWER(difficulty) = LOWER(?)");
            params.add(difficulty);
        }

        int offset = Math.max(0, (page - 1) * perPage);
        sql.append(" LIMIT ? OFFSET ?");
        params.add(perPage);
        params.add(offset);

        List<Recipe> recipes = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Recipe r = mapRowToRecipe(rs);
                    if (r != null) recipes.add(r);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return recipes;
    }

    public List<Recipe> searchFtsOrLike(String query, String cuisine, String category, String difficulty, int limit) {
        List<Recipe> results = new ArrayList<>();
        // Try FTS5 first, fallback to LIKE search if FTS syntax error or table missing
        boolean ftsSucceeded = false;
        if (query != null && !query.isBlank()) {
            try {
                results = searchFts(query, cuisine, category, difficulty, limit);
                ftsSucceeded = true;
            } catch (Exception ignored) {}
        }

        if (!ftsSucceeded || results.isEmpty()) {
            results = searchLike(query, cuisine, category, difficulty, limit);
        }
        return results;
    }

    private List<Recipe> searchFts(String query, String cuisine, String category, String difficulty, int limit) throws SQLException {
        StringBuilder sql = new StringBuilder("""
            SELECT r.*, rank as match_score
            FROM recipes_fts f
            JOIN recipes r ON r.rowid = f.rowid
            WHERE 1=1
        """);
        List<Object> params = new ArrayList<>();

        String cleaned = query.replaceAll("[^a-zA-Z0-9\\s]", " ").trim();
        if (!cleaned.isBlank()) {
            StringBuilder terms = new StringBuilder();
            for (String term : cleaned.split("\\s+")) {
                if (!term.isBlank()) {
                    terms.append("\"").append(term).append("\"* ");
                }
            }
            sql.append(" AND recipes_fts MATCH ?");
            params.add(terms.toString().trim());
        }

        if (cuisine != null && !cuisine.isBlank()) {
            sql.append(" AND LOWER(r.cuisine) = LOWER(?)");
            params.add(cuisine);
        }
        if (category != null && !category.isBlank()) {
            sql.append(" AND LOWER(r.category) = LOWER(?)");
            params.add(category);
        }
        if (difficulty != null && !difficulty.isBlank()) {
            sql.append(" AND LOWER(r.difficulty) = LOWER(?)");
            params.add(difficulty);
        }

        sql.append(" ORDER BY match_score LIMIT ?");
        params.add(limit);

        List<Recipe> list = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Recipe r = mapRowToRecipe(rs);
                    if (r != null) list.add(r);
                }
            }
        }
        return list;
    }

    private List<Recipe> searchLike(String query, String cuisine, String category, String difficulty, int limit) {
        StringBuilder sql = new StringBuilder("SELECT * FROM recipes WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (query != null && !query.isBlank()) {
            sql.append(" AND (LOWER(name) LIKE ? OR LOWER(aliases) LIKE ? OR LOWER(ingredients) LIKE ?)");
            String term = "%" + query.trim().toLowerCase() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
        }
        if (cuisine != null && !cuisine.isBlank()) {
            sql.append(" AND LOWER(cuisine) = LOWER(?)");
            params.add(cuisine);
        }
        if (category != null && !category.isBlank()) {
            sql.append(" AND LOWER(category) = LOWER(?)");
            params.add(category);
        }
        if (difficulty != null && !difficulty.isBlank()) {
            sql.append(" AND LOWER(difficulty) = LOWER(?)");
            params.add(difficulty);
        }

        sql.append(" LIMIT ?");
        params.add(limit);

        List<Recipe> list = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Recipe r = mapRowToRecipe(rs);
                    if (r != null) list.add(r);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private Recipe mapRowToRecipe(ResultSet rs) {
        try {
            Recipe r = new Recipe();
            r.setId(rs.getString("id"));
            r.setName(rs.getString("name"));
            r.setCuisine(rs.getString("cuisine"));
            r.setCategory(rs.getString("category"));
            r.setSubCategory(rs.getString("sub_category"));
            r.setDifficulty(rs.getString("difficulty"));
            r.setServings(rs.getInt("servings"));
            r.setPrepTimeMinutes(rs.getInt("prep_time_minutes"));
            r.setCookTimeMinutes(rs.getInt("cook_time_minutes"));
            r.setTotalTimeMinutes(rs.getInt("total_time_minutes"));
            r.setSource(rs.getString("source"));
            r.setImageUrl(rs.getString("image_url"));

            String aliasesJson = rs.getString("aliases");
            if (aliasesJson != null && !aliasesJson.isBlank()) {
                r.setAliases(objectMapper.readValue(aliasesJson, new TypeReference<List<String>>() {}));
            }

            String dietaryJson = rs.getString("dietary_tags");
            if (dietaryJson != null && !dietaryJson.isBlank()) {
                r.setDietaryTags(objectMapper.readValue(dietaryJson, new TypeReference<List<String>>() {}));
            }

            String ingredientsJson = rs.getString("ingredients");
            if (ingredientsJson != null && !ingredientsJson.isBlank()) {
                r.setIngredients(objectMapper.readValue(ingredientsJson, new TypeReference<List<Ingredient>>() {}));
            }

            String stepsJson = rs.getString("steps");
            if (stepsJson != null && !stepsJson.isBlank()) {
                r.setSteps(objectMapper.readValue(stepsJson, new TypeReference<List<RecipeStep>>() {}));
            }

            String techJson = rs.getString("techniques_referenced");
            if (techJson != null && !techJson.isBlank()) {
                r.setTechniquesReferenced(objectMapper.readValue(techJson, new TypeReference<List<String>>() {}));
            }

            String nutritionJson = rs.getString("nutrition_per_serving");
            if (nutritionJson != null && !nutritionJson.isBlank()) {
                r.setNutritionPerServing(objectMapper.readValue(nutritionJson, NutritionInfo.class));
            }

            String safetyJson = rs.getString("safety_notes");
            if (safetyJson != null && !safetyJson.isBlank()) {
                r.setSafetyNotes(objectMapper.readValue(safetyJson, new TypeReference<List<String>>() {}));
            }

            return r;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
