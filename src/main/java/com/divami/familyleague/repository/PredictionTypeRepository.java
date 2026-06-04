package com.divami.familyleague.repository;

import com.divami.familyleague.domain.PredictionType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PredictionTypeRepository extends JpaRepository<PredictionType, Integer> {

    Optional<PredictionType> findByCodeAndDeletedFalse(String code);
}
