package kood.security.reCaptcha.controller;

import jakarta.validation.Valid;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import kood.security.auth.dto.ReCaptchaResponse;
import kood.security.reCaptcha.dto.RecaptchaRequest;
import kood.security.reCaptcha.service.RecaptchaService;

@RestController
@RequestMapping("/api/recaptcha")
public class ReCaptchaController {

    private final RecaptchaService recaptchaService;

    public ReCaptchaController(RecaptchaService recaptchaService) {
        this.recaptchaService = recaptchaService;
    }

    @PostMapping
    public ResponseEntity<?> verifyRecaptcha(@Valid @RequestBody RecaptchaRequest request) {
        String version = request.version();
        if (version == null)
            version = "v3";
        ReCaptchaResponse result = recaptchaService.verify(request.token(), version);

        boolean success = result.success();
        double score = result.score();
        // v3 logic (score-based)
        if ("v3".equals(version)) {
            if (success && score >= 0.5) {
                return ResponseEntity.ok(Map.of("success", true, "score", score));
            } else {
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false, "score", score, "requireV2", true));
            }
        }

        // v2 logic (checkbox)
        if ("v2".equals(version)) {
            return ResponseEntity.ok(Map.of("success", success));
        }

        return ResponseEntity.badRequest()
                .body(Map.of("success", false, "error", "Invalid version"));
    }
}
