package com.expensetracker.common;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApiDocumentation {
    @Bean
    OpenApiCustomizer documentApiErrors() {
        return openApi -> {
            Components components = openApi.getComponents();
            if (components == null) {
                components = new Components();
                openApi.setComponents(components);
            }
            ObjectSchema fields = new ObjectSchema();
            fields.setAdditionalProperties(new StringSchema());
            components.addSchemas("ApiError", new ObjectSchema()
                .addProperty("timestamp", new StringSchema().format("date-time"))
                .addProperty("status", new IntegerSchema())
                .addProperty("message", new StringSchema())
                .addProperty("fields", fields));
            openApi.getPaths().forEach((path, pathItem) -> {
                if (!path.startsWith("/api/v1")) return;
                pathItem.readOperations().forEach(operation -> {
                    ApiResponse error = new ApiResponse().description("Error response")
                        .content(new Content().addMediaType("application/json",
                            new MediaType().schema(new Schema<>().$ref("#/components/schemas/ApiError"))
                                .example(Map.of("timestamp", "2026-11-28T00:00:00Z", "status", 400,
                                    "message", "Validation failed",
                                    "fields", Map.of("amount", "must be greater than or equal to 0.01")))));
                    operation.getResponses().addApiResponse("default", error);
                });
            });
        };
    }
}
