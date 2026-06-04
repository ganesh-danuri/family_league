package com.divami.familyleague.web;

import com.divami.familyleague.service.MatchService;
import com.divami.familyleague.web.dto.CreateMatchRequest;
import com.divami.familyleague.web.dto.MatchResponse;
import com.divami.familyleague.web.dto.RescheduleMatchRequest;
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

/** Admin-only match management. Create/remove only during DRAFT; reschedule (time/venue) until CLOSED. */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminMatchController {

    private final MatchService matchService;

    public AdminMatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    @PostMapping("/seasons/{seasonId}/matches")
    @ResponseStatus(HttpStatus.CREATED)
    public MatchResponse create(@PathVariable UUID seasonId, @Valid @RequestBody CreateMatchRequest request) {
        return matchService.create(seasonId, request);
    }

    @PutMapping("/matches/{id}/reschedule")
    public MatchResponse reschedule(@PathVariable Long id, @Valid @RequestBody RescheduleMatchRequest request) {
        return matchService.reschedule(id, request);
    }

    @DeleteMapping("/matches/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        matchService.delete(id);
    }
}
