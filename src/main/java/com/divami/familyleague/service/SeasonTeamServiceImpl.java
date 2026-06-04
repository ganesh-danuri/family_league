package com.divami.familyleague.service;

import com.divami.familyleague.domain.Season;
import com.divami.familyleague.domain.SeasonTeam;
import com.divami.familyleague.domain.Team;
import com.divami.familyleague.domain.type.SeasonStatus;
import com.divami.familyleague.exception.DuplicateResourceException;
import com.divami.familyleague.exception.InvalidStateException;
import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.SeasonRepository;
import com.divami.familyleague.repository.SeasonTeamRepository;
import com.divami.familyleague.repository.TeamRepository;
import com.divami.familyleague.web.dto.AddSeasonTeamRequest;
import com.divami.familyleague.web.dto.SeasonTeamResponse;
import com.divami.familyleague.web.dto.UpdateSeasonTeamRequest;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SeasonTeamServiceImpl implements SeasonTeamService {

    private final SeasonTeamRepository seasonTeamRepository;
    private final SeasonRepository seasonRepository;
    private final TeamRepository teamRepository;
    private final AuditorAware<UUID> auditorAware;

    public SeasonTeamServiceImpl(SeasonTeamRepository seasonTeamRepository, SeasonRepository seasonRepository,
                                 TeamRepository teamRepository, AuditorAware<UUID> auditorAware) {
        this.seasonTeamRepository = seasonTeamRepository;
        this.seasonRepository = seasonRepository;
        this.teamRepository = teamRepository;
        this.auditorAware = auditorAware;
    }

    @Override
    @Transactional
    public SeasonTeamResponse addTeam(UUID seasonId, AddSeasonTeamRequest request) {
        Season season = seasonRepository.findByIdAndDeletedFalse(seasonId)
                .orElseThrow(() -> new ResourceNotFoundException("Season not found: " + seasonId));
        assertMutable(season);
        Team team = teamRepository.findByIdAndDeletedFalse(request.teamId())
                .orElseThrow(() -> new ResourceNotFoundException("Team not found: " + request.teamId()));
        if (seasonTeamRepository.existsBySeason_IdAndTeam_IdAndDeletedFalse(seasonId, request.teamId())) {
            throw new DuplicateResourceException("Team already in season");
        }
        SeasonTeam st = new SeasonTeam();
        st.setSeason(season);
        st.setTeam(team);
        st.setDisplayName(request.displayName());
        return SeasonTeamResponse.from(seasonTeamRepository.save(st));
    }

    @Override
    @Transactional(readOnly = true)
    public SeasonTeamResponse get(UUID id) {
        return SeasonTeamResponse.from(findActive(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SeasonTeamResponse> listBySeason(UUID seasonId, Pageable pageable) {
        return seasonTeamRepository.findBySeason_IdAndDeletedFalse(seasonId, pageable)
                .map(SeasonTeamResponse::from);
    }

    @Override
    @Transactional
    public SeasonTeamResponse updateDisplayName(UUID id, UpdateSeasonTeamRequest request) {
        SeasonTeam st = findActive(id);
        assertMutable(st.getSeason());
        st.setDisplayName(request.displayName());
        return SeasonTeamResponse.from(seasonTeamRepository.save(st));
    }

    @Override
    @Transactional
    public void remove(UUID id) {
        SeasonTeam st = findActive(id);
        assertMutable(st.getSeason());
        st.setDeleted(true);
        st.setDeletedAt(OffsetDateTime.now());
        st.setDeletedBy(auditorAware.getCurrentAuditor().orElse(null));
        seasonTeamRepository.save(st);
    }

    private void assertMutable(Season season) {
        if (season.getStatus() == SeasonStatus.CLOSED) {
            throw new InvalidStateException("A closed season's teams are immutable");
        }
    }

    private SeasonTeam findActive(UUID id) {
        return seasonTeamRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Season team not found: " + id));
    }
}
