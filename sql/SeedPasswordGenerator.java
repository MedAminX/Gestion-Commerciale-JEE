import java.io.Console;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Local setup helper. Run from CMD, not from the web application. */
public class SeedPasswordGenerator {
    private static final int ITERATIONS = 600_000;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String[] ROLES = {
        "ADMIN", "COMMERCIAL", "MAGASINIER", "COMPTABLE"
    };

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("Usage: java SeedPasswordGenerator.java template.sql local-output.sql");
            return;
        }
        Console console = System.console();
        if (console == null) {
            throw new IllegalStateException("Run this helper in an interactive CMD window.");
        }
        Path source = Path.of(args[0]);
        Path output = Path.of(args[1]);
        if (Files.exists(output)) {
            throw new IllegalStateException("Output already exists; choose a new local file name.");
        }
        String sql = Files.readString(source, StandardCharsets.UTF_8);
        for (String role : ROLES) {
            String marker = "__HASH_" + role + "__";
            if (!sql.contains(marker) || sql.indexOf(marker) != sql.lastIndexOf(marker)) {
                throw new IllegalArgumentException("Invalid template marker: " + role);
            }
        }
        for (String role : ROLES) {
            char[] password = readConfirmedPassword(console, role);
            try {
                sql = sql.replace("__HASH_" + role + "__", encode(password));
            } finally {
                Arrays.fill(password, '\0');
            }
        }
        // UTF-8 BOM helps SQL editors recognize accented characters.
        if (!sql.startsWith("\uFEFF")) sql = "\uFEFF" + sql;
        Files.writeString(output, sql, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
        console.printf("Local SQL file created: %s%n", output.toAbsolutePath());
        console.printf("Keep it private. Do not share it or commit it to version control.%n");
    }

    private static char[] readConfirmedPassword(Console console, String role) {
        while (true) {
            char[] first = console.readPassword("%s password (at least 12 characters): ", role);
            if (first == null) throw new IllegalStateException("Input cancelled.");
            char[] second = null;
            boolean accepted = false;
            try {
                second = console.readPassword("Confirm password: ");
                if (second == null) throw new IllegalStateException("Input cancelled.");
                accepted = first.length >= 12 && Arrays.equals(first, second);
                if (accepted) return first;
                console.printf("Passwords must match and contain at least 12 characters.%n");
            } finally {
                if (second != null) Arrays.fill(second, '\0');
                if (!accepted) Arrays.fill(first, '\0');
            }
        }
    }

    static String encode(char[] password) throws Exception {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, 256);
        byte[] derived = null;
        try {
            derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            return "pbkdf2-sha256$" + ITERATIONS + "$"
                    + Base64.getEncoder().encodeToString(salt) + "$"
                    + Base64.getEncoder().encodeToString(derived);
        } finally {
            spec.clearPassword();
            if (derived != null) Arrays.fill(derived, (byte) 0);
        }
    }
}
