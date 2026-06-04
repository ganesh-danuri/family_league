package com.divami.familyleague.repository;

import com.divami.familyleague.domain.Venue;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VenueRepository extends JpaRepository<Venue, Long> {

    Optional<Venue> findByIdAndDeletedFalse(Long id);

    Page<Venue> findByDeletedFalse(Pageable pageable);

    Page<Venue> findByNameContainingIgnoreCaseAndDeletedFalse(String name, Pageable pageable);
}
