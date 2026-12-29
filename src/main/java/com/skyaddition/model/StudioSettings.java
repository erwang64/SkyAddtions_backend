package com.skyaddition.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "studio_settings")
public class StudioSettings {

    @Id
    private Long id = 1L;

    @Column(length = 180)
    private String contactEmail = "contact@skyaddition.com";

    @Column(length = 300)
    private String discordUrl;

    @Column(length = 300)
    private String youtubeUrl;

    @Column(length = 300)
    private String socialUrl;

    @Column(length = 160)
    private String responseTimeNote = "Typical response within 24 to 48 hours";

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    @PrePersist
    @PreUpdate
    public void onSave() {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = contactEmail;
    }

    public String getDiscordUrl() {
        return discordUrl;
    }

    public void setDiscordUrl(String discordUrl) {
        this.discordUrl = discordUrl;
    }

    public String getYoutubeUrl() {
        return youtubeUrl;
    }

    public void setYoutubeUrl(String youtubeUrl) {
        this.youtubeUrl = youtubeUrl;
    }

    public String getSocialUrl() {
        return socialUrl;
    }

    public void setSocialUrl(String socialUrl) {
        this.socialUrl = socialUrl;
    }

    public String getResponseTimeNote() {
        return responseTimeNote;
    }

    public void setResponseTimeNote(String responseTimeNote) {
        this.responseTimeNote = responseTimeNote;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
