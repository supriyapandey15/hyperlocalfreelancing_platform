
package com.skillsphere.util;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

public class HibernateUtil {

	private static final SessionFactory SESSION_FACTORY = buildSessionFactory();

	private static SessionFactory buildSessionFactory() {
		try {
			System.out.println("Hibernate: Initializing SessionFactory...");

			SessionFactory factory = new Configuration().configure("hibernate.cfg.xml").buildSessionFactory();

			System.out.println("Hibernate: SessionFactory initialized.");
			return factory;

		} catch (Throwable ex) {
			System.err.println("Hibernate initialization failed:");
			ex.printStackTrace();

			throw new ExceptionInInitializerError(ex);
		}
	}

	public static SessionFactory getSessionFactory() {
		return SESSION_FACTORY;
	}

	public static void shutdown() {
		if (SESSION_FACTORY != null && !SESSION_FACTORY.isClosed()) {
			SESSION_FACTORY.close();
			System.out.println("Hibernate: SessionFactory closed.");
		}
	}
}
