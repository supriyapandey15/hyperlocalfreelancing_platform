
package com.skillsphere.service;

import java.util.Properties;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

public class EmailService {

	public void sendPasswordResetEmail(String recipient, String resetLink) throws Exception {

		String username = System.getenv("SKILLSPHERE_MAIL_USERNAME");
		String appPassword = System.getenv("SKILLSPHERE_MAIL_PASSWORD");

		if (username == null || appPassword == null || username.isBlank() || appPassword.isBlank()) {
			throw new IllegalStateException("Email credentials are not configured.");
		}

		Properties properties = new Properties();
		properties.put("mail.smtp.auth", "true");
		properties.put("mail.smtp.starttls.enable", "true");
		properties.put("mail.smtp.host", "smtp.gmail.com");
		properties.put("mail.smtp.port", "587");
		properties.put("mail.smtp.ssl.protocols", "TLSv1.2");
		properties.put("mail.debug", "true");

		Session session = Session.getInstance(properties, new Authenticator() {
			@Override
			protected PasswordAuthentication getPasswordAuthentication() {
				return new PasswordAuthentication(username, appPassword);
			}
		});

		try {
			MimeMessage message = new MimeMessage(session);
			message.setFrom(new InternetAddress(username));
			message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipient));
			message.setSubject("Reset your SkillSphere password", "UTF-8");

			String body = "Hello,\n\n" + "We received a request to reset your " + "SkillSphere password.\n\n"
					+ "Use this link to choose a new password:\n" + resetLink + "\n\n"
					+ "This link expires in 15 minutes and " + "can only be used once.\n\n" + "SkillSphere Team";

			message.setText(body, "UTF-8");
			Transport.send(message);

			System.out.println("Password reset email accepted by SMTP for: " + recipient);

		} catch (Exception e) {
			System.err.println("FAILED TO SEND PASSWORD RESET EMAIL");
			e.printStackTrace();
			throw e;
		}
	}
}
