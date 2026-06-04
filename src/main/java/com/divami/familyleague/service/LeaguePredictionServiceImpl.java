package com.divami.familyleague.service;

import com.divami.familyleague.domain.LeaguePrediction;
import com.divami.familyleague.domain.LeaguePredictionPosition;
import com.divami.familyleague.domain.Season;
import com.divami.familyleague.domain.SeasonTeam;
import com.divami.familyleague.exception.InvalidStateException;
import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.LeaguePredictionPositionRepository;
import com.divami.familyleague.repository.LeaguePredictionRepository;
import com.divami.familyleague.repository.SeasonRepository;
import com.divami.familyleague.repository.SeasonTeamRepository;
import com.divami.familyleague.repository.UserRepository;
import com.divami.familyleague.web.dto.LeaguePredictionResponse;
import com.divami.familyleague.web.dto.SubmitLeaguePredictionRequest;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LeaguePredictionServiceImpl implements LeaguePredictionService {

    private final LeaguePredictionRepository predictionRepository;
    private final LeaguePredictionPositionRepository positionRepository;
    private final SeasonRepository seasonRepository;
    private final SeasonTeamRepository seasonTeamRepository;
    private final UserRepository userRepository;
    private final AuditorAware<UUID> auditorAware;

    public LeaguePredictionServiceImpl(LeaguePredictionRepository predictionRepository,
                                       LeaguePredictionPositionRepository positionRepository,
                                       SeasonRepository seasonRepository,
                                       SeasonTeamRepository seasonTeamRepository,
                                       UserRepository userRepository, AuditorAware<UUID> auditorAware) {
        this.predictionRepository = predictionRepository;
        this.positionRepository = positionRepository;
        this.seasonRepository = seasonRepository;
        this.seasonTeamRepository = seasonTeamRepository;
        this.userRepository = userRepository;
        this.auditorAware = auditorAware;
    }

    @Override
    @Transactional
    public LeaguePredictionResponse submit(UUID seasonId, SubmitLeaguePredictionRequest request) {
        UUID userId = currentUserId();
        Season season = seasonRepository.findByIdAndDeletedFalse(seasonId)
                .orElseThrow(() -> new ResourceNotFoundException("Season not found: " + seasonId));
        assertWindowOpen(season);

        List<UUID> ranked = request.rankedSeasonTeamIds();
        validateRankingIsCompletePermutation(seasonId, ranked);

        LeaguePrediction header = predictionRepository.findBySeason_IdAndUser_IdAndDeletedFalse(seasonId, userId)
                .orElse(null);
        if (header == null) {
            header = new LeaguePrediction();
            header.setSeason(season);
            header.setUser(userRepository.getReferenceById(userId));
            header = predictionRepository.save(header);
        } else {
            // replace: soft-delete current positions, then flush so the partial-unique
            // (league_prediction_id, position) frees up before the new inserts.
            List<LeaguePredictionPosition> existing =
                    positionRepository.findByLeaguePrediction_IdAndDeletedFalseOrderByPositionAsc(header.getId());
            existing.forEach(p -> p.setDeleted(true));
            positionRepository.saveAll(existing);
            positionRepository.flush();
        }

        List<LeaguePredictionPosition> fresh = new ArrayList<>();
        for (int i = 0; i < ranked.size(); i++) {
            LeaguePredictionPosition p = new LeaguePredictionPosition();
            p.setLeaguePrediction(header);
            p.setPosition((short) (i + 1));
            p.setSeasonTeam(seasonTeamRepository.getReferenceById(ranked.get(i)));
            fresh.add(p);
        }
        positionRepository.saveAll(fresh);
        return LeaguePredictionResponse.of(header, fresh);
    }

    @Override
    @Transactional(readOnly = true)
    public LeaguePredictionResponse myPrediction(UUID seasonId) {
        LeaguePrediction header = predictionRepository
                .findBySeason_IdAndUser_IdAndDeletedFalse(seasonId, currentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("No league prediction for this season"));
        return LeaguePredictionResponse.of(header, orderedPositions(header.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LeaguePredictionResponse> allPredictions(UUID seasonId, Pageable pageable) {
        Season season = seasonRepository.findByIdAndDeletedFalse(seasonId)
                .orElseThrow(() -> new ResourceNotFoundException("Season not found: " + seasonId));
        if (season.getLeaguePredictionLockAt() == null
                || season.getLeaguePredictionLockAt().isAfter(OffsetDateTime.now())) {
            throw new InvalidStateException("League predictions are hidden until the window closes");
        }
        return predictionRepository.findBySeason_IdAndDeletedFalse(seasonId, pageable)
                .map(h -> LeaguePredictionResponse.of(h, orderedPositions(h.getId())));
    }

    private void assertWindowOpen(Season season) {
        OffsetDateTime lockAt = season.getLeaguePredictionLockAt();
        if (lockAt == null) {
            throw new InvalidStateException("League predictions are not open yet");
        }
        if (!lockAt.isAfter(OffsetDateTime.now())) {
            throw new InvalidStateException("League prediction window is closed");
        }
    }

    private void validateRankingIsCompletePermutation(UUID seasonId, List<UUID> ranked) {
        Set<UUID> rankedSet = new HashSet<>(ranked);
        if (rankedSet.size() != ranked.size()) {
            throw new InvalidStateException("Ranking contains a duplicate team");
        }
        Set<UUID> seasonTeamIds = seasonTeamRepository.findBySeason_IdAndDeletedFalse(seasonId).stream()
                .map(SeasonTeam::getId).collect(Collectors.toSet());
        if (!rankedSet.equals(seasonTeamIds)) {
            throw new InvalidStateException("Ranking must include every season team exactly once");
        }
    }

    private List<LeaguePredictionPosition> orderedPositions(UUID headerId) {
        return positionRepository.findByLeaguePrediction_IdAndDeletedFalseOrderByPositionAsc(headerId);
    }

    private UUID currentUserId() {
        return auditorAware.getCurrentAuditor()
                .orElseThrow(() -> new IllegalStateException("No authenticated user"));
    }
}
