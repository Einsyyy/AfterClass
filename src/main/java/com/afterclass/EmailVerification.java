package com.afterclass;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Properties;

public final class EmailVerification {

    private static final SecureRandom RANDOM = new SecureRandom();

    private EmailVerification() {
    }

    public static String sendCode(String email) {
        String address = normalizeEmail(email);
        if (!isValidEmail(address)) {
            return "Enter a valid email address.";
        }
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        try (Connection connection = Database.connect()) {
            try (PreparedStatement retire = connection.prepareStatement(
                    "UPDATE email_verifications SET used = TRUE WHERE email = ? AND used = FALSE")) {
                retire.setString(1, address);
                retire.executeUpdate();
            }
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO email_verifications (email, code, expires_at) VALUES (?, ?, NOW() + INTERVAL '5 minutes')")) {
                insert.setString(1, address);
                insert.setString(2, code);
                insert.executeUpdate();
            }
        } catch (SQLException ex) {
            return Database.explain(ex);
        }

        try {
            deliver(address, code);
        } catch (MessagingException | SQLException ex) {
            forget(address, code);
            if (ex instanceof SQLException sqlException) {
                return Database.explain(sqlException);
            }
            return explainMail((MessagingException) ex);
        }
        return "Code sent. It expires in 5 minutes.";
    }

    public static boolean verifyCode(String email, String code) throws SQLException {
        String address = normalizeEmail(email);
        String entered = code == null ? "" : code.replaceAll("\\s", "");
        if (!entered.matches("\\d{6}")) {
            return false;
        }
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement("""
                        SELECT id FROM email_verifications
                        WHERE email = ? AND code = ? AND used = FALSE AND expires_at > NOW()
                        ORDER BY id DESC
                        LIMIT 1
                        """)) {
            select.setString(1, address);
            select.setString(2, entered);
            try (ResultSet rows = select.executeQuery()) {
                if (!rows.next()) {
                    return false;
                }
                int id = rows.getInt("id");
                try (PreparedStatement mark = connection.prepareStatement(
                        "UPDATE email_verifications SET used = TRUE WHERE id = ?")) {
                    mark.setInt(1, id);
                    mark.executeUpdate();
                }
                return true;
            }
        }
    }

    private static void deliver(String to, String code) throws MessagingException, SQLException {
        Properties config = Database.loadConfig("mail.properties");
        String user = config.getProperty("mail.user", "").trim();
        String password = config.getProperty("mail.password", "").replace(" ", "");
        if (user.isEmpty() || password.isEmpty() || password.equals("pasteapppasswordhere")) {
            throw new MessagingException("missing app password");
        }

        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(user, password);
            }
        });

        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(user));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
        message.setSubject("Your AfterClass verification code");
        message.setText("Your verification code is " + code + ".\n\nIt expires in 5 minutes.");
        Transport.send(message);
    }

    private static void forget(String email, String code) {
        try (Connection connection = Database.connect();
                PreparedStatement delete = connection.prepareStatement(
                        "DELETE FROM email_verifications WHERE email = ? AND code = ? AND used = FALSE")) {
            delete.setString(1, email);
            delete.setString(2, code);
            delete.executeUpdate();
        } catch (SQLException ignored) {
            // The user still needs the mail error more than a cleanup error.
        }
    }

    private static String explainMail(MessagingException ex) {
        String message = ex.getMessage() == null ? "" : ex.getMessage();
        if (message.contains("missing app password")) {
            return "Put your Gmail address and app password in config/mail.properties.";
        }
        if (message.contains("535") || message.toLowerCase().contains("authentication")) {
            return "Gmail rejected the app password. Check config/mail.properties.";
        }
        return "Could not send the email. " + message;
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim();
    }

    static boolean isValidEmail(String email) {
        return email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$") && email.length() <= 255;
    }
}
