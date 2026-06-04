package com.divami.familyleague.web;

import com.divami.familyleague.service.LeagueService;
import com.divami.familyleague.web.dto.LeagueResponse;
import com.divami.familyleague.web.dto.PageResponse;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Public read access to leagues (paginated, searchable, sortable — vision 147). */
@RestController
@RequestMapping("/api/v1/leagues")
public class LeagueController {

    private final LeagueService leagueService;

    public LeagueController(LeagueService leagueService) {
        this.leagueService = leagueService;
    }

    @GetMapping
    public PageResponse<LeagueResponse> list(
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return PageResponse.from(leagueService.list(search, pageable));
    }

    @GetMapping("/{id}")
    public LeagueResponse get(@PathVariable UUID id) {
        return leagueService.get(id);
    }
}
