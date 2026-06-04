package com.divami.familyleague.service;

import com.divami.familyleague.web.dto.CreateMatchRequest;
import com.divami.familyleague.web.dto.MatchResponse;
import com.divami.familyleague.web.dto.RescheduleMatchRequest;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MatchService {

    MatchResponse create(UUID seasonId, CreateMatchRequest request);

    MatchResponse get(Long id);

    Page<MatchResponse> listBySeason(UUID seasonId, Pageable pageable);

    MatchResponse reschedule(Long id, RescheduleMatchRequest request);

    void delete(Long id);
}
