package com.skyaddition.controller;

import com.skyaddition.dto.DevUpdateDtos.DevUpdateRequest;
import com.skyaddition.model.DevUpdate;
import com.skyaddition.repository.DevUpdateRepository;
import com.skyaddition.util.SlugUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

@RestController
public class DevUpdateController {

    private final DevUpdateRepository devUpdateRepository;

    public DevUpdateController(DevUpdateRepository devUpdateRepository) {
        this.devUpdateRepository = devUpdateRepository;
    }

    @GetMapping("/api/dev-updates")
    public List<DevUpdate> listPublicUpdates() {
        return devUpdateRepository.findByPublishedTrueOrderByPublishedAtDesc();
    }

    @GetMapping("/api/dev-updates/{slug}")
    public DevUpdate getPublicBySlug(@PathVariable String slug) {
        return devUpdateRepository.findBySlugAndPublishedTrue(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dev Update introuvable"));
    }

    @GetMapping("/api/admin/dev-updates")
    public List<DevUpdate> listAdminUpdates() {
        return devUpdateRepository.findAllByOrderByPublishedAtDesc();
    }

    @PostMapping("/api/admin/dev-updates")
    public ResponseEntity<DevUpdate> createUpdate(@Valid @RequestBody DevUpdateRequest request) {
        DevUpdate update = new DevUpdate();
        applyRequest(update, request, true);
        return ResponseEntity.status(HttpStatus.CREATED).body(devUpdateRepository.save(update));
    }

    @PutMapping("/api/admin/dev-updates/{id}")
    public DevUpdate updateDevUpdate(@PathVariable Long id, @Valid @RequestBody DevUpdateRequest request) {
        DevUpdate update = devUpdateRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dev Update introuvable"));
        applyRequest(update, request, false);
        return devUpdateRepository.save(update);
    }

    @DeleteMapping("/api/admin/dev-updates/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDevUpdate(@PathVariable Long id) {
        if (!devUpdateRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Dev Update introuvable");
        }
        devUpdateRepository.deleteById(id);
    }

    private void applyRequest(DevUpdate update, DevUpdateRequest request, boolean isNew) {
        update.setTitle(request.title().trim());

        String baseSlug = (request.slug() != null && !request.slug().isBlank())
                ? SlugUtils.toSlug(request.slug())
                : SlugUtils.toSlug(request.title());

        if (isNew || !baseSlug.equals(update.getSlug())) {
            String candidate = baseSlug;
            int counter = 2;
            while (devUpdateRepository.existsBySlug(candidate)
                    && (update.getId() == null || !candidate.equals(update.getSlug()))) {
                candidate = baseSlug + "-" + counter++;
            }
            update.setSlug(candidate);
        }

        update.setTag(request.tag() != null && !request.tag().isBlank()
                ? request.tag().trim().toUpperCase(Locale.ROOT)
                : "DEV UPDATE");
        update.setSummary(request.summary().trim());
        update.setContent(request.content());
        update.setCoverImageUrl(request.coverImageUrl() != null && !request.coverImageUrl().isBlank()
                ? request.coverImageUrl().trim()
                : null);
        update.setGalleryImages(request.galleryImages() != null
                ? request.galleryImages().stream().map(String::trim).filter(s -> !s.isEmpty()).toList()
                : Collections.emptyList());
        update.setRelatedIcao(request.relatedIcao() != null && !request.relatedIcao().isBlank()
                ? request.relatedIcao().trim().toUpperCase(Locale.ROOT)
                : null);
        update.setRelatedProductId(request.relatedProductId());
        update.setPublished(request.published());
        if (request.publishedAt() != null) {
            update.setPublishedAt(request.publishedAt());
        } else if (update.getPublishedAt() == null) {
            update.setPublishedAt(Instant.now());
        }
    }
}
