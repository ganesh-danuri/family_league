package com.divami.familyleague.web;

import com.divami.familyleague.service.LeaderboardService;
import com.divami.familyleague.web.dto.LeaderboardEntryResponse;
import com.divami.familyleague.web.dto.PageResponse;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public leaderboard read. Ordered by total_points DESC; rank computed at read (D12). */
@RestController
@RequestMapping("/api/v1/seasons/{seasonId}/leaderboard")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    public LeaderboardController(LeaderboardService leaderboardService) {
        this.leaderboardService = leaderboardService;
    }

    @GetMapping
    public PageResponse<LeaderboardEntryResponse> leaderboard(
            @PathVariable UUID seasonId,
            @PageableDefault(size = 50) Pageable pageable) {
        return PageResponse.from(leaderboardService.getLeaderboard(seasonId, pageable));
    }
}
