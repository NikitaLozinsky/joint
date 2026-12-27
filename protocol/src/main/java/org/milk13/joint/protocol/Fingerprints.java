package org.milk13.joint.protocol;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.cert.Certificate;
import java.security.cert.CertificateEncodingException;

/** Full TLS identity for pinning, plus the C9.1 display and discovery forms. */
public final class Fingerprints {
    private static final String HEX = "0123456789abcdef";
    private static final String BASE32 = "0123456789ABCDEFGHJKMNPQRSTVWXYZ";

    private Fingerprints() { }

    public static String sha256(Certificate certificate) throws CertificateEncodingException {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(certificate.getEncoded());
            StringBuilder hex = new StringBuilder(64);
            for (byte b : digest) hex.append(HEX.charAt((b & 255) >>> 4)).append(HEX.charAt(b & 15));
            return hex.toString();
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }

    /** First 100 bits, most significant first. The wire format has no separators. */
    public static String compact(String full) {
        if (full == null || !full.matches("[0-9A-Fa-f]{64}")) throw new IllegalArgumentException("Expected SHA-256 hex");
        StringBuilder code = new StringBuilder(20);
        int bits = 0, remaining = 0;
        for (int i = 0; i < 25; i++) {
            bits = (bits << 4) | Character.digit(full.charAt(i), 16);
            remaining += 4;
            if (remaining >= 5) {
                remaining -= 5;
                code.append(BASE32.charAt((bits >>> remaining) & 31));
            }
        }
        return code.toString();
    }

    public static String display(String full) {
        String code = compact(full);
        return code.substring(0, 5) + "-" + code.substring(5, 10) + "-" + code.substring(10, 15) + "-" + code.substring(15);
    }

    public static boolean matches(String shortFingerprint, String fullSha256Hex) {
        if (shortFingerprint == null) return false;
        String expected = compact(fullSha256Hex);
        int index = 0;
        for (int i = 0; i < shortFingerprint.length(); i++) {
            char ch = shortFingerprint.charAt(i);
            if (ch == '-' || ch == ' ') continue;
            if (ch > 127 || index == expected.length()) return false;
            ch = Character.toUpperCase(ch);
            if (ch == 'O') ch = '0';
            if (ch == 'I' || ch == 'L') ch = '1';
            if (ch != expected.charAt(index++)) return false;
        }
        return index == expected.length();
    }
}
