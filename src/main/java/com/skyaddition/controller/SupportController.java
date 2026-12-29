package com.skyaddition.controller;

import com.skyaddition.dto.SupportDtos.*;
import com.skyaddition.model.*;
import com.skyaddition.repository.ProductRepository;
import com.skyaddition.repository.SupportTicketRepository;
import com.skyaddition.service.EmailNotificationService;
import com.skyaddition.service.EmailNotificationService.TicketMailSnapshot;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RestController
public class SupportController {

    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp", "avif");
    private static final long MAX_SCREENSHOT_BYTES = 10L * 1024L * 1024L; // 10 MB

    private final SupportTicketRepository ticketRepository;
    private final ProductRepository productRepository;
    private final EmailNotificationService emailNotificationService;
    private final Path supportUploadDir;
    private final SecureRandom secureRandom = new SecureRandom();
    private final Map<String, Deque<Long>> rateBuckets = new ConcurrentHashMap<>();

    public SupportController(
            SupportTicketRepository ticketRepository,
            ProductRepository productRepository,
            EmailNotificationService emailNotificationService,
            @Value("${app.upload.dir}") String uploadDir
    ) throws IOException {
        this.ticketRepository = ticketRepository;
        this.productRepository = productRepository;
        this.emailNotificationService = emailNotificationService;
        this.supportUploadDir = Paths.get(uploadDir).toAbsolutePath().normalize().resolve("support");
        Files.createDirectories(this.supportUploadDir);
    }

    // ==================== PUBLIC ENDPOINTS ====================

