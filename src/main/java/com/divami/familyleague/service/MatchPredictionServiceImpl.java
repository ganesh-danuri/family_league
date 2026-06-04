package com.divami.familyleague.service;

import com.divami.familyleague.domain.Match;
import com.divami.familyleague.domain.MatchPrediction;
import com.divami.familyleague.domain.Player;
import com.divami.familyleague.domain.PredictionType;
import com.divami.familyleague.domain.type.AnswerKind;
import com.divami.familyleague.domain.type.PredictedOutcome;
import com.divami.familyleague.exception.InvalidStateException;
import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.MatchPredictionRepository;
import com.divami.familyleague.repository.MatchRepository;
import com.divami.familyleague.repository.PlayerRepository;
import com.divami.familyleague.repository.PredictionTypeRepository;
import com.divami.familyleague.repository.UserRepository;
import com.divami.familyleague.web.dto.MatchPredictionResponse;
import com.divami.familyleague.web.dto.SubmitMatchPredictionRequest;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MatchPredictionServiceImpl implements MatchPredictionService {

    private static final String WINNER_CODE = "WINNER";

    private final MatchPredictionRepository predictionRepository;
    private final MatchRepository matchRepository;
    private final PredictionTypeRepository predictionTypeRepository;
    private final PlayerRepository playerRepository;
    private final UserRepository userRepository;
    private final AuditorAware<UUID> auditorAware;

    public MatchPredictionServiceImpl(MatchPredictionRepository predictionRepository,
                                      MatchRepository matchRepository,
                                      PredictionTypeRepository predictionTypeRepository,
                                      PlayerRepository playerRepository, UserRepository userRepository,
                                      AuditorAware<UUID> auditorAware) {
        this.predictionRepository = predictionRepository;
        this.matchRepository = matchRepository;
        this.predictionTypeRepository = predictionTypeRepository;
        this.playerRepository = playerRepository;
        this.userRepository = userRepository;
        this.auditorAware = auditorAware;
    }

    @Override
    @Transactional
    public MatchPredictionResponse submit(Long matchId, SubmitMatchPredictionRequest request) {
        UUID userId = currentUserId();
        Match match = matchRepository.findByIdAndDeletedFalse(matchId)
                .orElseThrow(() -> new ResourceNotFoundException("Match not found: " + matchId));
        if (!match.getPredictionLockAt().isAfter(OffsetDateTime.now())) {
            throw new InvalidStateException("Match prediction window is closed");
        }
        PredictionType type = predictionTypeRepository.findByCodeAndDeletedFalse(request.predictionTypeCode())
                .orElseThrow(() -> new ResourceNotFoundException("Unknown prediction type: " + request.predictionTypeCode()));

        Player player = validateAndResolve(type, request);

        MatchPrediction prediction = predictionRepository
                .findByMatch_IdAndUser_IdAndPredictionType_IdAndDeletedFalse(matchId, userId, type.getId())
                .orElseGet(() -> {
                    MatchPrediction p = new MatchPrediction();
                    p.setSeason(match.getSeason());
                    p.setMatch(match);
                    p.setUser(userRepository.getReferenceById(userId));
                    p.setPredictionType(type);
                    return p;
                });
        if (type.getAnswerKind() == AnswerKind.TEAM_SLOT) {
            prediction.setPredictedOutcome(request.outcome());
            prediction.setAnswerPlayer(null);
        } else {
            prediction.setAnswerPlayer(player);
            prediction.setPredictedOutcome(null);
        }
        return MatchPredictionResponse.from(predictionRepository.save(prediction));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MatchPredictionResponse> myPredictions(Long matchId) {
        return predictionRepository.findByMatch_IdAndUser_IdAndDeletedFalse(matchId, currentUserId())
                .stream().map(MatchPredictionResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MatchPredictionResponse> allPredictions(Long matchId, Pageable pageable) {
        Match match = matchRepository.findByIdAndDeletedFalse(matchId)
                .orElseThrow(() -> new ResourceNotFoundException("Match not found: " + matchId));
        if (match.getPredictionLockAt().isAfter(OffsetDateTime.now())) {
            throw new InvalidStateException("Predictions are hidden until the prediction window closes");
        }
        return predictionRepository.findByMatch_IdAndDeletedFalse(matchId, pageable)
                .map(MatchPredictionResponse::from);
    }

    /** Validates the answer against the type's answer_kind and returns the resolved player (if any). */
    private Player validateAndResolve(PredictionType type, SubmitMatchPredictionRequest request) {
        if (type.getAnswerKind() == AnswerKind.TEAM_SLOT) {
            if (request.outcome() == null || request.playerId() != null) {
                throw new InvalidStateException("This prediction expects an outcome (HOME/AWAY/DRAW)");
            }
            if (request.outcome() == PredictedOutcome.DRAW && !WINNER_CODE.equals(type.getCode())) {
                throw new InvalidStateException("Only the match winner may be predicted as a DRAW");
            }
            return null;
        }
        if (request.playerId() == null || request.outcome() != null) {
            throw new InvalidStateException("This prediction expects a playerId");
        }
        return playerRepository.findByIdAndDeletedFalse(request.playerId())
                .orElseThrow(() -> new ResourceNotFoundException("Player not found: " + request.playerId()));
    }

    private UUID currentUserId() {
        return auditorAware.getCurrentAuditor()
                .orElseThrow(() -> new IllegalStateException("No authenticated user"));
    }
}
