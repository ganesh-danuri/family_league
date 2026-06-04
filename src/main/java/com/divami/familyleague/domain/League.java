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

/** Umbrella brand, e.g. "IPL" (D1). */
@Entity
@Table(name = "league")
@Getter
@Setter
public class League extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "name", columnDefinition = "citext", nullable = false)
    private String name;

    @Column(name = "description")
    private String description;
}
