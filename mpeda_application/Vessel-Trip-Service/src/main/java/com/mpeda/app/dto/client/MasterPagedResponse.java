package com.mpeda.app.dto.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "Upstream paginated list wrapper returned by Master-Data-Service")
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MasterPagedResponse<T> {
    @ArraySchema(
            arraySchema = @Schema(description = "List of items in the current upstream page")
    )
    private List<T> content;
    @Schema(description = "Total number of matching elements upstream", example = "1")
    private long totalElements;
}
