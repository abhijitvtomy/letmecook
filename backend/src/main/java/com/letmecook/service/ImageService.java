package com.letmecook.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Service
public class ImageService {

    private static final Logger logger = LoggerFactory.getLogger(ImageService.class);

    private final ObjectMapper objectMapper;
    private volatile HttpClient httpClient;
    private final Map<String, ImageResult> imageCache = new ConcurrentHashMap<>();

    public record ImageResult(String title, String imageUrl) {}

    private static final Map<String, String> COMMON_FOOD_IMAGES = new LinkedHashMap<>();

    static {
        // Eggs & Breakfast
        COMMON_FOOD_IMAGES.put("scrambled egg", "https://images.unsplash.com/photo-1525351484163-7529414344d8?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("fried egg", "https://images.unsplash.com/photo-1510693206972-df098062cb71?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("boiled egg", "https://thumb.wikimedia.org/wikipedia/commons/thumb/c/cc/Soft-boiled-egg.jpg/960px-Soft-boiled-egg.jpg");
        COMMON_FOOD_IMAGES.put("poached egg", "https://thumb.wikimedia.org/wikipedia/commons/thumb/6/6b/Fog_Eater_Cafe_-_April_2021_-_Sarah_Stierch_06.jpg/960px-Fog_Eater_Cafe_-_April_2021_-_Sarah_Stierch_06.jpg");
        COMMON_FOOD_IMAGES.put("omelette", "https://images.unsplash.com/photo-1510693206972-df098062cb71?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("egg", "https://images.unsplash.com/photo-1525351484163-7529414344d8?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("pancake", "https://images.unsplash.com/photo-1528207776546-365bb710ee93?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("french toast", "https://images.unsplash.com/photo-1484723091739-30a097e8f929?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("waffle", "https://images.unsplash.com/photo-1562376552-0d160a2f238d?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("toast", "https://images.unsplash.com/photo-1525351484163-7529414344d8?auto=format&fit=crop&w=800&q=80");

        // Meats & Mains
        COMMON_FOOD_IMAGES.put("steak", "https://images.unsplash.com/photo-1600891964599-f61ba0e24092?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("ribeye", "https://images.unsplash.com/photo-1600891964599-f61ba0e24092?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("beef", "https://images.unsplash.com/photo-1558030006-450675393462?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("burger", "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("cheeseburger", "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("chicken wing", "https://images.unsplash.com/photo-1567620832903-9fc6debc209f?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("fried chicken", "https://images.unsplash.com/photo-1562967914-608f82629710?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("chicken", "https://images.unsplash.com/photo-1532550907401-a500c9a57435?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("pork", "https://images.unsplash.com/photo-1544025162-d76694265947?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("ribs", "https://images.unsplash.com/photo-1544025162-d76694265947?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("bacon", "https://images.unsplash.com/photo-1528605248644-14dd04022da1?auto=format&fit=crop&w=800&q=80");

        // Italian, Pizza & Pasta
        COMMON_FOOD_IMAGES.put("pizza", "https://images.unsplash.com/photo-1513104890138-7c749659a591?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("pasta", "https://images.unsplash.com/photo-1551183053-bf91a1d81141?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("spaghetti", "https://images.unsplash.com/photo-1551183053-bf91a1d81141?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("carbonara", "https://images.unsplash.com/photo-1612874742237-6526221588e3?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("lasagna", "https://thumb.wikimedia.org/wikipedia/commons/thumb/b/ba/Lasagne_-_stonesoup.jpg/960px-Lasagne_-_stonesoup.jpg");

        // Asian & Noodles
        COMMON_FOOD_IMAGES.put("ramen", "https://images.unsplash.com/photo-1569718212165-3a8278d5f624?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("noodle", "https://images.unsplash.com/photo-1569718212165-3a8278d5f624?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("maggi", "https://images.unsplash.com/photo-1612927601601-6638404737ce?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("pad thai", "https://images.unsplash.com/photo-1559847844-5315695dadae?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("fried rice", "https://thumb.wikimedia.org/wikipedia/commons/thumb/c/c3/Koh_Mak%2C_Thailand%2C_Fried_rice%2C_Khao_phat.jpg/960px-Koh_Mak%2C_Thailand%2C_Fried_rice%2C_Khao_phat.jpg");
        COMMON_FOOD_IMAGES.put("sushi", "https://images.unsplash.com/photo-1579871494447-9811cf80d66c?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("dumpling", "https://images.unsplash.com/photo-1541696432-82c6da8ce7bf?auto=format&fit=crop&w=800&q=80");

        // Indian & South Asian
        COMMON_FOOD_IMAGES.put("biryani", "https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("butter chicken", "https://images.unsplash.com/photo-1603894584373-5ac82b2ae398?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("tikka", "https://images.unsplash.com/photo-1599488615731-7e5c2823ff28?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("paneer", "https://images.unsplash.com/photo-1631452180519-c014fe946bc7?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("dal", "https://images.unsplash.com/photo-1546833999-b9f581a1996d?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("dosa", "https://images.unsplash.com/photo-1668236543090-82eba5ee5976?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("samosa", "https://images.unsplash.com/photo-1601050690597-df0568f70950?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("naan", "https://images.unsplash.com/photo-1626074353765-517a681e40be?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("roti", "https://images.unsplash.com/photo-1626074353765-517a681e40be?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("paratha", "https://images.unsplash.com/photo-1626074353765-517a681e40be?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("curry", "https://images.unsplash.com/photo-1455619452474-d2be8b1e70cd?auto=format&fit=crop&w=800&q=80");

        // Seafood
        COMMON_FOOD_IMAGES.put("salmon", "https://images.unsplash.com/photo-1467003909585-2f8a72700288?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("fish", "https://images.unsplash.com/photo-1519708227418-c8fd9a32b7a2?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("shrimp", "https://images.unsplash.com/photo-1559847844-5315695dadae?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("seafood", "https://images.unsplash.com/photo-1534422298391-e4f8c172dddb?auto=format&fit=crop&w=800&q=80");

        // Mexican & Sandwiches
        COMMON_FOOD_IMAGES.put("taco", "https://images.unsplash.com/photo-1565299585323-38d6b0865b47?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("burrito", "https://images.unsplash.com/photo-1626700051175-6818013e1d4f?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("sandwich", "https://images.unsplash.com/photo-1528735602780-2552fd46c7af?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("grilled cheese", "https://images.unsplash.com/photo-1528735602780-2552fd46c7af?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("fries", "https://images.unsplash.com/photo-1573080496219-bb080dd4f877?auto=format&fit=crop&w=800&q=80");

        // Soups & Salads
        COMMON_FOOD_IMAGES.put("soup", "https://images.unsplash.com/photo-1547592166-23ac45744acd?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("salad", "https://images.unsplash.com/photo-1512621776951-a57141f2eefd?auto=format&fit=crop&w=800&q=80");

        // Desserts & Drinks
        COMMON_FOOD_IMAGES.put("cake", "https://images.unsplash.com/photo-1578985545062-69928b1d9587?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("cookie", "https://images.unsplash.com/photo-1499636136210-6f4ee915583e?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("dessert", "https://images.unsplash.com/photo-1551024709-8f23befc6f87?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("chai", "https://images.unsplash.com/photo-1576092768241-dec231879fc3?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("tea", "https://images.unsplash.com/photo-1576092768241-dec231879fc3?auto=format&fit=crop&w=800&q=80");
        COMMON_FOOD_IMAGES.put("coffee", "https://images.unsplash.com/photo-1509042239860-f550ce710b93?auto=format&fit=crop&w=800&q=80");

        COMMON_FOOD_IMAGES.put("default", "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?auto=format&fit=crop&w=800&q=80");
    }

    public ImageService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    private HttpClient getHttpClient() {
        if (httpClient == null) {
            synchronized (this) {
                if (httpClient == null) {
                    httpClient = HttpClient.newBuilder()
                            .connectTimeout(Duration.ofSeconds(3))
                            .build();
                }
            }
        }
        return httpClient;
    }

    public String cleanDishQuery(String query) {
        if (query == null) return "";
        String cleaned = query.replaceAll("(?i)\\b(how|to|make|cook|prepare|recipe|for|the|a|an|can|i|do|best|easy|delicious|homemade)\\b", " ")
                .replaceAll("(?i)\\b(please|give|me|steps|instructions|authentic|guide|want|would|like|teach|show)\\b", " ")
                .replaceAll("(?i)\\b(simple|quick|traditional|perfect|secret|today|tonight|dinner|lunch|breakfast)\\b", " ")
                .replaceAll("[^a-zA-Z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return cleaned.length() >= 3 ? cleaned : query.trim();
    }

    public ImageResult fetchDishImage(String dishOrQuery, String knownDishName) {
        String searchTerm = (knownDishName != null && !knownDishName.isBlank()) ? knownDishName : cleanDishQuery(dishOrQuery);
        String searchKey = searchTerm.toLowerCase().trim();

        if (imageCache.containsKey(searchKey)) {
            return imageCache.get(searchKey);
        }

        // 1. Curated food list (longest/most specific match first; prefer dish names over generic meat/egg)
        List<Map.Entry<String, String>> sortedEntries = new ArrayList<>(COMMON_FOOD_IMAGES.entrySet());
        sortedEntries.sort((a, b) -> Integer.compare(b.getKey().length(), a.getKey().length()));
        Set<String> genericProteins = Set.of("chicken", "beef", "pork", "fish", "egg", "toast", "curry");
        for (int pass = 0; pass < 2; pass++) {
            for (Map.Entry<String, String> entry : sortedEntries) {
                String key = entry.getKey();
                if (key.equals("default")) continue;
                boolean isGeneric = genericProteins.contains(key);
                if ((pass == 0 && isGeneric) || (pass == 1 && !isGeneric)) continue;
                if (searchKey.contains(key)) {
                    String title = capitalizeWords(key);
                    ImageResult res = new ImageResult(title, entry.getValue());
                    imageCache.put(searchKey, res);
                    return res;
                }
            }
        }

        // 2. Wikipedia image search
        try {
            String url = "https://en.wikipedia.org/w/api.php?action=query&format=json" +
                    "&prop=pageimages&piprop=thumbnail&pithumbsize=800&generator=search" +
                    "&gsrsearch=" + URLEncoder.encode(searchTerm, StandardCharsets.UTF_8) + "&gsrlimit=4";

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", "LetMeCook-CookingAssistant/1.0 (culinary@letmecook.app)")
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();

            HttpResponse<String> resp = getHttpClient().send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200) {
                JsonNode root = objectMapper.readTree(resp.body());
                JsonNode pagesNode = root.path("query").path("pages");
                if (pagesNode.isObject()) {
                    Iterator<JsonNode> elements = pagesNode.elements();
                    while (elements.hasNext()) {
                        JsonNode page = elements.next();
                        JsonNode thumb = page.path("thumbnail").path("source");
                        if (!thumb.isMissingNode() && thumb.isTextual()) {
                            String thumbUrl = thumb.asText();
                            if (!thumbUrl.toLowerCase().endsWith(".svg.png") && !thumbUrl.toLowerCase().contains(".svg")) {
                                String title = page.path("title").asText(capitalizeWords(searchTerm));
                                ImageResult res = new ImageResult(title, thumbUrl);
                                imageCache.put(searchKey, res);
                                return res;
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            logger.warn("Wikipedia image lookup skipped for '{}': {}", searchTerm, e.getMessage());
        }

        // 3. Fallback default
        String defaultTitle = !searchTerm.isBlank() ? capitalizeWords(searchTerm) : "Finished Dish";
        ImageResult fallback = new ImageResult(defaultTitle, COMMON_FOOD_IMAGES.get("default"));
        imageCache.put(searchKey, fallback);
        return fallback;
    }

    private String capitalizeWords(String str) {
        if (str == null || str.isBlank()) return "";
        String[] words = str.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (!w.isBlank()) {
                sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1).toLowerCase()).append(" ");
            }
        }
        return sb.toString().trim();
    }
}
