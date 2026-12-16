
package com.skillsphere.dao;

import java.util.List;

import org.hibernate.Session;
import org.hibernate.Transaction;

import com.skillsphere.model.ServiceListing;
import com.skillsphere.util.HibernateUtil;

public class ServiceDAO {

    // 1. Add a new service
    public ServiceListing save(ServiceListing service) {
        Transaction tx = null;

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            tx = session.beginTransaction();
            session.persist(service);
            tx.commit();

            return service;

        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            throw new RuntimeException("Failed to save service", e);
        }
    }

    // 2. Get all services belonging to one freelancer
    public List<ServiceListing> findByFreelancerId(
            Integer freelancerId) {

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            return session.createQuery(
                    "FROM ServiceListing s "
                    + "WHERE s.freelancerId = :freelancerId "
                    + "ORDER BY s.createdAt DESC",
                    ServiceListing.class)
                    .setParameter("freelancerId", freelancerId)
                    .getResultList();
        }
    }

    // 3. Find a service only if it belongs to this freelancer
    public ServiceListing findByIdAndFreelancer(
            Integer serviceId,
            Integer freelancerId) {

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            List<ServiceListing> results = session.createQuery(
                    "FROM ServiceListing s "
                    + "WHERE s.serviceId = :serviceId "
                    + "AND s.freelancerId = :freelancerId",
                    ServiceListing.class)
                    .setParameter("serviceId", serviceId)
                    .setParameter("freelancerId", freelancerId)
                    .setMaxResults(1)
                    .getResultList();

            return results.isEmpty() ? null : results.get(0);
        }
    }

    // 4. Find a service by its ID
    public ServiceListing findById(Integer serviceId) {

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            List<ServiceListing> results = session.createQuery(
                    "FROM ServiceListing s "
                    + "WHERE s.serviceId = :serviceId",
                    ServiceListing.class)
                    .setParameter("serviceId", serviceId)
                    .setMaxResults(1)
                    .getResultList();

            return results.isEmpty() ? null : results.get(0);
        }
    }

    // 5. Find the freelancer who owns a service
    public Integer findFreelancerIdForService(Integer serviceId) {

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            return session.createQuery(
                    "SELECT s.freelancerId "
                    + "FROM ServiceListing s "
                    + "WHERE s.serviceId = :serviceId",
                    Integer.class)
                    .setParameter("serviceId", serviceId)
                    .uniqueResult();
        }
    }

    // 6. Get all active services for customers to browse and book
    public List<ServiceListing> findAllActive() {

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            return session.createQuery(
                    "FROM ServiceListing s "
                    + "WHERE s.status = :status "
                    + "ORDER BY s.createdAt DESC",
                    ServiceListing.class)
                    .setParameter("status", "ACTIVE")
                    .getResultList();
        }
    }

    // 7. Update an existing service
    public boolean update(ServiceListing service) {
        Transaction tx = null;

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            tx = session.beginTransaction();
            session.merge(service);
            tx.commit();

            return true;

        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            throw new RuntimeException("Failed to update service", e);
        }
    }

    // 8. Delete a service belonging to a specific freelancer
    public boolean delete(
            Integer serviceId,
            Integer freelancerId) {

        Transaction tx = null;

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            tx = session.beginTransaction();

            int deleted = session.createMutationQuery(
                    "DELETE FROM ServiceListing s "
                    + "WHERE s.serviceId = :serviceId "
                    + "AND s.freelancerId = :freelancerId")
                    .setParameter("serviceId", serviceId)
                    .setParameter("freelancerId", freelancerId)
                    .executeUpdate();

            tx.commit();

            return deleted > 0;

        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            throw new RuntimeException("Failed to delete service", e);
        }
    }
}
