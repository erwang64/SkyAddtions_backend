package com.skyaddition.dto;

import com.skyaddition.model.SupportTicketCategory;
import com.skyaddition.model.SupportTicketStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class SupportDtos {

    private SupportDtos() {
    }

    public record CreateTicketRequest(
            @NotBlank(message = "Your name is required")
            @Size(max = 120, message = "Name is too long")
            String customerName,

            @NotBlank(message = "A valid email address is required")
            @Email(message = "Please enter a valid email address")
            @Size(max = 180, message = "Email is too long")
            String customerEmail,

            Long productId,

            @NotNull(message = "Please select a support category")
            SupportTicketCategory category,

            @Size(max = 60)
            String simulator,

            @Size(max = 40)
            String sceneryVersion,

            @Size(max = 80)
            String purchaseStore,

            @Size(max = 100)
            String orderReference,

            @NotBlank(message = "Subject is required")
            @Size(max = 200, message = "Subject must be 200 characters or fewer")
            String subject,

            @NotBlank(message = "Please describe your issue")
            @Size(max = 10000, message = "Description is too long")
            String message,

            @Size(max = 4, message = "You can attach up to 4 screenshots per message")
            List<String> attachments,

            Boolean notifyOnReply
    ) {
    }

    public record TicketLookupRequest(
            @NotBlank(message = "Ticket code is required")
            String ticketCode,

            @NotBlank(message = "Email address is required")
            @Email(message = "Please enter a valid email address")
            String email
    ) {
    }

    public record CustomerReplyRequest(
            @NotBlank(message = "Email address is required")
            @Email(message = "Please enter a valid email address")
            String email,

            @NotBlank(message = "Message cannot be empty")
            @Size(max = 10000, message = "Message is too long")
            String message,

            @Size(max = 4, message = "You can attach up to 4 screenshots per message")
            List<String> attachments,

            Boolean notifyOnReply
    ) {
    }

    public record AdminReplyRequest(
            @NotBlank(message = "Reply message cannot be empty")
            @Size(max = 10000, message = "Message is too long")
            String message,

            @Size(max = 6, message = "You can attach up to 6 images per reply")
            List<String> attachments,

            SupportTicketStatus newStatus
    ) {
    }

    public record UpdateTicketStatusRequest(
            @NotNull(message = "Status is required")
            SupportTicketStatus status
    ) {
    }

    public record UpdateTicketNotificationRequest(
            @NotBlank(message = "Email address is required")
            @Email(message = "Please enter a valid email address")
            String email,

            @NotNull(message = "Notification preference is required")
            Boolean notifyOnReply
    ) {
    }
}
