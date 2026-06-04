package com.divami.familyleague.web;

import com.divami.familyleague.service.SeasonTeamService;
import com.divami.familyleague.web.dto.PageResponse;
import com.divami.familyleague.web.dto.SeasonTeamResponse;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public read access to season participants. */
@RestController
@RequestMapping("/api/v1")
public class SeasonTeamController {

    private final SeasonTeamService seasonTeamService;

    public SeasonTeamController(SeasonTeamService seasonTeamService) {
        this.seasonTeamService = seasonTeamService;
    }

    @GetMapping("/seasons/{seasonId}/teams")
    public PageResponse<SeasonTeamResponse> listBySeason(
            @PathVariable UUID seasonId,
            @PageableDefault(size = 30, sort = "displayName") Pageable pageable) {
        return PageResponse.from(seasonTeamService.listBySeason(seasonId, pageable));
    }

    @GetMapping("/season-teams/{id}")
    public SeasonTeamResponse get(@PathVariable UUID id) {
        return seasonTeamService.get(id);
    }
}
