package com.divami.familyleague.web;

import com.divami.familyleague.service.TeamService;
import com.divami.familyleague.web.dto.PageResponse;
import com.divami.familyleague.web.dto.TeamResponse;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Public read access to teams. */
@RestController
@RequestMapping("/api/v1/teams")
public class TeamController {

    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    @GetMapping
    public PageResponse<TeamResponse> list(
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "canonicalName") Pageable pageable) {
        return PageResponse.from(teamService.list(search, pageable));
    }

    @GetMapping("/{id}")
    public TeamResponse get(@PathVariable UUID id) {
        return teamService.get(id);
    }
}
