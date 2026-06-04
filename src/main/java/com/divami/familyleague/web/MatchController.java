package com.divami.familyleague.web;

import com.divami.familyleague.service.MatchService;
import com.divami.familyleague.web.dto.MatchResponse;
import com.divami.familyleague.web.dto.PageResponse;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public read access to matches. */
@RestController
@RequestMapping("/api/v1")
public class MatchController {

    private final MatchService matchService;

    public MatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    @GetMapping("/seasons/{seasonId}/matches")
    public PageResponse<MatchResponse> listBySeason(
            @PathVariable UUID seasonId,
            @PageableDefault(size = 30, sort = "startTime") Pageable pageable) {
        return PageResponse.from(matchService.listBySeason(seasonId, pageable));
    }

    @GetMapping("/matches/{id}")
    public MatchResponse get(@PathVariable Long id) {
        return matchService.get(id);
    }
}
