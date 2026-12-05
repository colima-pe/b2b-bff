package com.colima.bff.repository;

import com.colima.bff.model.Store;
import com.colima.bff.model.UserAccount;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class UserRepository {

    private final JdbcClient jdbc;

    public UserRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<UserAccount> findActiveByIdentity(UUID identityId) {
        return jdbc.sql("""
                        SELECT id, email, full_name, job_title
                        FROM app_user
                        WHERE active AND identity_id = :identityId
                        """)
                .param("identityId", identityId)
                .query((rs, row) -> new UserAccount(
                        rs.getLong("id"),
                        rs.getString("email"),
                        rs.getString("full_name"),
                        rs.getString("job_title")))
                .optional();
    }

    public Optional<Long> findActiveId(UUID identityId) {
        return jdbc.sql("SELECT id FROM app_user WHERE active AND identity_id = :identityId")
                .param("identityId", identityId)
                .query(Long.class)
                .optional();
    }

    public List<Store> findActiveStores(long userId) {
        return jdbc.sql("""
                        SELECT s.id, s.name, s.city, s.site_id, s.country_code
                        FROM store s
                        JOIN user_store us ON us.store_id = s.id
                        WHERE s.active AND us.user_id = :userId
                        ORDER BY s.name, s.id
                        """)
                .param("userId", userId)
                .query((rs, row) -> toStore(rs))
                .list();
    }

    public Optional<Store> findActiveStore(long userId, long storeId) {
        return jdbc.sql("""
                        SELECT s.id, s.name, s.city, s.site_id, s.country_code
                        FROM store s
                        JOIN user_store us ON us.store_id = s.id
                        JOIN app_user u ON u.id = us.user_id
                        WHERE s.active AND u.active AND u.id = :userId AND s.id = :storeId
                        """)
                .param("userId", userId)
                .param("storeId", storeId)
                .query((rs, row) -> toStore(rs))
                .optional();
    }

    private static Store toStore(ResultSet rs) throws SQLException {
        return new Store(rs.getLong("id"), rs.getString("name"), rs.getString("city"), rs.getLong("site_id"),
                rs.getString("country_code"));
    }
}
