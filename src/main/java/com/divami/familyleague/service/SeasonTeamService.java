package com.divami.familyleague.service;

import com.divami.familyleague.web.dto.AddSeasonTeamRequest;
import com.divami.familyleague.web.dto.SeasonTeamResponse;
import com.divami.familyleague.web.dto.UpdateSeasonTeamRequest;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface SeasonTeamService {

    SeasonTeamResponse addTeam(UUID seasonId, AddSeasonTeamRequest request);

    SeasonTeamResponse get(UUID id);

    Page<SeasonTeamResponse> listBySeason(UUID seasonId, Pageable pageable);

    SeasonTeamResponse updateDisplayName(UUID id, UpdateSeasonTeamRequest request);

    void remove(UUID id);
}
