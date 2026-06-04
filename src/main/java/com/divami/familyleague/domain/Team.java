package com.divami.familyleague.domain;

import com.divami.familyleague.domain.audit.Auditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** Stable franchise identity, independent of season (D3, D4). */
@Entity
@Table(name = "team")
@Getter
@Setter
public class Team extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "canonical_name", columnDefinition = "citext", nullable = false)
    private String canonicalName;

    @Column(name = "external_ref", length = 64)
    private String externalRef;
}
