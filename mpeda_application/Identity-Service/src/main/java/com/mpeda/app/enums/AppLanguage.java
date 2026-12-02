package com.mpeda.app.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

@Getter
@RequiredArgsConstructor
@Schema(description = "Supported application languages for user preferences (ENGLISH, HINDI, TELUGU, TAMIL, MALAYALAM, BENGALI, GUJARATI, MARATHI, ODIA, KANNADA)")
public enum AppLanguage {
    ENGLISH("en", "English", "English"),
    HINDI("hi", "Hindi", "हिन्दी"),
    TELUGU("te", "Telugu", "తెలుగు"),
    TAMIL("ta", "Tamil", "தமிழ்"),
    MALAYALAM("ml", "Malayalam", "മലയാളം"),
    BENGALI("bn", "Bengali", "বাংলা"),
    GUJARATI("gu", "Gujarati", "ગુજરાતી"),
    MARATHI("mr", "Marathi", "मराठी"),
    ODIA("or", "Odia", "ଓଡ଼ିଆ"),
    KANNADA("kn", "Kannada", "ಕನ್ನಡ");

    private final String code;
    private final String displayName;
    private final String nativeName;

    @JsonValue
    public String getJsonValue() {
        return this.name();
    }

    @JsonCreator
    public static AppLanguage fromValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String clean = value.trim();
        for (AppLanguage lang : values()) {
            if (lang.name().equalsIgnoreCase(clean)
                    || lang.code.equalsIgnoreCase(clean)
                    || lang.displayName.equalsIgnoreCase(clean)
                    || lang.nativeName.equalsIgnoreCase(clean)) {
                return lang;
            }
        }
        throw new IllegalArgumentException("Unsupported language: '" + value + "'. Supported languages: " + Arrays.toString(values()));
    }
}
