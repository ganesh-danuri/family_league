package com.divami.familyleague.service;

import com.divami.familyleague.web.dto.LeaguePredictionResponse;
import com.divami.familyleague.web.dto.SubmitLeaguePredictionRequest;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface LeaguePredictionService {

    /** Submit or replace the current user's full leaderboard prediction for a season (before lock). */
    LeaguePredictionResponse submit(UUID seasonId, SubmitLeaguePredictionRequest request);

    /** The current user's own league prediction (visible anytime). */
    LeaguePredictionResponse myPrediction(UUID seasonId);

    /** All users' league predictions — only after the league lock (head-to-head, vision 33). */
    Page<LeaguePredictionResponse> allPredictions(UUID seasonId, Pageable pageable);
}
