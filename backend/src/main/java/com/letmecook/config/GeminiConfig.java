package com.letmecook.config;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.context.annotation.Configuration;

import java.io.File;

@Configuration
public class GeminiConfig {

    private String apiKey;

    public GeminiConfig() {
        resolveApiKey();
    }

    private void resolveApiKey() {
        String[] possibleEnvVars = {"GEMINI_API_KEY", "GOOGLE_API_KEY", "GEMINI_KEY", "API_KEY"};

        // 1. Check system environment variables and JVM properties
        for (String var : possibleEnvVars) {
            String val = System.getenv(var);
            if (val == null || val.isBlank()) {
                val = System.getProperty(var);
            }
            if (val != null && !val.isBlank() && !val.equals("your_gemini_api_key_here")) {
                this.apiKey = val.trim();
                return;
            }
        }

        // 2. Check local or parent .env files
        String[] searchPaths = {".", "..", "D:/letmecook"};
        for (String path : searchPaths) {
            File envFile = new File(path, ".env");
            if (envFile.exists()) {
                try {
                    Dotenv dotenv = Dotenv.configure().directory(path).ignoreIfMissing().load();
                    for (String var : possibleEnvVars) {
                        String val = dotenv.get(var);
                        if (val != null && !val.isBlank() && !val.equals("your_gemini_api_key_here")) {
                            this.apiKey = val.trim();
                            return;
                        }
                    }
                } catch (Exception ignored) {}
            }
        }

        this.apiKey = "";
    }

    public String getApiKey() {
        if (apiKey == null || apiKey.isBlank()) {
            resolveApiKey();
        }
        return apiKey != null ? apiKey : "";
    }
}
