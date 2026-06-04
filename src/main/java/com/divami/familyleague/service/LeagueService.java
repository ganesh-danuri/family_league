package com.divami.familyleague.service;

import com.divami.familyleague.web.dto.CreateLeagueRequest;
import com.divami.familyleague.web.dto.LeagueResponse;
import com.divami.familyleague.web.dto.UpdateLeagueRequest;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** League management (interface-driven, vision line 148). */
public interface LeagueService {

    LeagueResponse create(CreateLeagueRequest request);

    LeagueResponse get(UUID id);

    Page<LeagueResponse> list(String search, Pageable pageable);

    LeagueResponse update(UUID id, UpdateLeagueRequest request);

    void delete(UUID id);
}
