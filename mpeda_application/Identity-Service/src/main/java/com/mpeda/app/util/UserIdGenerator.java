package com.mpeda.app.util;

import com.mpeda.app.enums.MobileRole;
import com.mpeda.app.enums.WebRole;
import org.springframework.stereotype.Component;

import java.time.Year;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class UserIdGenerator {

    /**
     * Generates unique User ID for Mobile users and stakeholders.
     * Format: MPEDA-MOB-{PREFIX}-{YEAR}-{5_DIGIT_RANDOM}
     */
    public String generateMobileUserId(MobileRole role) {
        String prefix = getMobilePrefix(role);
        int currentYear = Year.now().getValue();
        int randomSuffix = ThreadLocalRandom.current().nextInt(10000, 99999);
        return String.format("MPEDA-MOB-%s-%d-%05d", prefix, currentYear, randomSuffix);
    }

    /**
     * Generates unique User ID for Web Portal users.
     * Format: MPEDA-WEB-{PREFIX}-{YEAR}-{5_DIGIT_RANDOM}
     */
    public String generateWebUserId(WebRole role) {
        String prefix = getWebPrefix(role);
        int currentYear = Year.now().getValue();
        int randomSuffix = ThreadLocalRandom.current().nextInt(10000, 99999);
        return String.format("MPEDA-WEB-%s-%d-%05d", prefix, currentYear, randomSuffix);
    }

    private String getMobilePrefix(MobileRole role) {
        if (role == null) {
            return "USR";
        }
        return switch (role) {
            case VESSEL_OPERATOR -> "VO";
            case CAPTAIN -> "CP";
            case AGENT -> "AG";
            case PROCESSING_UNIT -> "PU";
            case EXPORTER -> "EX";
        };
    }

    private String getWebPrefix(WebRole role) {
        if (role == null) {
            return "USR";
        }
        return switch (role) {
            case SUPER_ADMIN -> "SA";
            case MPEDA_OFFICER -> "OF";
            case OPERATOR -> "OP";
            case EXPORTER -> "EX";
        };
    }
}
