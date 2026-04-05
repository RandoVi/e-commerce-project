package kood.eshop.messaging.service;

import java.time.Instant;
import java.util.HashMap;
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

        String subject = "[Contact] " + normalizedSubject + " — " + normalizedName;
        String htmlBody = buildHtmlBody(normalizedName, normalizedEmail, normalizedSubject, normalizedMessage);

        emailService.sendEmail(contactRecipient, subject, htmlBody);
    }

    private String buildHtmlBody(String name, String email, String subject, String message) {
        Map<String, Object> variables = new HashMap<>();
        variables.put("name", name);
        variables.put("email", email);
        variables.put("subject", subject);
        variables.put("message", message);
        variables.put("receivedAt", Instant.now());

        return emailService.renderTemplate("contact-submission-email.html", variables);
    }
}
