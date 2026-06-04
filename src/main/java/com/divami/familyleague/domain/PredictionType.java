package com.divami.familyleague.domain;

import com.divami.familyleague.domain.audit.Auditable;
import com.divami.familyleague.domain.type.AnswerKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.type.PostgreSQLEnumJdbcType;

/** Add-only catalog of what can be predicted on a match (D7). Seeded in V4. */
@Entity
@Table(name = "prediction_type")
@Getter
@Setter
public class PredictionType extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "code", length = 30, nullable = false)
    private String code;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "answer_kind", columnDefinition = "answer_kind", nullable = false)
    private AnswerKind answerKind;

    @Column(name = "points", nullable = false)
    private Short points = 1;
}
