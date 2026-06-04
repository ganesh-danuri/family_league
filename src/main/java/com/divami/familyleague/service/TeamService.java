package com.divami.familyleague.service;

import com.divami.familyleague.web.dto.CreateTeamRequest;
import com.divami.familyleague.web.dto.TeamResponse;
import com.divami.familyleague.web.dto.UpdateTeamRequest;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TeamService {

    TeamResponse create(CreateTeamRequest request);

    TeamResponse get(UUID id);

    Page<TeamResponse> list(String search, Pageable pageable);

    TeamResponse update(UUID id, UpdateTeamRequest request);

    void delete(UUID id);
}
