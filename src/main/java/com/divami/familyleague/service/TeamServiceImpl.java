package com.divami.familyleague.service;

import com.divami.familyleague.domain.Team;
import com.divami.familyleague.exception.DuplicateResourceException;
import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.TeamRepository;
import com.divami.familyleague.web.dto.CreateTeamRequest;
import com.divami.familyleague.web.dto.TeamResponse;
import com.divami.familyleague.web.dto.UpdateTeamRequest;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class TeamServiceImpl implements TeamService {

    private final TeamRepository teamRepository;
    private final AuditorAware<UUID> auditorAware;

    public TeamServiceImpl(TeamRepository teamRepository, AuditorAware<UUID> auditorAware) {
        this.teamRepository = teamRepository;
        this.auditorAware = auditorAware;
    }

    @Override
    @Transactional
    public TeamResponse create(CreateTeamRequest request) {
        if (teamRepository.existsByCanonicalNameAndDeletedFalse(request.canonicalName())) {
            throw new DuplicateResourceException("Team already exists: " + request.canonicalName());
        }
        Team team = new Team();
        team.setCanonicalName(request.canonicalName());
        team.setExternalRef(request.externalRef());
        return TeamResponse.from(teamRepository.save(team));
    }

    @Override
    @Transactional(readOnly = true)
    public TeamResponse get(UUID id) {
        return TeamResponse.from(findActive(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TeamResponse> list(String search, Pageable pageable) {
        Page<Team> page = StringUtils.hasText(search)
                ? teamRepository.findByCanonicalNameContainingAndDeletedFalse(search, pageable)
                : teamRepository.findByDeletedFalse(pageable);
        return page.map(TeamResponse::from);
    }

    @Override
    @Transactional
    public TeamResponse update(UUID id, UpdateTeamRequest request) {
        Team team = findActive(id);
        if (!team.getCanonicalName().equalsIgnoreCase(request.canonicalName())
                && teamRepository.existsByCanonicalNameAndDeletedFalse(request.canonicalName())) {
            throw new DuplicateResourceException("Team already exists: " + request.canonicalName());
        }
        team.setCanonicalName(request.canonicalName());
        team.setExternalRef(request.externalRef());
        return TeamResponse.from(teamRepository.save(team));
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        Team team = findActive(id);
        team.setDeleted(true);
        team.setDeletedAt(OffsetDateTime.now());
        team.setDeletedBy(auditorAware.getCurrentAuditor().orElse(null));
        teamRepository.save(team);
    }

    private Team findActive(UUID id) {
        return teamRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found: " + id));
    }
}
