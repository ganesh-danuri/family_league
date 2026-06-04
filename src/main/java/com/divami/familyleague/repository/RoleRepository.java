package com.divami.familyleague.repository;

import com.divami.familyleague.domain.Role;
import com.divami.familyleague.domain.type.RoleName;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Short> {

    Optional<Role> findByName(RoleName name);
}
