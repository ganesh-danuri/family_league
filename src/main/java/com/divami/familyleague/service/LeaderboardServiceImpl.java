package com.divami.familyleague.service;

import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.LeaderboardEntryRepository;
import com.divami.familyleague.repository.SeasonRepository;
import com.divami.familyleague.web.dto.LeaderboardEntryResponse;
import com.divami.familyleague.web.dto.LeaderboardRow;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LeaderboardServiceImpl implements LeaderboardService {

    private final LeaderboardEntryRepository leaderboardEntryRepository;
    private final SeasonRepository seasonRepository;

    public LeaderboardServiceImpl(LeaderboardEntryRepository leaderboardEntryRepository,
                                  SeasonRepository seasonRepository) {
        this.leaderboardEntryRepository = leaderboardEntryRepository;
        this.seasonRepository = seasonRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LeaderboardEntryResponse> getLeaderboard(UUID seasonId, Pageable pageable) {
        if (seasonRepository.findByIdAndDeletedFalse(seasonId).isEmpty()) {
            throw new ResourceNotFoundException("Season not found: " + seasonId);
        }
        Page<LeaderboardRow> page = leaderboardEntryRepository.leaderboard(seasonId, pageable);
        // Rank computed at read (D12): 1-based across the full ordering, dense by row position.
        long base = (long) page.getNumber() * page.getSize();
        List<LeaderboardEntryResponse> ranked = new java.util.ArrayList<>(page.getNumberOfElements());
        List<LeaderboardRow> rows = page.getContent();
        for (int i = 0; i < rows.size(); i++) {
            LeaderboardRow r = rows.get(i);
            ranked.add(new LeaderboardEntryResponse(base + i + 1, r.userId(), r.email(), r.totalPoints()));
        }
        return new PageImpl<>(ranked, pageable, page.getTotalElements());
    }
}
