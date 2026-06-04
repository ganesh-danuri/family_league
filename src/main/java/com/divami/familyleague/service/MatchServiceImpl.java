package com.divami.familyleague.service;

import com.divami.familyleague.domain.Match;
import com.divami.familyleague.domain.Season;
import com.divami.familyleague.domain.SeasonTeam;
import com.divami.familyleague.domain.Venue;
import com.divami.familyleague.domain.type.MatchStatus;
import com.divami.familyleague.domain.type.SeasonStatus;
import com.divami.familyleague.exception.InvalidStateException;
import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.MatchRepository;
import com.divami.familyleague.repository.SeasonRepository;
import com.divami.familyleague.repository.SeasonTeamRepository;
import com.divami.familyleague.repository.VenueRepository;
import com.divami.familyleague.web.dto.CreateMatchRequest;
import com.divami.familyleague.web.dto.MatchResponse;
import com.divami.familyleague.web.dto.RescheduleMatchRequest;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MatchServiceImpl implements MatchService {

    private final MatchRepository matchRepository;
    private final SeasonRepository seasonRepository;
    private final SeasonTeamRepository seasonTeamRepository;
    private final VenueRepository venueRepository;
    private final AuditorAware<UUID> auditorAware;
    private final long matchLockHours;

    public MatchServiceImpl(MatchRepository matchRepository, SeasonRepository seasonRepository,
                            SeasonTeamRepository seasonTeamRepository, VenueRepository venueRepository,
                            AuditorAware<UUID> auditorAware,
                            @Value("${prediction.match-lock-hours:1}") long matchLockHours) {
        this.matchRepository = matchRepository;
        this.seasonRepository = seasonRepository;
        this.seasonTeamRepository = seasonTeamRepository;
        this.venueRepository = venueRepository;
        this.auditorAware = auditorAware;
        this.matchLockHours = matchLockHours;
    }

    @Override
    @Transactional
    public MatchResponse create(UUID seasonId, CreateMatchRequest request) {
        Season season = seasonRepository.findByIdAndDeletedFalse(seasonId)
                .orElseThrow(() -> new ResourceNotFoundException("Season not found: " + seasonId));
        if (season.getStatus() != SeasonStatus.DRAFT) {
            throw new InvalidStateException("Matches can only be added while the season is in DRAFT");
        }
        if (request.homeSeasonTeamId().equals(request.awaySeasonTeamId())) {
            throw new InvalidStateException("A match needs two distinct teams");
        }
        SeasonTeam home = loadSeasonTeamInSeason(request.homeSeasonTeamId(), seasonId);
        SeasonTeam away = loadSeasonTeamInSeason(request.awaySeasonTeamId(), seasonId);
        Venue venue = venueRepository.findByIdAndDeletedFalse(request.venueId())
                .orElseThrow(() -> new ResourceNotFoundException("Venue not found: " + request.venueId()));

        Match match = new Match();
        match.setSeason(season);
        match.setHomeSeasonTeam(home);
        match.setAwaySeasonTeam(away);
        match.setVenue(venue);
        match.setStartTime(request.startTime());
        match.setStage(request.stage());
        match.setStatus(MatchStatus.SCHEDULED);
        match.setPredictionLockAt(request.startTime().minusHours(matchLockHours));
        return MatchResponse.from(matchRepository.save(match));
    }

    @Override
    @Transactional(readOnly = true)
    public MatchResponse get(Long id) {
        return MatchResponse.from(findActive(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MatchResponse> listBySeason(UUID seasonId, Pageable pageable) {
        return matchRepository.findBySeason_IdAndDeletedFalse(seasonId, pageable).map(MatchResponse::from);
    }

    @Override
    @Transactional
    public MatchResponse reschedule(Long id, RescheduleMatchRequest request) {
        Match match = findActive(id);
        if (match.getSeason().getStatus() == SeasonStatus.CLOSED) {
            throw new InvalidStateException("A closed season's matches are immutable");
        }
        Venue venue = venueRepository.findByIdAndDeletedFalse(request.venueId())
                .orElseThrow(() -> new ResourceNotFoundException("Venue not found: " + request.venueId()));
        // D10: a lock, once triggered, never reopens. Only recompute it if not yet locked.
        if (match.getPredictionLockAt().isAfter(OffsetDateTime.now())) {
            match.setPredictionLockAt(request.startTime().minusHours(matchLockHours));
        }
        match.setStartTime(request.startTime());
        match.setVenue(venue);
        return MatchResponse.from(matchRepository.save(match));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Match match = findActive(id);
        if (match.getSeason().getStatus() != SeasonStatus.DRAFT) {
            throw new InvalidStateException("Matches can only be removed while the season is in DRAFT");
        }
        match.setDeleted(true);
        match.setDeletedAt(OffsetDateTime.now());
        match.setDeletedBy(auditorAware.getCurrentAuditor().orElse(null));
        matchRepository.save(match);
    }

    private SeasonTeam loadSeasonTeamInSeason(UUID seasonTeamId, UUID seasonId) {
        SeasonTeam st = seasonTeamRepository.findByIdAndDeletedFalse(seasonTeamId)
                .orElseThrow(() -> new ResourceNotFoundException("Season team not found: " + seasonTeamId));
        if (!st.getSeason().getId().equals(seasonId)) {
            throw new InvalidStateException("Season team " + seasonTeamId + " does not belong to season " + seasonId);
        }
        return st;
    }

    private Match findActive(Long id) {
        return matchRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Match not found: " + id));
    }
}
