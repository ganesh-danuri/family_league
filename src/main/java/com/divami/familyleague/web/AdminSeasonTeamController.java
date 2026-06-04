package com.divami.familyleague.web;

import com.divami.familyleague.service.SeasonTeamService;
import com.divami.familyleague.web.dto.AddSeasonTeamRequest;
import com.divami.familyleague.web.dto.SeasonTeamResponse;
import com.divami.familyleague.web.dto.UpdateSeasonTeamRequest;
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

/** Admin-only management of which teams participate in a season. */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSeasonTeamController {

    private final SeasonTeamService seasonTeamService;

    public AdminSeasonTeamController(SeasonTeamService seasonTeamService) {
        this.seasonTeamService = seasonTeamService;
    }

    @PostMapping("/seasons/{seasonId}/teams")
    @ResponseStatus(HttpStatus.CREATED)
    public SeasonTeamResponse add(@PathVariable UUID seasonId, @Valid @RequestBody AddSeasonTeamRequest request) {
        return seasonTeamService.addTeam(seasonId, request);
    }

    @PutMapping("/season-teams/{id}")
    public SeasonTeamResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateSeasonTeamRequest request) {
        return seasonTeamService.updateDisplayName(id, request);
    }

    @DeleteMapping("/season-teams/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable UUID id) {
        seasonTeamService.remove(id);
    }
}
