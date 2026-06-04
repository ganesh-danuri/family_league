package com.divami.familyleague.web;

import com.divami.familyleague.service.ScoringService;
import com.divami.familyleague.web.dto.MatchResultResponse;
import com.divami.familyleague.web.dto.SeasonStandingResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Public reads of published results and final standings. */
@RestController
public class ScoringController {

    private final ScoringService scoringService;

    public ScoringController(ScoringService scoringService) {
        this.scoringService = scoringService;
    }

    @GetMapping("/api/v1/matches/{matchId}/results")
    public List<MatchResultResponse> matchResults(@PathVariable Long matchId) {
        return scoringService.getMatchResults(matchId);
    }

    @GetMapping("/api/v1/seasons/{seasonId}/standings")
    public List<SeasonStandingResponse> standings(@PathVariable UUID seasonId) {
        return scoringService.getStandings(seasonId);
    }
}
