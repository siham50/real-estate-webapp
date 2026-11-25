package com.realestate.backend.service;

import org.springframework.stereotype.Component;
import java.text.Normalizer;
import java.util.regex.Pattern;

@Component
public class MessagePolicy {
    private static final Pattern SECRET = Pattern.compile("(?iu)\\b(?:mot\\s+de\\s+passe|password|code\\s+(?:otp|de\\s+verification|de\\s+confirmation)|otp)\\s*(?:est|is|:|=)\\s*\\S{4,}");
    private static final Pattern CARD = Pattern.compile("(?<!\\d)(?:\\d[ -]?){12,18}\\d(?!\\d)");

    public boolean containsSensitiveContent(String content) {
        String normalized = Normalizer.normalize(content, Normalizer.Form.NFKC);
        String unaccented = Normalizer.normalize(normalized, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        if (SECRET.matcher(unaccented).find()) return true;
        var matches = CARD.matcher(normalized);
        while (matches.find()) {
            String digits = matches.group().replaceAll("\\D", "");
            if (digits.length() >= 13 && digits.length() <= 19 && validLuhn(digits)) return true;
        }
        return false;
    }

    private boolean validLuhn(String digits) {
        int sum = 0; boolean doubleDigit = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int digit = digits.charAt(i) - '0';
            if (doubleDigit && (digit *= 2) > 9) digit -= 9;
            sum += digit; doubleDigit = !doubleDigit;
        }
        return sum % 10 == 0;
    }
}