    @PostMapping("/api/support/uploads")
    public ResponseEntity<Map<String, String>> uploadSupportScreenshot(
            @RequestParam("file") MultipartFile file,
            HttpServletRequest servletRequest
    ) {
        checkRateLimit("upload:" + extractClientKey(servletRequest), 20, 600_000L);

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No image file provided");
        }
        if (file.getSize() > MAX_SCREENSHOT_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Screenshot exceeds maximum size of 10 MB");
        }

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "screenshot.png";
        String extension = extractExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported image format (allowed: PNG, JPG, WEBP, AVIF)"
            );
        }

        byte[] header = new byte[16];
        try (InputStream probe = file.getInputStream()) {
            int read = probe.read(header);
            if (read < 8 || !isValidImageSignature(header, read)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or corrupted image file");
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not read image file");
        }

        String filename = UUID.randomUUID() + "." + extension;
        Path targetPath = supportUploadDir.resolve(filename).normalize();
        if (!targetPath.startsWith(supportUploadDir)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file path");
        }

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to save screenshot");
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "filename", filename,
                "url", "/uploads/support/" + filename
        ));
    }

    @PostMapping("/api/support/tickets")
    @Transactional
    public ResponseEntity<SupportTicket> createTicket(
            @Valid @RequestBody CreateTicketRequest request,
            HttpServletRequest servletRequest
    ) {
        checkRateLimit("ticket:" + extractClientKey(servletRequest), 10, 600_000L);

        SupportTicket ticket = new SupportTicket();
        ticket.setTicketCode(generateUniqueTicketCode());
        ticket.setCustomerName(request.customerName().trim());
        ticket.setCustomerEmail(request.customerEmail().trim().toLowerCase(Locale.ROOT));
        ticket.setCategory(request.category());
        ticket.setSimulator(request.simulator() != null && !request.simulator().isBlank()
                ? request.simulator().trim()
                : "MSFS 2024");
        ticket.setSceneryVersion(trimToNull(request.sceneryVersion()));
        ticket.setPurchaseStore(trimToNull(request.purchaseStore()));
        ticket.setOrderReference(trimToNull(request.orderReference()));
        ticket.setSubject(request.subject().trim());
        ticket.setStatus(SupportTicketStatus.OPEN);
        ticket.setNotifyOnReply(request.notifyOnReply() == null || request.notifyOnReply());

        if (request.productId() != null) {
            Product product = productRepository.findById(request.productId()).orElse(null);
            if (product != null) {
                ticket.setProductId(product.getId());
                ticket.setProductTitle(product.getTitle());
                ticket.setProductIcao(product.getIcao());
            }
        }

        SupportTicketMessage initialMessage = new SupportTicketMessage();
        initialMessage.setAuthorType(SupportMessageAuthor.CUSTOMER);
        initialMessage.setAuthorName(ticket.getCustomerName());
        initialMessage.setContent(request.message().trim());
        initialMessage.setAttachments(sanitizeAttachments(request.attachments()));
        ticket.addMessage(initialMessage);

        SupportTicket saved = ticketRepository.save(ticket);
        emailNotificationService.sendTicketCreatedConfirmation(
                TicketMailSnapshot.from(saved),
                initialMessage.getContent()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PostMapping("/api/support/tickets/lookup")
    public SupportTicket lookupTicket(
            @Valid @RequestBody TicketLookupRequest request,
            HttpServletRequest servletRequest
    ) {
        checkRateLimit("lookup:" + extractClientKey(servletRequest), 30, 600_000L);

        String code = normalizeTicketCode(request.ticketCode());
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        SupportTicket ticket = ticketRepository.findByTicketCodeIgnoreCase(code)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No support ticket found matching this code and email address"
                ));

        if (!ticket.getCustomerEmail().equalsIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No support ticket found matching this code and email address"
            );
        }

        return ticket;
    }

    @PostMapping("/api/support/tickets/{ticketCode}/messages")
    @Transactional
    public SupportTicket postCustomerReply(
            @PathVariable String ticketCode,
            @Valid @RequestBody CustomerReplyRequest request,
            HttpServletRequest servletRequest
    ) {
        checkRateLimit("reply:" + extractClientKey(servletRequest), 20, 600_000L);

        String code = normalizeTicketCode(ticketCode);
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        SupportTicket ticket = ticketRepository.findByTicketCodeIgnoreCase(code)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No support ticket found matching this code and email address"
                ));

        if (!ticket.getCustomerEmail().equalsIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No support ticket found matching this code and email address"
            );
        }

        if (ticket.getStatus() == SupportTicketStatus.CLOSED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This ticket is closed. Please open a new support ticket if you need further assistance."
            );
        }

        SupportTicketMessage reply = new SupportTicketMessage();
        reply.setAuthorType(SupportMessageAuthor.CUSTOMER);
        reply.setAuthorName(ticket.getCustomerName());
        reply.setContent(request.message().trim());
        reply.setAttachments(sanitizeAttachments(request.attachments()));
        ticket.addMessage(reply);

        if (request.notifyOnReply() != null) {
            ticket.setNotifyOnReply(request.notifyOnReply());
        }
        if (ticket.getStatus() == SupportTicketStatus.WAITING_ON_USER
                || ticket.getStatus() == SupportTicketStatus.RESOLVED) {
            ticket.setStatus(SupportTicketStatus.OPEN);
        }
        ticket.touchUpdatedAt();

        return ticketRepository.save(ticket);
    }

    @PatchMapping("/api/support/tickets/{ticketCode}/notifications")
    @Transactional
    public SupportTicket updateCustomerNotificationPreference(
            @PathVariable String ticketCode,
            @Valid @RequestBody UpdateTicketNotificationRequest request,
            HttpServletRequest servletRequest
    ) {
        checkRateLimit("notif:" + extractClientKey(servletRequest), 30, 600_000L);

        String code = normalizeTicketCode(ticketCode);
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        SupportTicket ticket = ticketRepository.findByTicketCodeIgnoreCase(code)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No support ticket found matching this code and email address"
                ));

        if (!ticket.getCustomerEmail().equalsIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No support ticket found matching this code and email address"
            );
        }

        ticket.setNotifyOnReply(Boolean.TRUE.equals(request.notifyOnReply()));
        return ticketRepository.save(ticket);
    }

    // ==================== ADMIN ENDPOINTS ====================

    @GetMapping("/api/admin/support/tickets")
    public List<SupportTicket> listAdminTickets() {
        return ticketRepository.findAllByOrderByUpdatedAtDesc();
    }

    @GetMapping("/api/admin/support/tickets/{id}")
    public SupportTicket getAdminTicket(@PathVariable Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Support ticket not found"));
    }

    @PostMapping("/api/admin/support/tickets/{id}/messages")
    @Transactional
    public SupportTicket postAdminReply(
            @PathVariable Long id,
            @Valid @RequestBody AdminReplyRequest request
    ) {
        SupportTicket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Support ticket not found"));

        SupportTicketMessage reply = new SupportTicketMessage();
        reply.setAuthorType(SupportMessageAuthor.STUDIO);
        reply.setAuthorName("SkyAddition Support");
        reply.setContent(request.message().trim());
        reply.setAttachments(sanitizeAttachments(request.attachments()));
        ticket.addMessage(reply);

        if (request.newStatus() != null) {
            ticket.setStatus(request.newStatus());
        } else if (ticket.getStatus() == SupportTicketStatus.OPEN
                || ticket.getStatus() == SupportTicketStatus.IN_PROGRESS) {
            ticket.setStatus(SupportTicketStatus.WAITING_ON_USER);
        }
        ticket.touchUpdatedAt();

        SupportTicket saved = ticketRepository.save(ticket);
        if (saved.isNotifyOnReply()) {
            emailNotificationService.sendStudioReplyNotification(
                    TicketMailSnapshot.from(saved),
                    reply.getContent()
            );
        }
        return saved;
    }

    @PatchMapping("/api/admin/support/tickets/{id}/status")
    public SupportTicket updateTicketStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTicketStatusRequest request
    ) {
        SupportTicket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Support ticket not found"));
        ticket.setStatus(request.status());
        ticket.touchUpdatedAt();
        return ticketRepository.save(ticket);
    }

    @DeleteMapping("/api/admin/support/tickets/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTicket(@PathVariable Long id) {
        if (!ticketRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Support ticket not found");
        }
        ticketRepository.deleteById(id);
    }

    // ==================== HELPERS ====================

    private String generateUniqueTicketCode() {
        for (int attempt = 0; attempt < 20; attempt++) {
            StringBuilder sb = new StringBuilder("SKY-");
            for (int i = 0; i < 4; i++) {
                sb.append(CODE_ALPHABET.charAt(secureRandom.nextInt(CODE_ALPHABET.length())));
            }
            sb.append('-');
            for (int i = 0; i < 4; i++) {
                sb.append(CODE_ALPHABET.charAt(secureRandom.nextInt(CODE_ALPHABET.length())));
            }
            String candidate = sb.toString();
            if (!ticketRepository.existsByTicketCodeIgnoreCase(candidate)) {
                return candidate;
            }
        }
        throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not generate ticket code");
    }

    private String normalizeTicketCode(String raw) {
        if (raw == null) return "";
        return raw.trim().toUpperCase(Locale.ROOT);
    }

    private List<String> sanitizeAttachments(List<String> attachments) {
        if (attachments == null || attachments.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> clean = new ArrayList<>();
        for (String item : attachments) {
            if (item == null) continue;
            String url = item.trim();
            if (url.isEmpty() || url.length() > 500 || url.contains("..")) continue;
            if (url.startsWith("/uploads/") || url.startsWith("https://") || url.startsWith("http://")) {
                clean.add(url);
            }
        }
        return clean;
    }

    private boolean isValidImageSignature(byte[] b, int len) {
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if (len >= 8
                && (b[0] & 0xFF) == 0x89
                && b[1] == 0x50
                && b[2] == 0x4E
                && b[3] == 0x47) {
            return true;
        }
        // JPEG: FF D8 FF
        if (len >= 3
                && (b[0] & 0xFF) == 0xFF
                && (b[1] & 0xFF) == 0xD8
                && (b[2] & 0xFF) == 0xFF) {
            return true;
        }
        // WEBP: "RIFF" .... "WEBP"
        if (len >= 12
                && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return true;
        }
        // AVIF / ISO BMFF: bytes 4..7 == "ftyp"
        if (len >= 12) {
            String box = new String(b, 4, 4, StandardCharsets.US_ASCII);
            if ("ftyp".equals(box)) {
                return true;
            }
        }
        return false;
    }

    private String extractExtension(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == filename.length() - 1) {
            return "";
        }
        return filename.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
    }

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
                        "Too many requests. Please wait a few minutes before trying again."
                );
            }
            timestamps.addLast(now);
        }
    }
}
