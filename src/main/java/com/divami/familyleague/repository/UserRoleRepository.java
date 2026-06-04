package com.divami.familyleague.repository;

import com.divami.familyleague.domain.UserRole;
import com.divami.familyleague.domain.UserRoleId;
import com.divami.familyleague.domain.type.RoleName;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRoleRepository extends JpaRepository<UserRole, UserRoleId> {

    /** Role names granted to a user (cross-join since UserRole holds plain id columns). */
    @Query("""
            select r.name from Role r, UserRole ur
            where ur.id.roleId = r.id and ur.id.userId = :userId
              and ur.deleted = false and r.deleted = false
            """)
    List<RoleName> findRoleNamesByUserId(@Param("userId") UUID userId);

    @Query("""
            select count(ur) > 0 from Role r, UserRole ur
            where ur.id.roleId = r.id and r.name = :name
              and ur.deleted = false and r.deleted = false
            """)
    boolean existsByRoleName(@Param("name") RoleName name);
}
