
package com.skillsphere.listener;

import com.skillsphere.util.HibernateUtil;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class HibernateShutdownListener
        implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent event) {
        System.out.println(
            "SkillSphere: Web application started."
        );
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        System.out.println(
            "SkillSphere: Closing Hibernate resources..."
        );

        HibernateUtil.shutdown();
    }
}
