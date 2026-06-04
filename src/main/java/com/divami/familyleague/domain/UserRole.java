package com.divami.familyleague.domain;

import com.divami.familyleague.domain.audit.Auditable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Join of user to role (RBAC). Composite PK (user_id, role_id). */
@Entity
@Table(name = "user_role")
@Getter
@Setter
public class UserRole extends Auditable {

    @EmbeddedId
    private UserRoleId id;
}
