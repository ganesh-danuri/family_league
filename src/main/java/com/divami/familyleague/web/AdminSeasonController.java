package com.divami.familyleague.web;

import com.divami.familyleague.service.SeasonService;
import com.divami.familyleague.web.dto.CreateSeasonRequest;
import com.divami.familyleague.web.dto.SeasonResponse;
import com.divami.familyleague.web.dto.SeasonStatusRequest;
import com.divami.familyleague.web.dto.UpdateSeasonRequest;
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

/** Admin-only season management. */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSeasonController {

    private final SeasonService seasonService;

    public AdminSeasonController(SeasonService seasonService) {
        this.seasonService = seasonService;
    }

    @PostMapping("/leagues/{leagueId}/seasons")
    @ResponseStatus(HttpStatus.CREATED)
    public SeasonResponse create(@PathVariable UUID leagueId, @Valid @RequestBody CreateSeasonRequest request) {
        return seasonService.create(leagueId, request);
    }

    @PutMapping("/seasons/{id}")
    public SeasonResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateSeasonRequest request) {
        return seasonService.update(id, request);
    }

    @PostMapping("/seasons/{id}/status")
    public SeasonResponse changeStatus(@PathVariable UUID id, @Valid @RequestBody SeasonStatusRequest request) {
        return seasonService.changeStatus(id, request.status());
    }

    @DeleteMapping("/seasons/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        seasonService.delete(id);
    }
}
