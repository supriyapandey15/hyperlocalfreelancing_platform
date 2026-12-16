
package com.skillsphere.util;

import org.mindrot.jbcrypt.BCrypt;

public class GenerateAdminHash {

	public static void main(String[] args) {
		String password = "Admin@123";

		String hash = BCrypt.hashpw(password, BCrypt.gensalt(12));

		System.out.println("BCrypt hash: " + hash);
		System.out.println("Verified: " + BCrypt.checkpw(password, hash));
	}
}
