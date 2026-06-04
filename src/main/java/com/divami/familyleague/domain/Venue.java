package com.divami.familyleague.domain;

import com.divami.familyleague.domain.audit.Auditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A stadium/ground. {@code timezone} is for display; lock math stays UTC (D15). */
@Entity
@Table(name = "venue")
@Getter
@Setter
public class Venue extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", length = 150, nullable = false)
    private String name;

    @Column(name = "city", length = 100, nullable = false)
    private String city;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "country", columnDefinition = "char(2)", length = 2, nullable = false)
    private String country;

    @Column(name = "timezone", length = 64, nullable = false)
    private String timezone;

    @Column(name = "capacity")
    private Integer capacity;
}
