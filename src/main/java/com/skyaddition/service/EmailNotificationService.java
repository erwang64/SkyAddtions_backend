package com.skyaddition.service;

import com.skyaddition.model.SupportTicket;
import com.skyaddition.model.SupportTicketCategory;
import com.skyaddition.model.SupportTicketStatus;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Service
public class EmailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);

    public record TicketMailSnapshot(
            String ticketCode,
            String customerName,
            String customerEmail,
            String subject,
            String sceneryLabel,
            SupportTicketCategory category,
            SupportTicketStatus status,
            boolean notifyOnReply
    ) {
        public static TicketMailSnapshot from(SupportTicket t) {
            String scenery = t.getProductTitle() != null
                    ? ((t.getProductIcao() != null && !t.getProductIcao().isBlank() ? t.getProductIcao() + " · " : "")
                            + t.getProductTitle())
                    : "General / Studio";
            return new TicketMailSnapshot(
                    t.getTicketCode(),
                    t.getCustomerName(),
                    t.getCustomerEmail(),
                    t.getSubject(),
                    scenery,
                    t.getCategory(),
                    t.getStatus(),
                    t.isNotifyOnReply()
            );
        }
    }

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String mailHost;
    private final String fromEmail;
    private final String fromName;
    private final String publicBaseUrl;

    public EmailNotificationService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${spring.mail.host:}") String mailHost,
            @Value("${app.mail.from:noreply@skyaddition.com}") String fromEmail,
            @Value("${app.mail.from-name:SkyAddition Support}") String fromName,
            @Value("${app.mail.public-url:http://localhost:5173}") String publicBaseUrl
    ) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailHost = mailHost != null ? mailHost.trim() : "";
        this.fromEmail = fromEmail != null && !fromEmail.isBlank() ? fromEmail.trim() : "noreply@skyaddition.com";
        this.fromName = fromName != null && !fromName.isBlank() ? fromName.trim() : "SkyAddition Support";
        this.publicBaseUrl = publicBaseUrl != null ? publicBaseUrl.trim().replaceAll("/+$", "") : "http://localhost:5173";
    }

    @Async
    public void sendTicketCreatedConfirmation(TicketMailSnapshot ticket, String initialMessage) {
        if (!isMailConfigured()) {
            log.info("SMTP is not configured (MAIL_HOST empty). Skipping creation email for ticket {}", ticket.ticketCode());
            return;
        }

        String trackUrl = buildTrackUrl(ticket.ticketCode());
        String subject = "[SkyAddition Support] Ticket " + ticket.ticketCode() + " — " + ticket.subject();

        String plainText = """
                Hello %s,

                Your support ticket has been created with SkyAddition.

                Tracking Code: %s
                Email: %s
                Scenery: %s
                Category: %s
                Subject: %s

                Track and reply to your ticket online:
                %s

                Your initial message:
                %s

                %s

                — SkyAddition Studio
                """.formatted(
                ticket.customerName(),
                ticket.ticketCode(),
                ticket.customerEmail(),
                ticket.sceneryLabel(),
                formatCategory(ticket.category()),
                ticket.subject(),
                trackUrl,
                initialMessage,
                ticket.notifyOnReply()
                        ? "Email notifications are enabled: you will receive an email whenever our team replies."
                        : "Email notifications for replies are currently turned off. You can enable them anytime on your ticket page."
        );

        String html = """
                <div style="background-color:#f4f5f7;padding:32px 16px;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;color:#171717;">
                  <div style="max-width:600px;margin:0 auto;background-color:#ffffff;border-radius:18px;overflow:hidden;border:1px solid #e5e7eb;">
                    <div style="background-color:#081224;padding:24px 32px;color:#ffffff;">
                      <div style="font-size:20px;font-weight:700;letter-spacing:-0.01em;">SkyAddition</div>
                      <div style="font-size:13px;color:#bce0f8;margin-top:4px;">Support Ticket Confirmation</div>
                    </div>
                    <div style="padding:30px 32px;">
                      <p style="margin:0 0 16px;font-size:15px;line-height:1.6;">Hello <strong>%s</strong>,</p>
                      <p style="margin:0 0 20px;font-size:15px;line-height:1.6;color:#404040;">
                        We have received your support request. Keep your tracking code below to check our studio's response or add screenshots anytime.
                      </p>

                      <div style="background-color:#f5f9fd;border:1px solid #bce0f8;border-radius:14px;padding:18px 20px;margin-bottom:24px;">
                        <div style="font-size:11px;font-weight:700;text-transform:uppercase;letter-spacing:0.06em;color:#4b647d;">Tracking Code</div>
                        <div style="font-size:22px;font-weight:800;font-family:monospace;color:#071326;margin-top:4px;">%s</div>
                        <div style="margin-top:12px;font-size:13px;color:#334155;line-height:1.6;">
                          <div><strong>Scenery:</strong> %s</div>
                          <div><strong>Category:</strong> %s</div>
                          <div><strong>Subject:</strong> %s</div>
                        </div>
                      </div>

                      <div style="margin-bottom:26px;">
                        <a href="%s" style="display:inline-block;background-color:#171717;color:#ffffff;text-decoration:none;font-size:14px;font-weight:700;padding:13px 24px;border-radius:10px;">
                          Track My Ticket &rarr;
                        </a>
                      </div>

                      <div style="border-top:1px solid #ececec;padding-top:18px;margin-top:18px;">
                        <div style="font-size:12px;font-weight:700;color:#737373;margin-bottom:8px;">YOUR MESSAGE</div>
                        <div style="font-size:14px;line-height:1.6;color:#404040;white-space:pre-line;background-color:#fafafa;padding:14px 16px;border-radius:10px;">%s</div>
                      </div>

                      <p style="margin:22px 0 0;font-size:12px;color:#737373;line-height:1.5;">
                        %s
                      </p>
                    </div>
                  </div>
                </div>
                """.formatted(
                escape(ticket.customerName()),
                escape(ticket.ticketCode()),
                escape(ticket.sceneryLabel()),
                escape(formatCategory(ticket.category())),
                escape(ticket.subject()),
                escape(trackUrl),
                escape(initialMessage),
                ticket.notifyOnReply()
                        ? "You opted in to receive an email notification whenever SkyAddition replies to this ticket."
                        : "Reply notifications are turned off for this ticket. You can enable them anytime from the tracking link above."
        );

        sendEmail(ticket.customerEmail(), subject, plainText, html);
    }

    @Async
    public void sendStudioReplyNotification(TicketMailSnapshot ticket, String replyContent) {
        if (!ticket.notifyOnReply()) {
            return;
        }
        if (!isMailConfigured()) {
            log.info("SMTP is not configured (MAIL_HOST empty). Skipping reply notification for ticket {}", ticket.ticketCode());
            return;
        }

        String trackUrl = buildTrackUrl(ticket.ticketCode());
        String subject = "[SkyAddition Support] New Reply on " + ticket.ticketCode() + " — " + ticket.subject();

        String plainText = """
                Hello %s,

                SkyAddition Support has replied to your ticket %s (%s).
                Current Status: %s

                Studio Reply:
                %s

                View the full conversation or send a reply:
                %s

                (You are receiving this email because reply notifications are enabled for ticket %s. You can turn them off anytime on the ticket page.)

                — SkyAddition Studio
                """.formatted(
                ticket.customerName(),
                ticket.ticketCode(),
                ticket.subject(),
                formatStatus(ticket.status()),
                replyContent,
                trackUrl,
                ticket.ticketCode()
        );

        String html = """
                <div style="background-color:#f4f5f7;padding:32px 16px;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;color:#171717;">
                  <div style="max-width:600px;margin:0 auto;background-color:#ffffff;border-radius:18px;overflow:hidden;border:1px solid #e5e7eb;">
                    <div style="background-color:#081224;padding:24px 32px;color:#ffffff;">
                      <div style="font-size:20px;font-weight:700;letter-spacing:-0.01em;">SkyAddition</div>
                      <div style="font-size:13px;color:#bce0f8;margin-top:4px;">New Reply on Ticket %s</div>
                    </div>
                    <div style="padding:30px 32px;">
                      <p style="margin:0 0 14px;font-size:15px;line-height:1.6;">Hello <strong>%s</strong>,</p>
                      <p style="margin:0 0 18px;font-size:15px;line-height:1.6;color:#404040;">
                        Our support team has posted a new response on your ticket <strong>%s</strong> (<em>%s</em>).
                      </p>

                      <div style="margin-bottom:14px;font-size:12px;font-weight:700;color:#4b647d;">
                        STATUS: <span style="background-color:#bce0f8;color:#071326;padding:3px 10px;border-radius:999px;">%s</span>
                      </div>

                      <div style="background-color:#f8fafc;border-left:4px solid #246fd6;padding:16px 18px;border-radius:10px;font-size:14px;line-height:1.65;color:#171717;white-space:pre-line;margin-bottom:24px;">%s</div>

                      <div style="margin-bottom:22px;">
                        <a href="%s" style="display:inline-block;background-color:#171717;color:#ffffff;text-decoration:none;font-size:14px;font-weight:700;padding:13px 24px;border-radius:10px;">
                          View &amp; Reply to Ticket &rarr;
                        </a>
                      </div>

                      <p style="margin:20px 0 0;font-size:12px;color:#737373;line-height:1.5;">
                        You received this email because reply notifications are enabled for ticket <strong>%s</strong>. You can disable them anytime from your ticket page using your tracking code and email (%s).
                      </p>
                    </div>
                  </div>
                </div>
                """.formatted(
                escape(ticket.ticketCode()),
                escape(ticket.customerName()),
                escape(ticket.ticketCode()),
                escape(ticket.subject()),
                escape(formatStatus(ticket.status())),
                escape(replyContent),
                escape(trackUrl),
                escape(ticket.ticketCode()),
                escape(ticket.customerEmail())
        );

        sendEmail(ticket.customerEmail(), subject, plainText, html);
    }

    private boolean isMailConfigured() {
        return !mailHost.isEmpty() && mailSenderProvider.getIfAvailable() != null;
    }

    private void sendEmail(String to, String subject, String plainText, String html) {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) return;

        try {
            MimeMessage mimeMessage = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());
            helper.setFrom(new InternetAddress(fromEmail, fromName, StandardCharsets.UTF_8.name()));
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(plainText, html);
            sender.send(mimeMessage);
            log.info("Support email '{}' sent to {}", subject, to);
        } catch (Exception ex) {
            log.warn("Failed to send support email '{}' to {}: {}", subject, to, ex.getMessage());
        }
    }

    private String buildTrackUrl(String ticketCode) {
        return publicBaseUrl + "/support?mode=track&ticket="
                + URLEncoder.encode(ticketCode, StandardCharsets.UTF_8);
    }

    private String escape(String text) {
        return text == null ? "" : HtmlUtils.htmlEscape(text);
    }

    private String formatCategory(SupportTicketCategory category) {
        if (category == null) return "Support";
        return switch (category) {
            case INSTALLATION -> "Installation & Activation";
            case BUG_VISUAL -> "3D / Visual / Scenery Bug";
            case PERFORMANCE -> "Performance & FPS";
            case COMPATIBILITY_GSX -> "GSX & Add-on Compatibility";
            case BILLING_STORE -> "Store & Order Inquiry";
            case OTHER -> "Other";
        };
    }

    private String formatStatus(SupportTicketStatus status) {
        if (status == null) return "Open";
        return switch (status) {
            case OPEN -> "Open";
            case IN_PROGRESS -> "In Progress";
            case WAITING_ON_USER -> "Awaiting Your Reply";
            case RESOLVED -> "Resolved";
            case CLOSED -> "Closed";
        };
    }
}
