
package tn.isg.gestioncommerciale;

import java.io.Console;
import java.util.Arrays;
import java.util.UUID;

import tn.isg.gestioncommerciale.service.AuthService;
import tn.isg.gestioncommerciale.model.SessionUser;
import tn.isg.gestioncommerciale.model.Role;

public class AuthServiceTest {

    public static void main(String[] args) {

        AuthService service = new AuthService();

        Console console = System.console();

        if (console == null) {
            System.out.println("Run this test from CMD.");
            return;
        }

        String email = "admin@example.invalid";

        char[] password = console.readPassword(
                "Enter demo admin password: ");

        if (password == null) {
            return;
        }

        try {

            // T01: Valid credentials
            SessionUser user = service.authenticate(
                    email, new String(password));

            check(user != null, "Authentication failed");

            System.out.println("[PASS] T01 - Authentication");

            // T02: Verify session information
            check(user.getIdUtilisateur() == 1,
                    "Incorrect user ID");

            check(user.getRole() == Role.ADMINISTRATEUR,
                    "Incorrect role");

            check(email.equals(user.getEmail()),
                    "Incorrect email");

            System.out.println("[PASS] T02 - Session information");

            // T03: Wrong password
            check(service.authenticate(
                    email, UUID.randomUUID().toString()) == null,
                    "Wrong password accepted");

            System.out.println("[PASS] T03 - Wrong password");

            // T04: Unknown email
            check(service.authenticate(
                    UUID.randomUUID() + "@example.invalid",
                    new String(password)) == null,
                    "Unknown account accepted");

            System.out.println("[PASS] T04 - Unknown email");

            // T05: Invalid inputs
            check(service.authenticate(null, "test") == null,
                    "Null email accepted");

            check(service.authenticate("", "test") == null,
                    "Empty email accepted");

            check(service.authenticate(email, null) == null,
                    "Null password accepted");

            check(service.authenticate(email, "") == null,
                    "Empty password accepted");

            System.out.println("[PASS] T05 - Invalid inputs");

            System.out.println("--------------------------");
            System.out.println("ALL 5 AUTH TESTS PASSED");

        } finally {

            Arrays.fill(password, '\0');
        }
    }

    private static void check(
            boolean condition, String message) {

        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
