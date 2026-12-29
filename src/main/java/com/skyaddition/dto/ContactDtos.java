package com.skyaddition.dto;

import com.skyaddition.model.ContactMessageStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class ContactDtos {

    private ContactDtos() {
    }

    public record CreateContactRequest(
            @NotBlank(message = "Your name is required")
            @Size(max = 120, message = "Name is too long")
            String name,

            @NotBlank(message = "A valid email address is required")
            @Email(message = "Please enter a valid email address")
            @Size(max = 180, message = "Email is too long")
            String email,

            @Size(max = 80)
            String topic,

            @NotBlank(message = "Subject is required")
            @Size(max = 200, message = "Subject must be 200 characters or fewer")
            String subject,

            @NotBlank(message = "Message cannot be empty")
            @Size(max = 8000, message = "Message is too long")
            String message
    ) {
    }

    public record UpdateContactAdminRequest(
            ContactMessageStatus status,
            @Size(max = 4000)
            String adminNotes
    ) {
    }

    public record UpdateStudioSettingsRequest(
            @Size(max = 180)
            String contactEmail,

            @Size(max = 300)
            String discordUrl,

            @Size(max = 300)
            String youtubeUrl,

            @Size(max = 300)
            String socialUrl,

            @Size(max = 160)
            String responseTimeNote
    ) {
    }
}
