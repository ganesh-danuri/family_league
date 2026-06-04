package com.divami.familyleague.web;

import com.divami.familyleague.service.SeasonService;
import com.divami.familyleague.web.dto.PageResponse;
import com.divami.familyleague.web.dto.SeasonResponse;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public read access to seasons. */
@RestController
@RequestMapping("/api/v1")
public class SeasonController {

    private final SeasonService seasonService;

    public SeasonController(SeasonService seasonService) {
        this.seasonService = seasonService;
    }

    @GetMapping("/leagues/{leagueId}/seasons")
    public PageResponse<SeasonResponse> listByLeague(
            @PathVariable UUID leagueId,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return PageResponse.from(seasonService.listByLeague(leagueId, pageable));
    }

    @GetMapping("/seasons/{id}")
    public SeasonResponse get(@PathVariable UUID id) {
        return seasonService.get(id);
    }
}
