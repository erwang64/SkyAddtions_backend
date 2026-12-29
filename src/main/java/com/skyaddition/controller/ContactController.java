package com.skyaddition.controller;

import com.skyaddition.dto.ContactDtos.CreateContactRequest;
import com.skyaddition.dto.ContactDtos.UpdateContactAdminRequest;
import com.skyaddition.dto.ContactDtos.UpdateStudioSettingsRequest;
import com.skyaddition.model.ContactMessage;
import com.skyaddition.model.ContactMessageStatus;
import com.skyaddition.model.StudioSettings;
import com.skyaddition.repository.ContactMessageRepository;
import com.skyaddition.repository.StudioSettingsRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RestController
public class ContactController {

    private final ContactMessageRepository contactRepository;
    private final StudioSettingsRepository settingsRepository;
    private final Map<String, Deque<Long>> rateBuckets = new ConcurrentHashMap<>();

    public ContactController(
            ContactMessageRepository contactRepository,
            StudioSettingsRepository settingsRepository
    ) {
        this.contactRepository = contactRepository;
        this.settingsRepository = settingsRepository;
    }

    // ==================== PUBLIC ENDPOINTS ====================

    @PostMapping("/api/contact")
    public ResponseEntity<Map<String, Object>> submitContactMessage(
            @Valid @RequestBody CreateContactRequest request,
            HttpServletRequest servletRequest
    ) {
        checkRateLimit("contact:" + extractClientKey(servletRequest), 8, 600_000L);

        ContactMessage msg = new ContactMessage();
        msg.setName(request.name().trim());
        msg.setEmail(request.email().trim().toLowerCase(Locale.ROOT));
        msg.setTopic(request.topic() != null && !request.topic().isBlank()
                ? request.topic().trim()
                : "General Inquiry");
        msg.setSubject(request.subject().trim());
        msg.setMessage(request.message().trim());
        msg.setStatus(ContactMessageStatus.UNREAD);

        ContactMessage saved = contactRepository.save(msg);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", saved.getId(),
                "message", "Your message has been sent to SkyAddition."
        ));
    }

    @GetMapping("/api/settings/public")
    public StudioSettings getPublicSettings() {
        return settingsRepository.findById(1L).orElseGet(() -> {
            StudioSettings defaults = new StudioSettings();
            defaults.setId(1L);
            return settingsRepository.save(defaults);
        });
    }

    // ==================== ADMIN ENDPOINTS ====================

    @GetMapping("/api/admin/contact")
    public List<ContactMessage> listAdminContactMessages() {
        return contactRepository.findAllByOrderByCreatedAtDesc();
    }

    @PatchMapping("/api/admin/contact/{id}")
    public ContactMessage updateContactMessage(
            @PathVariable Long id,
            @Valid @RequestBody UpdateContactAdminRequest request
    ) {
        ContactMessage msg = contactRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));

        if (request.status() != null) {
            msg.setStatus(request.status());
        }
        if (request.adminNotes() != null) {
            String trimmed = request.adminNotes().trim();
            msg.setAdminNotes(trimmed.isEmpty() ? null : trimmed);
        }

        return contactRepository.save(msg);
    }

    @DeleteMapping("/api/admin/contact/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteContactMessage(@PathVariable Long id) {
        if (!contactRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found");
        }
        contactRepository.deleteById(id);
    }

    @PutMapping("/api/admin/settings")
    public StudioSettings updateStudioSettings(@Valid @RequestBody UpdateStudioSettingsRequest request) {
        StudioSettings settings = settingsRepository.findById(1L).orElseGet(() -> {
            StudioSettings s = new StudioSettings();
            s.setId(1L);
            return s;
        });

        settings.setContactEmail(trimToNull(request.contactEmail()));
        settings.setDiscordUrl(trimToNull(request.discordUrl()));
        settings.setYoutubeUrl(trimToNull(request.youtubeUrl()));
        settings.setSocialUrl(trimToNull(request.socialUrl()));
        settings.setResponseTimeNote(request.responseTimeNote() != null && !request.responseTimeNote().isBlank()
                ? request.responseTimeNote().trim()
                : "Typical response within 24 to 48 hours");

        return settingsRepository.save(settings);
    }

    // ==================== HELPERS ====================

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String extractClientKey(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
    }

    private void checkRateLimit(String key, int maxRequests, long windowMs) {
        long now = Instant.now().toEpochMilli();
        Deque<Long> timestamps = rateBuckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && now - timestamps.peekFirst() > windowMs) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxRequests) {
                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Too many messages sent recently. Please try again in a few minutes."
                );
            }
            timestamps.addLast(now);
        }
    }
}
