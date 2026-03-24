package kood.eshop.messaging.service;

import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.Map;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import jakarta.mail.internet.MimeMessage;
import org.springframework.stereotype.Service;

@Service
public class EmailService {
	private final JavaMailSender mailSender;
	private final TemplateEngine templateEngine;

	public EmailService(JavaMailSender mailSender, TemplateEngine templateEngine) {
		this.mailSender = mailSender;
		this.templateEngine = templateEngine;
	}

	private static final String FROM_EMAIL = "noreply@i-love-shopping.com";
	private static final String FROM_NAME = "i-love-shopping";

	public String renderTemplate(String templateName, Map<String, Object> variables) {
		try {
			Context context = new Context();
			if (variables != null) {
				for (Map.Entry<String, Object> entry : variables.entrySet()) {
					context.setVariable(entry.getKey(), entry.getValue());
				}
			}
			// Thymeleaf expects template names without extension, in /templates/
			String cleanName = templateName.endsWith(".html") ? templateName.substring(0, templateName.length() - 5)
					: templateName;
			return templateEngine.process(cleanName, context);
		} catch (Exception e) {
			System.err.println("Error rendering template: " + e.getMessage());
			return "<p>Error rendering template</p>";
		}
	}

	/**
	 * Send email using Mailpit SMTP
	 */
	public void sendEmail(String to, String subject, String htmlBody) {
		try {
			if (to == null || subject == null || htmlBody == null) {
				throw new IllegalArgumentException("Email parameters must not be null");
			}
			MimeMessage message = mailSender.createMimeMessage();
			MimeMessageHelper helper = new MimeMessageHelper(message, true);
			helper.setFrom(FROM_EMAIL, FROM_NAME);
			helper.setTo(to);
			helper.setSubject(subject);
			helper.setText(htmlBody, true);
			mailSender.send(message);
		} catch (Exception e) {
			System.err.println("Failed to send email: " + e.getMessage());
			e.printStackTrace();
		}
	}
}
