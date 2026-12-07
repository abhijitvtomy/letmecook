package com.letmecook.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ChatRequest {
    private String message;

    @JsonProperty("conversation_id")
    private String conversationId;

    @JsonProperty("image_base64")
    private String imageBase64;

    public ChatRequest() {}

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getConversationId() { return conversationId; }
    public void setConversationId(String conversationId) { this.conversationId = conversationId; }

    public String getImageBase64() { return imageBase64; }
    public void setImageBase64(String imageBase64) { this.imageBase64 = imageBase64; }
}
