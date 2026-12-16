package com.skillsphere.util;
import com.skillsphere.util.PasswordUtil;
import java.util.Properties;
import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

public final class EmailUtil {

    private EmailUtil() {
    }

    public static void sendResetEmail(
            String recipient, String resetLink)
            throws MessagingException {

        String host = requiredEnv("SMTP_HOST");
        String port = envOrDefault("SMTP_PORT", "587");
        String username = requiredEnv("SMTP_USERNAME");
        String password = requiredEnv("SMTP_PASSWORD");

        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", port);
        props.put("mail.smtp.ssl.protocols", "TLSv1.2");

        Session mailSession = Session.getInstance(
            props,
            new Authenticator() {
                @Override
                protected PasswordAuthentication
                        getPasswordAuthentication() {
                    return new PasswordAuthentication(
                            username, password);
                }
            }
        );

        MimeMessage message = new MimeMessage(mailSession);
        message.setFrom(new InternetAddress(username));
        message.setRecipients(
                Message.RecipientType.TO,
                InternetAddress.parse(recipient));
        message.setSubject(
                "Reset your SkillSphere password", "UTF-8");

        String body =
                "Hello,\n\n"
                + "We received a request to reset your SkillSphere password.\n\n"
                + "Use this link within 15 minutes:\n"
                + resetLink + "\n\n"
                + "If you did not request this, you can ignore this email.\n"
                + "Do not share this link with anyone.";

        message.setText(body, "UTF-8");
        Transport.send(message);
    }

    private static String requiredEnv(String name) {
        String value = System.getenv(name);

        if (value == null || value.trim().isEmpty()) {
            throw new IllegalStateException(
                    "Missing environment variable: " + name);
        }

        return value;
    }

    private static String envOrDefault(
            String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.trim().isEmpty()
                ? defaultValue : value;
    }
}