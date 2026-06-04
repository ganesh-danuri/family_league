package com.divami.familyleague.web;

import com.divami.familyleague.service.LeagueService;
import com.divami.familyleague.web.dto.CreateLeagueRequest;
import com.divami.familyleague.web.dto.LeagueResponse;
import com.divami.familyleague.web.dto.UpdateLeagueRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Admin-only league management. Gated both by URL (/admin/**) and method security. */
@RestController
@RequestMapping("/api/v1/admin/leagues")
@PreAuthorize("hasRole('ADMIN')")
public class AdminLeagueController {

    private final LeagueService leagueService;

    public AdminLeagueController(LeagueService leagueService) {
        this.leagueService = leagueService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LeagueResponse create(@Valid @RequestBody CreateLeagueRequest request) {
        return leagueService.create(request);
    }

    @PutMapping("/{id}")
    public LeagueResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateLeagueRequest request) {
        return leagueService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        leagueService.delete(id);
    }
}
