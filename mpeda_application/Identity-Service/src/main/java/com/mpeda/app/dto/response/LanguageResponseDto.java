package com.mpeda.app.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Supported language details for registration dropdown")
public record LanguageResponseDto(
    @Schema(description = "Language Enum Identifier", example = "ENGLISH")
    String language,

    @Schema(description = "Language Code", example = "en")
    String code,

    @Schema(description = "English Name", example = "English")
    String name,

    @Schema(description = "Native Script Name", example = "English")
    String nativeName
) {}
