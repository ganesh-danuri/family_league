package com.divami.familyleague.service;

import com.divami.familyleague.web.dto.MatchResultResponse;
import com.divami.familyleague.web.dto.PublishMatchResultsRequest;
import com.divami.familyleague.web.dto.PublishStandingsRequest;
import com.divami.familyleague.web.dto.SeasonStandingResponse;
import java.util.List;
import java.util.UUID;

/** Admin result publishing + system-only scoring (D8, D12). Points never come from the API (vision 125). */
public interface ScoringService {

    List<MatchResultResponse> publishMatchResults(Long matchId, PublishMatchResultsRequest request);

    List<MatchResultResponse> getMatchResults(Long matchId);

    List<SeasonStandingResponse> publishStandings(UUID seasonId, PublishStandingsRequest request);

    List<SeasonStandingResponse> getStandings(UUID seasonId);
}
