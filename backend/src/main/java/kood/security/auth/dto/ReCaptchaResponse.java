package kood.security.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

public record ReCaptchaResponse(
        boolean success,

        Double score,

        String action,

        @JsonProperty("challenge_ts") String challengeTs,

        String hostname,

        @JsonProperty("error-codes") List<String> errorCodes) {

    public boolean isValid() {
        return success && (errorCodes == null || errorCodes.isEmpty());
    }

    public boolean isV3Valid(double threshold) {
        return isValid() && score != null && score >= threshold;
    }

    public boolean hasErrors() {
        return errorCodes != null && !errorCodes.isEmpty();
    }

    public String getFirstError() {
        return hasErrors() ? errorCodes.get(0) : null;
    }

    public boolean isExpired() {
        if (challengeTs == null)
            return true;
        try {
            Instant challengeTime = Instant.parse(challengeTs);
            Duration age = Duration.between(challengeTime, Instant.now());
            return age.toMinutes() > 2;
        } catch (Exception e) {
            return true;
        }
    }

    public boolean isHostnameValid(String expectedHostname) {
        return expectedHostname.equals(hostname);
    }
}