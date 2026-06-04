package com.divami.familyleague.service;

import com.divami.familyleague.web.dto.LeaderboardEntryResponse;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface LeaderboardService {

    Page<LeaderboardEntryResponse> getLeaderboard(UUID seasonId, Pageable pageable);
}
