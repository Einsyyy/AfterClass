package com.afterclass;

import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class User {

    private static User current;

    private final int id;
    private final String email;
    private final String username;

    private User(int id, String email, String username) {
        this.id = id;
        this.email = email;
        this.username = username;
    }

    public static User current() {
        return current;
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public static String register(String email, String code, String username, String password, String confirmPassword) {
        String address = email == null ? "" : email.trim();
        String name = username == null ? "" : username.trim();
        String secret = password == null ? "" : password;
        String confirm = confirmPassword == null ? "" : confirmPassword;

        if (!EmailVerification.isValidEmail(address)) {
            return "Enter a valid email address.";
        }
        if (code == null || !code.replaceAll("\\s", "").matches("\\d{6}")) {
            return "Enter the 6-digit code from your email.";
        }
        if (!name.matches("[A-Za-z0-9_]{3,50}")) {
            return "Username must be 3 to 50 letters, numbers, or underscores.";
        }
        if (secret.isEmpty()) {
            return "Enter a password.";
        }
        if (!secret.equals(confirm)) {
            return "Passwords do not match.";
        }

        try {
            if (taken(address, name)) {
                return "An account with that email or username already exists.";
            }
            if (!EmailVerification.verifyCode(address, code)) {
                return "That code is wrong or it expired.";
            }
            String hash = BCrypt.hashpw(secret, BCrypt.gensalt());
            try (Connection connection = Database.connect();
                    PreparedStatement insert = connection.prepareStatement(
                            "INSERT INTO users (email, username, password_hash) VALUES (?, ?, ?)",
                            Statement.RETURN_GENERATED_KEYS)) {
                insert.setString(1, address);
                insert.setString(2, name);
                insert.setString(3, hash);
                insert.executeUpdate();
                try (ResultSet keys = insert.getGeneratedKeys()) {
                    keys.next();
                    current = new User(keys.getInt(1), address, name);
                }
            }
            CharacterLook.clear();
            CharacterLook.saveForCurrentUser();
            ShopInventory.invalidateOwned(current.id);
            PlayerSession.reset(0);
        } catch (SQLException ex) {
            return Database.explain(ex);
        }
        return "Account created. Logged in as " + name + ".";
    }

    public static String login(String username, String password) {
        String name = username == null ? "" : username.trim();
        String secret = password == null ? "" : password;
        if (name.isEmpty() || secret.isEmpty()) {
            return "Enter your username and password.";
        }

        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement(
                        "SELECT id, email, username, password_hash FROM users WHERE username = ?")) {
            select.setString(1, name);
            try (ResultSet rows = select.executeQuery()) {
                if (!rows.next() || !passwordMatches(secret, rows.getString("password_hash"))) {
                    return "Username or password is incorrect.";
                }
                current = new User(rows.getInt("id"), rows.getString("email"), rows.getString("username"));
            }
            PlayerSession.load(current.id);
        } catch (SQLException ex) {
            return Database.explain(ex);
        }
        return "Logged in as " + current.username + ".";
    }

    public static String logout() {
        if (current == null) {
            return "You are not logged in.";
        }
        int id = current.id;
        current = null;
        CharacterLook.clear();
        ShopInventory.invalidateOwned(id);
        PlayerSession.clear();
        return "Logged out.";
    }

    public static String requestPasswordReset(String email) {
        String address = email == null ? "" : email.trim();
        if (!EmailVerification.isValidEmail(address)) {
            return "Enter a valid email address.";
        }
        try {
            if (!emailExists(address)) {
                return "No account uses that email.";
            }
        } catch (SQLException ex) {
            return Database.explain(ex);
        }
        return EmailVerification.sendCode(address);
    }

    public static String resetPassword(String email, String code, String password, String confirmPassword) {
        String address = email == null ? "" : email.trim();
        String secret = password == null ? "" : password;
        String confirm = confirmPassword == null ? "" : confirmPassword;

        if (!EmailVerification.isValidEmail(address)) {
            return "Enter a valid email address.";
        }
        if (code == null || !code.replaceAll("\\s", "").matches("\\d{6}")) {
            return "Enter the 6-digit code from your email.";
        }
        if (secret.isEmpty()) {
            return "Enter a new password.";
        }
        if (!secret.equals(confirm)) {
            return "Passwords do not match.";
        }

        try {
            if (!emailExists(address)) {
                return "No account uses that email.";
            }
            if (!EmailVerification.verifyCode(address, code)) {
                return "That code is wrong or it expired.";
            }
            String hash = BCrypt.hashpw(secret, BCrypt.gensalt());
            try (Connection connection = Database.connect();
                    PreparedStatement update = connection.prepareStatement(
                            "UPDATE users SET password_hash = ? WHERE email = ?")) {
                update.setString(1, hash);
                update.setString(2, address);
                update.executeUpdate();
            }
        } catch (SQLException ex) {
            return Database.explain(ex);
        }
        return "Password updated. Log in with your username and the new password.";
    }

    private static boolean passwordMatches(String password, String hash) {
        try {
            return BCrypt.checkpw(password, hash);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static boolean emailExists(String email) throws SQLException {
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement(
                        "SELECT id FROM users WHERE email = ?")) {
            select.setString(1, email);
            try (ResultSet rows = select.executeQuery()) {
                return rows.next();
            }
        }
    }

    private static boolean taken(String email, String username) throws SQLException {
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement(
                        "SELECT id FROM users WHERE email = ? OR username = ?")) {
            select.setString(1, email);
            select.setString(2, username);
            try (ResultSet rows = select.executeQuery()) {
                return rows.next();
            }
        }
    }
}
