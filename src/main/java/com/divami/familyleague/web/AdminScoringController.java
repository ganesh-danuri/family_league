package com.divami.familyleague.web;

import com.divami.familyleague.service.ScoringService;
import com.divami.familyleague.web.dto.MatchResultResponse;
import com.divami.familyleague.web.dto.PublishMatchResultsRequest;
import com.divami.familyleague.web.dto.PublishStandingsRequest;
import com.divami.familyleague.web.dto.SeasonStandingResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Admin result publishing. Publishing triggers system-only scoring + leaderboard recompute (D8, D12). */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminScoringController {

    private final ScoringService scoringService;

    public AdminScoringController(ScoringService scoringService) {
        this.scoringService = scoringService;
    }

    @PostMapping("/matches/{matchId}/results")
    public List<MatchResultResponse> publishMatchResults(@PathVariable Long matchId,
                                                         @Valid @RequestBody PublishMatchResultsRequest request) {
        return scoringService.publishMatchResults(matchId, request);
    }

    @PostMapping("/seasons/{seasonId}/standings")
    public List<SeasonStandingResponse> publishStandings(@PathVariable UUID seasonId,
                                                         @Valid @RequestBody PublishStandingsRequest request) {
        return scoringService.publishStandings(seasonId, request);
    }
}
