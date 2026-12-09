package com.letmecook.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.letmecook.config.GeminiConfig;
import com.letmecook.model.ChatMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class GeminiService {

    private static final Logger logger = LoggerFactory.getLogger(GeminiService.class);

    private final GeminiConfig geminiConfig;
    private final ObjectMapper objectMapper;
    private volatile HttpClient httpClient;

    private static final String[] MODELS_POOL = {
            "gemini-3.5-flash-lite",
            "gemini-3.1-flash-lite",
            "gemini-flash-lite-latest",
            "gemini-3.8-flash",
            "gemini-flash-latest"
    };

    private static final Duration CHAT_REQUEST_TIMEOUT = Duration.ofSeconds(22);
    private static final Duration IMAGE_REQUEST_TIMEOUT = Duration.ofSeconds(25);
    private static final long MAX_TOTAL_FALLBACK_MILLIS = 48_000L;

    public GeminiService(GeminiConfig geminiConfig, ObjectMapper objectMapper) {
        this.geminiConfig = geminiConfig;
        this.objectMapper = objectMapper;
    }

    private HttpClient getHttpClient() {
        if (httpClient == null) {
            synchronized (this) {
                if (httpClient == null) {
                    httpClient = HttpClient.newBuilder()
                            .version(HttpClient.Version.HTTP_1_1)
                            .connectTimeout(Duration.ofSeconds(8))
                            .build();
                }
            }
        }
        return httpClient;
    }

    private HttpResponse<String> postGenerateContent(String modelName, String apiKey, String requestJson, Duration timeout) throws Exception {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + modelName + ":generateContent?key=" + apiKey;
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .timeout(timeout)
                .POST(HttpRequest.BodyPublishers.ofString(requestJson))
                .build();
        return getHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }

    public String chat(String message, List<ChatMessage> history, String recipeContext, String systemPrompt) {
        String apiKey = geminiConfig.getApiKey();
        if (apiKey == null || apiKey.isBlank() || apiKey.equals("your_gemini_api_key_here")) {
            if (recipeContext != null && !recipeContext.isBlank()) {
                return "⚠️ **Gemini API Key Missing**: I found the recipe in the database, but your `GEMINI_API_KEY` is not set yet in the environment variables.\n\n" +
                        "Here is the recipe information from the kitchen database:\n\n" + recipeContext;
            }
            return "⚠️ **Gemini API Key Missing**: Please set your `GEMINI_API_KEY` environment variable in your deployment settings to enable AI conversational chat. " +
                    "In the meantime, you can search and browse all 515 curated recipes using the **Browse Recipes** tab at the top!";
        }

        String fullSystemPrompt = systemPrompt + (recipeContext != null && !recipeContext.isBlank() ? "\n\nCONTEXT:\n" + recipeContext : "");

        Exception lastError = null;
        long poolStartMs = System.currentTimeMillis();
        for (String modelName : MODELS_POOL) {
            if (System.currentTimeMillis() - poolStartMs > MAX_TOTAL_FALLBACK_MILLIS) {
                logger.warn("Stopping Gemini model fallback after {}ms total elapsed", System.currentTimeMillis() - poolStartMs);
                break;
            }
            long attemptStartMs = System.currentTimeMillis();
            try {
                ObjectNode payload = objectMapper.createObjectNode();

                // System instruction
                ObjectNode sysInst = payload.putObject("systemInstruction");
                ArrayNode sysParts = sysInst.putArray("parts");
                sysParts.addObject().put("text", fullSystemPrompt);

                // Contents
                ArrayNode contents = payload.putArray("contents");
                if (history != null) {
                    for (ChatMessage msg : history) {
                        ObjectNode contentNode = contents.addObject();
                        contentNode.put("role", "user".equalsIgnoreCase(msg.getRole()) ? "user" : "model");
                        ArrayNode parts = contentNode.putArray("parts");
                        parts.addObject().put("text", msg.getContent());
                    }
                }

                // New user message
                ObjectNode userMsgNode = contents.addObject();
                userMsgNode.put("role", "user");
                ArrayNode userParts = userMsgNode.putArray("parts");
                userParts.addObject().put("text", message);

                // Generation config
                ObjectNode genConfig = payload.putObject("generationConfig");
                genConfig.put("temperature", 0.3);

                String requestJson = objectMapper.writeValueAsString(payload);
                HttpResponse<String> response = postGenerateContent(modelName, apiKey, requestJson, CHAT_REQUEST_TIMEOUT);
                long elapsedMs = System.currentTimeMillis() - attemptStartMs;
                if (response.statusCode() == 200) {
                    JsonNode root = objectMapper.readTree(response.body());
                    JsonNode cand = root.path("candidates");
                    if (cand.isArray() && !cand.isEmpty()) {
                        JsonNode parts = cand.get(0).path("content").path("parts");
                        if (parts.isArray() && !parts.isEmpty()) {
                            StringBuilder sb = new StringBuilder();
                            for (JsonNode part : parts) {
                                if (!part.path("thought").asBoolean(false) && part.has("text")) {
                                    sb.append(part.path("text").asText(""));
                                }
                            }
                            String fullText = sb.toString().trim();
                            if (!fullText.isEmpty()) {
                                logger.debug("Gemini model {} succeeded in {}ms", modelName, elapsedMs);
                                return fullText;
                            }
                        }
                    }
                    lastError = new RuntimeException("Empty response from " + modelName);
                } else {
                    String errBody = response.body();
                    logger.warn("Gemini model {} returned status {} in {}ms: {}", modelName, response.statusCode(), elapsedMs, errBody);
                    String parsedMsg = extractErrorMessage(errBody, response.statusCode());
                    lastError = new RuntimeException(parsedMsg);
                    if (errBody != null && (errBody.contains("FAILED_PRECONDITION") || errBody.contains("location is not supported"))) {
                        return "⚠️ **Gemini Region Restriction (`400 FAILED_PRECONDITION`)**: Google Gemini API blocked this request because the server or VPN IP location is not supported. " +
                                "Run from a supported region (e.g., disable VPN locally, or deploy on Render in `Oregon` / `Singapore`).";
                    }
                }
            } catch (Exception e) {
                long elapsedMs = System.currentTimeMillis() - attemptStartMs;
                lastError = e;
                logger.warn("Gemini model {} failed in {}ms: {}", modelName, elapsedMs, e.getMessage());
            }
        }

        if (recipeContext != null && !recipeContext.isBlank()) {
            return "⚠️ **AI Chat Notice**: (" + (lastError != null ? lastError.getMessage() : "Rate limit or network error") + ").\n\nHere is the verified recipe data from the kitchen database:\n\n" + recipeContext;
        }
        return "⚠️ **Could not connect to Gemini**: " + (lastError != null ? lastError.getMessage() : "Unknown error") + ". Please check your `GEMINI_API_KEY` or server region.";
    }

    private String extractErrorMessage(String body, int statusCode) {
        try {
            JsonNode err = objectMapper.readTree(body).path("error");
            String status = err.path("status").asText("");
            String msg = err.path("message").asText("");
            if (!msg.isBlank()) {
                return "HTTP " + statusCode + (status.isBlank() ? "" : " " + status) + ": " + msg;
            }
        } catch (Exception ignored) {}
        return "Gemini HTTP " + statusCode;
    }

    public Map<String, Object> identifyDish(String imageBase64) {
        String apiKey = geminiConfig.getApiKey();
        if (apiKey == null || apiKey.isBlank() || apiKey.equals("your_gemini_api_key_here")) {
            return Map.of("dish_name", "Unknown", "confidence", 0.0, "description", "Gemini API key is not configured.");
        }

        String prompt = """
            Identify this food dish. Provide your answer as JSON with these keys:
            - dish_name: the name of the dish
            - confidence: a number from 0 to 100
            - description: what you see
            """;

        for (String modelName : MODELS_POOL) {
            try {
                ObjectNode payload = objectMapper.createObjectNode();
                ArrayNode contents = payload.putArray("contents");
                ObjectNode contentNode = contents.addObject();
                ArrayNode parts = contentNode.putArray("parts");

                // Inline image data
                ObjectNode inlineData = parts.addObject().putObject("inlineData");
                inlineData.put("mimeType", "image/jpeg");
                inlineData.put("data", imageBase64);

                // Prompt part
                parts.addObject().put("text", prompt);

                ObjectNode genConfig = payload.putObject("generationConfig");
                genConfig.put("temperature", 0.1);
                genConfig.put("responseMimeType", "application/json");

                String requestJson = objectMapper.writeValueAsString(payload);
                HttpResponse<String> response = postGenerateContent(modelName, apiKey, requestJson, IMAGE_REQUEST_TIMEOUT);
                if (response.statusCode() == 200) {
                    JsonNode root = objectMapper.readTree(response.body());
                    JsonNode textNode = root.path("candidates").get(0).path("content").path("parts").get(0).path("text");
                    if (!textNode.isMissingNode()) {
                        JsonNode jsonResult = objectMapper.readTree(textNode.asText());
                        return Map.of(
                                "dish_name", jsonResult.path("dish_name").asText("Unknown"),
                                "confidence", jsonResult.path("confidence").asDouble(0.0),
                                "description", jsonResult.path("description").asText("")
                        );
                    }
                }
            } catch (Exception ignored) {}
        }

        return Map.of("dish_name", "Unknown", "confidence", 0.0, "description", "Could not identify dish.");
    }
}
