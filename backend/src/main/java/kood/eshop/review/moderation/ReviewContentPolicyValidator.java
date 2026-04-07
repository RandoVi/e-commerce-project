package kood.eshop.review.moderation;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ReviewContentPolicyValidator {

    private static final List<String> DEFAULT_BLOCK_PATTERNS = List.of(
            "<\\s*script",
            "javascript\\s*:",
            "onerror\\s*=",
            "onload\\s*=",
            "\\bdrop\\s+table\\b",
            "\\bunion\\s+select\\b",
            "\\.\\./",
            "\\bgo\\s+back\\s+to\\s+your\\s+country\\b",
            "\\bwhite\\s+power\\b",
            "\\bkill\\s+all\\s+(men|women|immigrants|muslims|christians|jews|gays?|lesbians?)\\b",
            "\\b(women|men|immigrants|muslims|christians|jews|gays?|lesbians?)\\s+are\\s+(inferior|animals?)\\b");

    private final List<Pattern> blockPatterns;

    public ReviewContentPolicyValidator(
            @Value("${app.review.moderation.block-patterns:}") String configuredBlockPatterns) {
        List<Pattern> compiled = new ArrayList<>();
        for (String defaultPattern : DEFAULT_BLOCK_PATTERNS) {
            compiled.add(Pattern.compile(defaultPattern, Pattern.CASE_INSENSITIVE));
        }

        if (configuredBlockPatterns != null && !configuredBlockPatterns.isBlank()) {
            String[] customPatterns = configuredBlockPatterns.split(";");
            for (String customPattern : customPatterns) {
                String trimmed = customPattern.trim();
                if (!trimmed.isEmpty()) {
                    compiled.add(Pattern.compile(trimmed, Pattern.CASE_INSENSITIVE));
                }
            }
        }

        this.blockPatterns = List.copyOf(compiled);
    }

    public boolean containsForbiddenContent(String comment) {
        if (comment == null || comment.isBlank()) {
            return false;
        }

        String normalized = normalize(comment);
        for (Pattern pattern : blockPatterns) {
            if (pattern.matcher(normalized).find()) {
                return true;
            }
        }

        return false;
    }

    private String normalize(String input) {
        String unicodeNormalized = Normalizer.normalize(input, Normalizer.Form.NFKC);
        String lowercase = unicodeNormalized.toLowerCase(Locale.ROOT);
        return lowercase
                .replaceAll("[\\p{Punct}&&[^/]]+", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }
}
