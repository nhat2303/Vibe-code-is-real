package com.quanan.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/** Băm mật khẩu SHA-256 có salt. Định dạng lưu: salt:hash (không bao giờ lưu mật khẩu thô). */
public final class PasswordUtil {
    private static final SecureRandom RNG = new SecureRandom();

    private PasswordUtil() {
    }

    public static String hash(String password) {
        byte[] salt = new byte[16];
        RNG.nextBytes(salt);
        String saltHex = hex(salt);
        return saltHex + ":" + sha256Hex(saltHex + password);
    }

    public static boolean verify(String password, String stored) {
        if (stored == null) {
            return false;
        }
        int i = stored.indexOf(':');
        if (i < 0) {
            return false;
        }
        String salt = stored.substring(0, i);
        String expected = stored.substring(i + 1);
        String actual = sha256Hex(salt + password);
        // So sánh thời gian cố định
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256Hex(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return hex(md.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
