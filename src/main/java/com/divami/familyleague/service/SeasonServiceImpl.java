package com.divami.familyleague.service;

import com.divami.familyleague.domain.League;
import com.divami.familyleague.domain.Season;
import com.divami.familyleague.domain.type.SeasonStatus;
import com.divami.familyleague.exception.DuplicateResourceException;
import com.divami.familyleague.exception.InvalidStateException;
import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.LeagueRepository;
import com.divami.familyleague.repository.MatchRepository;
import com.divami.familyleague.repository.SeasonRepository;
import com.divami.familyleague.web.dto.CreateSeasonRequest;
import com.divami.familyleague.web.dto.SeasonResponse;
import com.divami.familyleague.web.dto.UpdateSeasonRequest;
import java.time.OffsetDateTime;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SeasonServiceImpl implements SeasonService {

    /** Legal forward-only lifecycle: DRAFT -> OPEN -> LOCKED -> CLOSED (D10; no skips/reversals). */
    private static final Map<SeasonStatus, Set<SeasonStatus>> ALLOWED = Map.of(
            SeasonStatus.DRAFT, EnumSet.of(SeasonStatus.OPEN),
            SeasonStatus.OPEN, EnumSet.of(SeasonStatus.LOCKED),
            SeasonStatus.LOCKED, EnumSet.of(SeasonStatus.CLOSED),
            SeasonStatus.CLOSED, EnumSet.noneOf(SeasonStatus.class));

    private final SeasonRepository seasonRepository;
    private final LeagueRepository leagueRepository;
    private final MatchRepository matchRepository;
    private final AuditorAware<UUID> auditorAware;
    private final long leagueLockHours;

    public SeasonServiceImpl(SeasonRepository seasonRepository, LeagueRepository leagueRepository,
                             MatchRepository matchRepository, AuditorAware<UUID> auditorAware,
                             @Value("${prediction.league-lock-hours:4}") long leagueLockHours) {
        this.seasonRepository = seasonRepository;
        this.leagueRepository = leagueRepository;
        this.matchRepository = matchRepository;
        this.auditorAware = auditorAware;
        this.leagueLockHours = leagueLockHours;
    }

    @Override
    @Transactional
    public SeasonResponse create(UUID leagueId, CreateSeasonRequest request) {
        League league = leagueRepository.findByIdAndDeletedFalse(leagueId)
                .orElseThrow(() -> new ResourceNotFoundException("League not found: " + leagueId));
        if (seasonRepository.existsByLeague_IdAndNameAndDeletedFalse(leagueId, request.name())) {
            throw new DuplicateResourceException("Season already exists in league: " + request.name());
        }
        Season season = new Season();
        season.setLeague(league);
        season.setName(request.name());
        season.setStatus(SeasonStatus.DRAFT);
        return SeasonResponse.from(seasonRepository.save(season));
    }

    @Override
    @Transactional(readOnly = true)
    public SeasonResponse get(UUID id) {
        return SeasonResponse.from(findActive(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SeasonResponse> listByLeague(UUID leagueId, Pageable pageable) {
        return seasonRepository.findByLeague_IdAndDeletedFalse(leagueId, pageable).map(SeasonResponse::from);
    }

    @Override
    @Transactional
    public SeasonResponse update(UUID id, UpdateSeasonRequest request) {
        Season season = findActive(id);
        if (season.getStatus() == SeasonStatus.CLOSED) {
            throw new InvalidStateException("A closed season is immutable");
        }
        season.setName(request.name());
        return SeasonResponse.from(seasonRepository.save(season));
    }

    @Override
    @Transactional
    public SeasonResponse changeStatus(UUID id, SeasonStatus target) {
        Season season = findActive(id);
        SeasonStatus current = season.getStatus();
        if (!ALLOWED.getOrDefault(current, Set.of()).contains(target)) {
            throw new InvalidStateException("Illegal transition " + current + " -> " + target);
        }
        if (target == SeasonStatus.OPEN) {
            // Opening requires a loaded schedule; the league lock is 4h before the first match (vision 23).
            OffsetDateTime earliestStart = matchRepository.findEarliestStartBySeason(season.getId());
            if (earliestStart == null) {
                throw new InvalidStateException("Cannot open a season with no match schedule");
            }
            season.setLeaguePredictionLockAt(earliestStart.minusHours(leagueLockHours));
        }
        season.setStatus(target);
        return SeasonResponse.from(seasonRepository.save(season));
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        Season season = findActive(id);
        season.setDeleted(true);
        season.setDeletedAt(OffsetDateTime.now());
        season.setDeletedBy(auditorAware.getCurrentAuditor().orElse(null));
        seasonRepository.save(season);
    }

    private Season findActive(UUID id) {
        return seasonRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Season not found: " + id));
    }
}
