package com.skyaddition.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;

public class DevUpdateDtos {

    public record DevUpdateRequest(
            @NotBlank(message = "Le titre est requis") String title,
            String slug,
            String tag,
            @NotBlank(message = "Le résumé est requis") String summary,
            @NotBlank(message = "Le contenu est requis") String content,
            String coverImageUrl,
            List<String> galleryImages,
            String relatedIcao,
            Long relatedProductId,
            boolean published,
            Instant publishedAt
    ) {}
}
