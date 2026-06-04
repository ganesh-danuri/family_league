package com.divami.familyleague.repository;

import com.divami.familyleague.domain.User;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Email matching is case-insensitive at the DB level (citext). */
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailAndDeletedFalse(String email);

    boolean existsByEmailAndDeletedFalse(String email);

    boolean existsByAvatarNameAndDeletedFalse(String avatarName);

    /**
     * Ids of all active admins — recipients for RESULT_ALERT / LEADERBOARD_READY notifications.
     * Native: comparing a native-PG-enum column (role.name) to an enum literal in JPQL makes Hibernate
     * cast to the Java class name ("rolename"), which is not the DB type — so we cast explicitly here.
     */
    @Query(value = """
            SELECT ur.user_id FROM user_role ur
            JOIN role r ON r.id = ur.role_id
            WHERE r.name = 'ADMIN'::role_name
              AND ur.deleted = false AND r.deleted = false
            """, nativeQuery = true)
    List<UUID> findAdminUserIds();
}
