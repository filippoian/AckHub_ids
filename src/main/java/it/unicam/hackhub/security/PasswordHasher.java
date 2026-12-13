package it.unicam.hackhub.security;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

public final class PasswordHasher {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();
    private static final int ITERATIONS = 600_000;
    private static final String PREFIX = "pbkdf2-sha256$" + ITERATIONS + "$";

    private PasswordHasher() {
    }

    public static String hashPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.isBlank()) {
            throw new IllegalArgumentException("Password is required");
        }
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return PREFIX + HEX.formatHex(salt) + "$" + HEX.formatHex(derive(plainPassword, salt));
    }

    public static boolean verifyPassword(String plainPassword, String storedHash) {
        if (plainPassword == null || plainPassword.isBlank() || storedHash == null) {
            return false;
        }
        try {
            // Compatibilità in lettura con password e codici dei database precedenti.
            if (storedHash.length() == 64) {
                byte[] legacy = MessageDigest.getInstance("SHA-256")
                        .digest(plainPassword.getBytes(StandardCharsets.UTF_8));
                return MessageDigest.isEqual(HEX.parseHex(storedHash), legacy);
            }
            if (!storedHash.startsWith(PREFIX)) return false;
            String[] parts = storedHash.substring(PREFIX.length()).split("\\$", -1);
            if (parts.length != 2 || parts[0].length() != 32 || parts[1].length() != 64) return false;
            return MessageDigest.isEqual(HEX.parseHex(parts[1]), derive(plainPassword, HEX.parseHex(parts[0])));
        } catch (IllegalArgumentException malformedHash) {
            return false;
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("SHA-256 non disponibile", ex);
        }
    }

    private static byte[] derive(String password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("PBKDF2 non disponibile", ex);
        } finally {
            spec.clearPassword();
        }
    }
}
