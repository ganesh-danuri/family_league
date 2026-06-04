package com.divami.familyleague.service;

import com.divami.familyleague.domain.type.SeasonStatus;
import com.divami.familyleague.web.dto.CreateSeasonRequest;
import com.divami.familyleague.web.dto.SeasonResponse;
import com.divami.familyleague.web.dto.UpdateSeasonRequest;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface SeasonService {

    SeasonResponse create(UUID leagueId, CreateSeasonRequest request);

    SeasonResponse get(UUID id);

    Page<SeasonResponse> listByLeague(UUID leagueId, Pageable pageable);

    SeasonResponse update(UUID id, UpdateSeasonRequest request);

    SeasonResponse changeStatus(UUID id, SeasonStatus target);

    void delete(UUID id);
}
