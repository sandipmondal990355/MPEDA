package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Supported payload serialization formats for MPEDA portal submissions")
public enum PayloadFormat { JSON, XML, CSV }