package kood.eshop.messaging.service;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import kood.eshop.messaging.dto.ContactRequest;

@Service
public class ContactService {

    private final EmailService emailService;
    private final String contactRecipient;

    public ContactService(
            EmailService emailService,
            @Value("${app.contact.recipient:support@trailblaze.com}") String contactRecipient) {
        this.emailService = emailService;
        this.contactRecipient = contactRecipient;
    }

    public void submitContactForm(ContactRequest request) {
        String normalizedName = request.name().trim();
        String normalizedEmail = request.email().trim();
        String normalizedSubject = request.subject().trim();
        String normalizedMessage = request.message().trim();

        String subject = "[Contact] " + normalizedSubject;
        String htmlBody = buildHtmlBody(normalizedName, normalizedEmail, normalizedSubject, normalizedMessage);

        emailService.sendEmail(contactRecipient, subject, htmlBody);
    }

    private String buildHtmlBody(String name, String email, String subject, String message) {
        Map<String, String> rows = new LinkedHashMap<>();
        rows.put("Name", escape(name));
        rows.put("Email", escape(email));
        rows.put("Subject", escape(subject));

        StringBuilder html = new StringBuilder();
        html.append("<h2>New Contact Form Submission</h2>");
        html.append("<table style='border-collapse: collapse;'>");
        rows.forEach((key, value) -> html.append("<tr><td style='padding: 6px 12px; font-weight: 600;'>")
                .append(key)
                .append("</td><td style='padding: 6px 12px;'>")
                .append(value)
                .append("</td></tr>"));
        html.append("</table>");
        html.append("<h3>Message</h3>");
        html.append("<p style='white-space: pre-wrap; line-height: 1.5;'>").append(escape(message)).append("</p>");

        return html.toString();
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
