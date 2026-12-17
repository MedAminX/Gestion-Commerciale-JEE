
package tn.isg.gestioncommerciale;

import java.sql.Connection;
import java.util.List;
import java.util.UUID;

import tn.isg.gestioncommerciale.model.*;
import tn.isg.gestioncommerciale.service.*;
import tn.isg.gestioncommerciale.util.DatabaseConnection;

public class UtilisateurServiceTest {

    private static final int ADMIN = 1;
    private static final int COMMERCIAL = 2;

    public static void main(String[] args) throws Exception {

        // Prevent execution on the main database
        try (Connection c = DatabaseConnection.getConnection()) {

            check("GestionCommercialeServicesTest"
                    .equals(c.getCatalog()),
                    "Wrong database. Test execution refused.");

            System.out.println("Database: " + c.getCatalog());
        }

        UtilisateurService service = new UtilisateurService();
        AuthService auth = new AuthService();

        // T01: Read users as administrator
        List<Utilisateur> users = service.findAll(ADMIN);

        int initialCount = users.size();

        check(initialCount >= 4, "Missing initial users");

        for (Utilisateur user : users) {

            check(user.getPasswordHash() == null,
                    "Password hash exposed");
        }

        System.out.println("Initial users: " + initialCount);
        pass("T01 - Administrator access");


        // Prepare fictional credentials
        String email = UUID.randomUUID()
                + "@example.invalid";

        String password = UUID.randomUUID().toString();

        Utilisateur user = new Utilisateur();

        user.setNom("ServiceTest");
        user.setPrenom("Demo");
        user.setEmail(email);
        user.setRole(Role.COMMERCIAL);


        // T02: Unauthorized operations
        expectBusiness(() -> service.findAll(COMMERCIAL));

        expectBusiness(() ->
                service.createUser(user, password, COMMERCIAL));

        expectBusiness(() ->
                service.changeRole(2, Role.ADMINISTRATEUR, 2));

        expectBusiness(() ->
                service.disableUser(2, 3));

        expectBusiness(() -> service.findAll(-1));

        pass("T02 - Unauthorized operations rejected");


        // T03: Create a new user
        int userId = service.createUser(
                user, password, ADMIN);

        check(userId > 0, "Invalid generated ID");

        Utilisateur created = findUser(service, userId);

        check(email.equals(created.getEmail()),
                "Incorrect email");

        check(created.getRole() == Role.COMMERCIAL,
                "Incorrect role");

        check(created.isActif(),
                "New user must be active");

        check(created.getPasswordHash() == null,
                "Password hash exposed");

        pass("T03 - User creation");

        System.out.println("Generated user ID: " + userId);


        // T04: Authenticate the new user
        SessionUser session = auth.authenticate(
                email, password);

        check(session != null,
                "Authentication failed");

        check(session.getIdUtilisateur() == userId,
                "Incorrect session ID");

        check(session.getRole() == Role.COMMERCIAL,
                "Incorrect session role");

        check(auth.authenticate(email,
                UUID.randomUUID().toString()) == null,
                "Wrong password accepted");

        pass("T04 - New user authentication");


        // T05: Reject duplicate email
        expectBusiness(() ->
                service.createUser(user, password, ADMIN));

        pass("T05 - Duplicate email rejected");


        // T06: Reject invalid information
        expectBusiness(() ->
                service.createUser(user, "short", ADMIN));

        expectBusiness(() ->
                service.createUser(null, password, ADMIN));

        user.setEmail("invalid-email");

        expectBusiness(() ->
                service.createUser(user, password, ADMIN));

        user.setEmail(email);
        user.setRole(null);

        expectBusiness(() ->
                service.createUser(user, password, ADMIN));

        user.setRole(Role.COMMERCIAL);
        user.setNom("");

        expectBusiness(() ->
                service.createUser(user, password, ADMIN));

        user.setNom("ServiceTest");

        pass("T06 - Invalid inputs rejected");


        // T07: Change the user's role
        service.changeRole(
                userId, Role.ADMINISTRATEUR, ADMIN);

        check(findUser(service, userId).getRole()
                == Role.ADMINISTRATEUR,
                "Role update failed");

        SessionUser updatedSession =
                auth.authenticate(email, password);

        check(updatedSession != null,
                "Authentication failed after role update");

        check(updatedSession.getRole()
                == Role.ADMINISTRATEUR,
                "Updated role not returned");

        check(!service.findAll(userId).isEmpty(),
                "New administrator access failed");

        pass("T07 - Role update");


        // T08: Protect the administrator account
        expectBusiness(() ->
                service.disableUser(ADMIN, ADMIN));

        expectBusiness(() ->
                service.changeRole(
                        ADMIN, Role.COMMERCIAL, ADMIN));

        expectBusiness(() ->
                service.changeRole(
                        -1, Role.COMMERCIAL, ADMIN));

        expectBusiness(() ->
                service.disableUser(-1, ADMIN));

        pass("T08 - Administrator protection");


        // T09: Disable the temporary account
        service.disableUser(userId, ADMIN);

        check(!findUser(service, userId).isActif(),
                "Account is still active");

        check(auth.authenticate(email, password) == null,
                "Inactive account authenticated");

        expectBusiness(() -> service.findAll(userId));

        // Repeated deactivation must remain harmless
        service.disableUser(userId, ADMIN);

        pass("T09 - Disabled account rejected");


        // T10: Verify final database state
        List<Utilisateur> finalUsers =
                service.findAll(ADMIN);

        check(finalUsers.size() == initialCount + 1,
                "Unexpected user count");

        for (Utilisateur original : users) {

            Utilisateur current = findUser(
                    service, original.getIdUtilisateur());

            check(original.getRole() == current.getRole(),
                    "Existing role modified");

            check(original.isActif() == current.isActif(),
                    "Existing account state modified");

            check(original.getEmail().equals(current.getEmail()),
                    "Existing email modified");
        }

        pass("T10 - Final state");

        System.out.println("--------------------------");
        System.out.println("Initial users: " + initialCount);
        System.out.println("Final users: " + finalUsers.size());
        System.out.println("Test account: INACTIVE");

        System.out.println(
                "ALL 10 USER SERVICE TESTS PASSED");
    }


    // Retrieve a user from the service
    private static Utilisateur findUser(
            UtilisateurService service, int userId) {

        return service.findAll(ADMIN).stream()
                .filter(u -> u.getIdUtilisateur() == userId)
                .findFirst()
                .orElseThrow();
    }


    // Verify that an operation is rejected
    private static void expectBusiness(Runnable action) {

        try {

            action.run();

        } catch (BusinessException e) {

            return;
        }

        throw new AssertionError(
                "Expected BusinessException");
    }


    // Verify a test condition
    private static void check(
            boolean condition, String message) {

        if (!condition) {
            throw new AssertionError(message);
        }
    }


    // Display a successful test
    private static void pass(String name) {

        System.out.println("[PASS] " + name);
    }
}
