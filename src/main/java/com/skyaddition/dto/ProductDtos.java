package com.skyaddition.dto;

import com.skyaddition.model.ProductStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class ProductDtos {

    public record StoreLinkDto(
            @NotBlank String storeName,
            @NotBlank String url,
            String label
    ) {}

    public record ProductRequest(
            @NotBlank(message = "Le titre est requis") String title,
            String slug,
            String icao,
            String region,
            String coordinates,
            String simulator,
            String version,
            BigDecimal price,
            boolean freeware,
            @NotNull ProductStatus status,
            boolean featured,
            @NotBlank(message = "La description courte est requise") String shortDescription,
            String description,
            String heroImageUrl,
            List<String> galleryImages,
            List<String> features,
            List<StoreLinkDto> storeLinks,
            LocalDate releaseDate
    ) {}
}
