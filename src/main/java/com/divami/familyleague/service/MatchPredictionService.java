package com.divami.familyleague.service;

import com.divami.familyleague.web.dto.MatchPredictionResponse;
import com.divami.familyleague.web.dto.SubmitMatchPredictionRequest;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MatchPredictionService {

    /** Submit or change the current user's prediction for one type on a match (before lock). */
    MatchPredictionResponse submit(Long matchId, SubmitMatchPredictionRequest request);

    /** The current user's own predictions for a match (visible anytime). */
    List<MatchPredictionResponse> myPredictions(Long matchId);

    /** All users' predictions for a match — only after the lock (head-to-head, vision 33). */
    Page<MatchPredictionResponse> allPredictions(Long matchId, Pageable pageable);
}
