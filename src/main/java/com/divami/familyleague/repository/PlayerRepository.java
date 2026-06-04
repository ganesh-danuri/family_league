package com.divami.familyleague.repository;

import com.divami.familyleague.domain.Player;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlayerRepository extends JpaRepository<Player, UUID> {

    Optional<Player> findByIdAndDeletedFalse(UUID id);
}
