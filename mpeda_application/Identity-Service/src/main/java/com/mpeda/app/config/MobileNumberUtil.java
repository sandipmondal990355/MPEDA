package com.mpeda.app.config;

public class MobileNumberUtil {
    /**
     * Ensures the mobile number has the 91 prefix.
     * Input can be: "9876543210", "+919876543210", "919876543210", "09876543210"
     * Output: "919876543210" (always 12 digits starting with 91)
     */
    public static String ensure91Prefix(String mobile) {

        if (mobile == null || mobile.trim().isEmpty()) {
            throw new IllegalArgumentException("Mobile number cannot be empty");
        }

        String digits = mobile.replaceAll("\\D", "");

        if (digits.length() == 10) {
            return "91" + digits;
        }

        if (digits.length() == 12 && digits.startsWith("91")) {
            return digits;
        }

        if (digits.length() == 11 && digits.startsWith("0")) {
            return "91" + digits.substring(1);
        }

        throw new IllegalArgumentException("Invalid mobile number: " + mobile);
    }
}
