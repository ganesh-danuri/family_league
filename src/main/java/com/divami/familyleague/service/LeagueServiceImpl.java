package com.divami.familyleague.service;

import com.divami.familyleague.domain.League;
import com.divami.familyleague.exception.DuplicateResourceException;
import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.LeagueRepository;
import com.divami.familyleague.web.dto.CreateLeagueRequest;
import com.divami.familyleague.web.dto.LeagueResponse;
import com.divami.familyleague.web.dto.UpdateLeagueRequest;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class LeagueServiceImpl implements LeagueService {

    private final LeagueRepository leagueRepository;
    private final AuditorAware<UUID> auditorAware;

    public LeagueServiceImpl(LeagueRepository leagueRepository, AuditorAware<UUID> auditorAware) {
        this.leagueRepository = leagueRepository;
        this.auditorAware = auditorAware;
    }

    @Override
    @Transactional
    public LeagueResponse create(CreateLeagueRequest request) {
        if (leagueRepository.existsByNameAndDeletedFalse(request.name())) {
            throw new DuplicateResourceException("League name already exists: " + request.name());
        }
        League league = new League();
        league.setName(request.name());
        league.setDescription(request.description());
        return LeagueResponse.from(leagueRepository.save(league));
    }

    @Override
    @Transactional(readOnly = true)
    public LeagueResponse get(UUID id) {
        return LeagueResponse.from(findActive(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LeagueResponse> list(String search, Pageable pageable) {
        Page<League> page = StringUtils.hasText(search)
                ? leagueRepository.findByNameContainingAndDeletedFalse(search, pageable)
                : leagueRepository.findByDeletedFalse(pageable);
        return page.map(LeagueResponse::from);
    }

    @Override
    @Transactional
    public LeagueResponse update(UUID id, UpdateLeagueRequest request) {
        League league = findActive(id);
        if (!league.getName().equalsIgnoreCase(request.name())
                && leagueRepository.existsByNameAndDeletedFalse(request.name())) {
            throw new DuplicateResourceException("League name already exists: " + request.name());
        }
        league.setName(request.name());
        league.setDescription(request.description());
        return LeagueResponse.from(leagueRepository.save(league));
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        League league = findActive(id);
        league.setDeleted(true);
        league.setDeletedAt(OffsetDateTime.now());
        league.setDeletedBy(auditorAware.getCurrentAuditor().orElse(null));
        leagueRepository.save(league);
    }

    private League findActive(UUID id) {
        return leagueRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("League not found: " + id));
    }
}
