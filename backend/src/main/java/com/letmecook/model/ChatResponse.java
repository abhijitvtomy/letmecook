package com.letmecook.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class ChatResponse {
    private String response;
    private Recipe recipe;

    @JsonProperty("image_url")
    private String imageUrl;

    @JsonProperty("current_step")
    private Integer currentStep;

    private List<Technique> techniques;

    @JsonProperty("conversation_id")
    private String conversationId;

    public ChatResponse() {}

    public ChatResponse(String response, String conversationId) {
        this.response = response;
        this.conversationId = conversationId;
    }

    public String getResponse() { return response; }
    public void setResponse(String response) { this.response = response; }

    public Recipe getRecipe() { return recipe; }
    public void setRecipe(Recipe recipe) { this.recipe = recipe; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public Integer getCurrentStep() { return currentStep; }
    public void setCurrentStep(Integer currentStep) { this.currentStep = currentStep; }

    public List<Technique> getTechniques() { return techniques; }
    public void setTechniques(List<Technique> techniques) { this.techniques = techniques; }

    public String getConversationId() { return conversationId; }
    public void setConversationId(String conversationId) { this.conversationId = conversationId; }
}
