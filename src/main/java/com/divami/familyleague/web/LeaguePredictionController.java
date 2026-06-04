package com.divami.familyleague.web;

import com.divami.familyleague.service.LeaguePredictionService;
import com.divami.familyleague.web.dto.LeaguePredictionResponse;
import com.divami.familyleague.web.dto.PageResponse;
import com.divami.familyleague.web.dto.SubmitLeaguePredictionRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Authenticated league (leaderboard) prediction endpoints. */
@RestController
@RequestMapping("/api/v1/seasons/{seasonId}/league-prediction")
public class LeaguePredictionController {

    private final LeaguePredictionService leaguePredictionService;

    public LeaguePredictionController(LeaguePredictionService leaguePredictionService) {
        this.leaguePredictionService = leaguePredictionService;
    }

    @PostMapping
    public LeaguePredictionResponse submit(@PathVariable UUID seasonId,
                                           @Valid @RequestBody SubmitLeaguePredictionRequest request) {
        return leaguePredictionService.submit(seasonId, request);
    }

    @GetMapping("/me")
    public LeaguePredictionResponse myPrediction(@PathVariable UUID seasonId) {
        return leaguePredictionService.myPrediction(seasonId);
    }

    @GetMapping("/all")
    public PageResponse<LeaguePredictionResponse> all(
            @PathVariable UUID seasonId,
            @PageableDefault(size = 50) Pageable pageable) {
        return PageResponse.from(leaguePredictionService.allPredictions(seasonId, pageable));
    }
}
