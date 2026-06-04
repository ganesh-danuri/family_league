package com.divami.familyleague.domain.audit;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

/**
 * Full audit footprint (D10): adds updated_* and the soft-delete metadata.
 * Used by structural tables. deleted_at/deleted_by are set by application soft-delete logic
 * (not auto-populated, unlike the @LastModified* fields).
 */
@MappedSuperclass
@Getter
@Setter
public abstract class Auditable extends BaseAudit {

    @LastModifiedDate
    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    @LastModifiedBy
    @Column(name = "updated_by")
    private UUID updatedBy;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    @Column(name = "deleted_by")
    private UUID deletedBy;
}
