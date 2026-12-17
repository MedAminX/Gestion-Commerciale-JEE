
package tn.isg.gestioncommerciale;

import java.io.Console;
import java.sql.Connection;
import java.util.Arrays;
import java.util.UUID;

import tn.isg.gestioncommerciale.model.Role;
import tn.isg.gestioncommerciale.model.Utilisateur;
import tn.isg.gestioncommerciale.service.UtilisateurService;
import tn.isg.gestioncommerciale.util.DatabaseConnection;

public class AuthSessionTestSetup {

    private static final int ADMIN = 1;

    public static void main(String[] args) throws Exception {

        // Protect the main database
        try (Connection c =
                DatabaseConnection.getConnection()) {

            if (!"GestionCommercialeServicesTest"
                    .equals(c.getCatalog())) {

                throw new IllegalStateException(
                        "Wrong database.");
            }

            System.out.println("Database: " + c.getCatalog());
        }

        UtilisateurService service =
                new UtilisateurService();

        if ((args.length == 1 || args.length == 2)&& "create".equals(args[0])) {

            Role selectedRole = args.length == 2
                     ? Role.valueOf(args[1])
                     : Role.COMMERCIAL;

            Console console = System.console();

            if (console == null) {
                throw new IllegalStateException(
                        "Run this program from CMD.");
            }

            char[] password = console.readPassword(
                    "Temporary password (12 characters minimum): ");

            if (password == null) {
                return;
            }

            try {

                String email = "webtest-"
                        + UUID.randomUUID()
                        + "@example.invalid";

                Utilisateur user = new Utilisateur();

                user.setNom("WebTest");
                user.setPrenom("Temporary");
                user.setEmail(email);
                user.setRole(selectedRole);

                int id = service.createUser(
                        user, new String(password), ADMIN);

                System.out.println("User ID: " + id);
                System.out.println("Email: " + email);
                System.out.println("Role: " + selectedRole);
                System.out.println("Status: ACTIVE");

            } finally {

                Arrays.fill(password, '\0');
            }

            return;
        }

        if (args.length != 2) {

            System.out.println("Usage:");
            System.out.println("create");
            System.out.println("disable <userId>");
            System.out.println("role <userId>");
            return;
        }

        int id = Integer.parseInt(args[1]);

        Utilisateur user = service.findAll(ADMIN)
                .stream()
                .filter(u -> u.getIdUtilisateur() == id)
                .findFirst()
                .orElseThrow();

        // Only modify fictional web test accounts
        if (!user.getEmail().startsWith("webtest-")
                || !user.getEmail().endsWith("@example.invalid")) {

            throw new IllegalStateException(
                    "Not a temporary web test account.");
        }

        switch (args[0]) {

            case "disable" -> {

                service.disableUser(id, ADMIN);

                System.out.println("User disabled.");
            }

            case "role" -> {

                service.changeRole(
                        id, Role.MAGASINIER, ADMIN);

                System.out.println(
                        "New role: MAGASINIER");
            }

            default -> throw new IllegalArgumentException(
                    "Unknown command.");
        }
    }
}
