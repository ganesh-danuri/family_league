package com.divami.familyleague.web;

import com.divami.familyleague.service.MatchPredictionService;
import com.divami.familyleague.web.dto.MatchPredictionResponse;
import com.divami.familyleague.web.dto.PageResponse;
import com.divami.familyleague.web.dto.SubmitMatchPredictionRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Authenticated match-prediction endpoints (security requires auth for /matches/&#42;/predictions/**). */
@RestController
@RequestMapping("/api/v1/matches/{matchId}/predictions")
public class MatchPredictionController {

    private final MatchPredictionService predictionService;

    public MatchPredictionController(MatchPredictionService predictionService) {
        this.predictionService = predictionService;
    }

    @PostMapping
    public MatchPredictionResponse submit(@PathVariable Long matchId,
                                          @Valid @RequestBody SubmitMatchPredictionRequest request) {
        return predictionService.submit(matchId, request);
    }

    @GetMapping("/me")
    public List<MatchPredictionResponse> myPredictions(@PathVariable Long matchId) {
        return predictionService.myPredictions(matchId);
    }

    @GetMapping
    public PageResponse<MatchPredictionResponse> all(
            @PathVariable Long matchId,
            @PageableDefault(size = 50) Pageable pageable) {
        return PageResponse.from(predictionService.allPredictions(matchId, pageable));
    }
}
