package com.letmecook.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ImageRequest {
    @JsonProperty("image_base64")
    private String imageBase64;

    public ImageRequest() {}

    public ImageRequest(String imageBase64) {
        this.imageBase64 = imageBase64;
    }

    public String getImageBase64() { return imageBase64; }
    public void setImageBase64(String imageBase64) { this.imageBase64 = imageBase64; }
}
