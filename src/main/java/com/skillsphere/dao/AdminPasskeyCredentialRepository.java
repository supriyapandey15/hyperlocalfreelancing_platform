
package com.skillsphere.dao;

import com.skillsphere.util.HibernateUtil;
import com.yubico.webauthn.CredentialRepository;
import com.yubico.webauthn.RegisteredCredential;
import com.yubico.webauthn.data.ByteArray;
import com.yubico.webauthn.data.PublicKeyCredentialDescriptor;

import org.hibernate.Session;
import org.hibernate.query.NativeQuery;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Base64;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

public class AdminPasskeyCredentialRepository
        implements CredentialRepository {

    private Connection getConnection() {
        throw new UnsupportedOperationException(
            "Use Hibernate sessions for database access."
        );
    }

    private byte[] decodeBase64Url(String value) {
        return Base64.getUrlDecoder().decode(value);
    }

    private byte[] decodeBase64(String value) {
        return Base64.getDecoder().decode(value);
    }

    @Override
    public Set<PublicKeyCredentialDescriptor>
    getCredentialIdsForUsername(String username) {

        Set<PublicKeyCredentialDescriptor> credentials =
                new HashSet<>();

        try (Session session =
                     HibernateUtil.getSessionFactory().openSession()) {

            // Update this query if your admin table uses different
            // column or table names.
            String sql =
                "SELECT c.credential_id " +
                "FROM admin_passkey_credentials c " +
                "JOIN admins a ON a.admin_id = c.admin_id " +
                "WHERE LOWER(a.username) = LOWER(:username)";

            NativeQuery<String> query =
                session.createNativeQuery(sql, String.class);

            query.setParameter("username", username);

            for (String credentialId : query.getResultList()) {
                credentials.add(
                    PublicKeyCredentialDescriptor.builder()
                        .id(new ByteArray(
                            decodeBase64Url(credentialId)))
                        .build()
                );
            }
        }

        return credentials;
    }

    @Override
    public Optional<ByteArray>
    getUserHandleForUsername(String username) {

        try (Session session =
                     HibernateUtil.getSessionFactory().openSession()) {

            String sql =
                "SELECT c.admin_id " +
                "FROM admin_passkey_credentials c " +
                "JOIN admin a ON a.id = c.admin_id " +
                "WHERE LOWER(a.username) = LOWER(:username)";

            NativeQuery<Integer> query =
                session.createNativeQuery(sql, Integer.class);

            query.setParameter("username", username);
            query.setMaxResults(1);

            return query.getResultList().stream()
                .findFirst()
                .map(id -> new ByteArray(
                    String.valueOf(id).getBytes(
                        StandardCharsets.UTF_8)));
        }
    }

    @Override
    public Optional<String>
    getUsernameForUserHandle(ByteArray userHandle) {

        String handle = new String(
            userHandle.getBytes(), StandardCharsets.UTF_8);

        final int adminId;

        try {
            adminId = Integer.parseInt(handle);
        } catch (NumberFormatException ex) {
            return Optional.empty();
        }

        try (Session session =
                     HibernateUtil.getSessionFactory().openSession()) {

            String sql =
                "SELECT username FROM admin WHERE id = :adminId";

            NativeQuery<String> query =
                session.createNativeQuery(sql, String.class);

            query.setParameter("adminId", adminId);
            query.setMaxResults(1);

            return query.getResultList().stream().findFirst();
        }
    }

    @Override
    public Optional<RegisteredCredential> lookup(
            ByteArray credentialId, ByteArray userHandle) {

        return lookupAll(credentialId).stream()
            .filter(c -> c.getUserHandle().equals(userHandle))
            .findFirst();
    }

    @Override
    public Set<RegisteredCredential> lookupAll(
            ByteArray credentialId) {

        Set<RegisteredCredential> result = new HashSet<>();

        String encodedId = Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(credentialId.getBytes());

        try (Session session =
                     HibernateUtil.getSessionFactory().openSession()) {

            String sql =
                "SELECT admin_id, public_key_cose, signature_counter " +
                "FROM admin_passkey_credentials " +
                "WHERE credential_id = :credentialId";

            NativeQuery<Object[]> query =
                session.createNativeQuery(sql, Object[].class);

            query.setParameter("credentialId", encodedId);

            for (Object[] row : query.getResultList()) {
                int adminId = ((Number) row[0]).intValue();
                String publicKey = (String) row[1];
                long counter = ((Number) row[2]).longValue();

                result.add(
                    RegisteredCredential.builder()
                        .credentialId(credentialId)
                        .userHandle(new ByteArray(
                            String.valueOf(adminId).getBytes(
                                StandardCharsets.UTF_8)))
                        .publicKeyCose(new ByteArray(
                            decodeBase64(publicKey)))
                        .signatureCount(counter)
                        .build()
                );
            }
        }

        return result;
    }
}
