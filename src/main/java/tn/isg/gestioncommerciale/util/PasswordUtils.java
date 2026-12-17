package tn.isg.gestioncommerciale.util;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PasswordUtils {

    private static final String PREFIX = "pbkdf2-sha256";

    private static final String ALGORITHM =
            "PBKDF2WithHmacSHA256";

    private static final int ITERATIONS = 600_000;
    private static final int SALT_LENGTH = 16;
    private static final int KEY_LENGTH = 256;

    private static final SecureRandom RANDOM =
            new SecureRandom();

    // Prevent instantiation
    private PasswordUtils() {
    }

    // Generate a secure password hash
    public static String hashPassword(String password) {

        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException(
                    "Password is required.");
        }

        byte[] salt = new byte[SALT_LENGTH];

        RANDOM.nextBytes(salt);

        byte[] hash = derive(password, salt);

        try {

            return PREFIX + "$" + ITERATIONS + "$"
                    + Base64.getEncoder().encodeToString(salt)
                    + "$"
                    + Base64.getEncoder().encodeToString(hash);

        } finally {

            Arrays.fill(hash, (byte) 0);
        }
    }

    // Verify a password against a stored hash
    public static boolean verifyPassword(
            String password, String encodedHash) {

        if (password == null || password.isEmpty()
                || encodedHash == null
                || encodedHash.length() > 255) {

            return false;
        }

        String[] parts = encodedHash.split("\\$", -1);

        if (parts.length != 4
                || !PREFIX.equals(parts[0])
                || !Integer.toString(ITERATIONS).equals(parts[1])) {

            return false;
        }

        byte[] salt;
        byte[] expectedHash;

        try {

            salt = Base64.getDecoder().decode(parts[2]);

            expectedHash =
                    Base64.getDecoder().decode(parts[3]);

        } catch (IllegalArgumentException e) {

            return false;
        }

        if (salt.length != SALT_LENGTH
                || expectedHash.length != KEY_LENGTH / 8) {

            return false;
        }

        byte[] actualHash = derive(password, salt);

        try {

            return MessageDigest.isEqual(
                    expectedHash, actualHash);

        } finally {

            Arrays.fill(actualHash, (byte) 0);
            Arrays.fill(expectedHash, (byte) 0);
        }
    }

    // Derive a hash using PBKDF2
    private static byte[] derive(
            String password, byte[] salt) {

        char[] chars = password.toCharArray();

        PBEKeySpec spec = new PBEKeySpec(
                chars, salt, ITERATIONS, KEY_LENGTH);

        try {

            return SecretKeyFactory.getInstance(ALGORITHM)
                    .generateSecret(spec)
                    .getEncoded();

        } catch (GeneralSecurityException e) {

            throw new IllegalStateException(
                    "Password derivation failed.", e);

        } finally {

            spec.clearPassword();

            Arrays.fill(chars, '\0');
        }
    }
}
