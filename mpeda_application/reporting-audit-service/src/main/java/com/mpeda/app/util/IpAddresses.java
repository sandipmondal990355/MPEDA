package com.mpeda.app.util;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.regex.Pattern;

/** Validates IP literals without ever doing a DNS lookup. */
public final class IpAddresses {

    private static final Pattern V4 = Pattern.compile("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$");
    private static final Pattern V6_CHARS = Pattern.compile("^[0-9a-fA-F:.]+$");

    private IpAddresses() {
    }

    /** @return normalised literal, or null for blank input; throws IllegalArgumentException if not an IP literal. */
    public static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String s = raw.trim();
        var m = V4.matcher(s);
        if (m.matches()) {
            for (int i = 1; i <= 4; i++) {
                if (Integer.parseInt(m.group(i)) > 255) {
                    throw new IllegalArgumentException("Invalid IP address: " + raw);
                }
            }
            return s;
        }
        if (s.contains(":") && V6_CHARS.matcher(s).matches()) {
            try {
                return InetAddress.getByName(s).getHostAddress();   // literal only, no DNS
            } catch (UnknownHostException e) {
                throw new IllegalArgumentException("Invalid IP address: " + raw);
            }
        }
        throw new IllegalArgumentException("Invalid IP address: " + raw);
    }
}
