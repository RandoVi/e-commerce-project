package kood.eshop.messaging.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import kood.eshop.messaging.dto.ContactRequest;
import kood.eshop.messaging.service.ContactService;
import kood.security.ratelimit.RateLimitService;

@RestController
@RequestMapping("/api/contact")
public class ContactController {

    private final ContactService contactService;
    private final RateLimitService rateLimitService;

    public ContactController(ContactService contactService, RateLimitService rateLimitService) {
        this.contactService = contactService;
        this.rateLimitService = rateLimitService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> submit(@Valid @RequestBody ContactRequest request,
            HttpServletRequest httpRequest) {
        String ipAddress = getClientIpAddress(httpRequest);

        // Check rate limit (3 submissions per hour per IP)
        if (!rateLimitService.isContactFormAllowed(ipAddress)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(Map.of(
                    "success", false,
                    "error", "Too many submissions. Please try again later (maximum 3 submissions per hour)"));
        }

        contactService.submitContactForm(request);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Message sent successfully"));
    }

    /**
     * Extract client IP address, accounting for proxies and load balancers
     */
    private String getClientIpAddress(HttpServletRequest request) {
        String[] headersToCheck = {
                "X-Forwarded-For",
                "Proxy-Client-IP",
                "WL-Proxy-Client-IP",
                "HTTP_X_FORWARDED_FOR",
                "HTTP_X_FORWARDED",
                "HTTP_X_MSPROXY_CONNECTION_HEAD",
                "HTTP_CLIENT_IP",
                "HTTP_FORWARDED_FOR",
                "HTTP_FORWARDED",
                "HTTP_VIA",
                "REMOTE_ADDR"
        };

        for (String header : headersToCheck) {
            String value = request.getHeader(header);
            if (value != null && !value.isEmpty() && !"unknown".equalsIgnoreCase(value)) {
                // X-Forwarded-For can contain multiple IPs, take the first one
                if ("X-Forwarded-For".equals(header)) {
                    String[] ips = value.split(",");
                    return ips[0].trim();
                }
                return value;
            }
        }

        return request.getRemoteAddr();
    }
}
