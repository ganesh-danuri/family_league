package com.divami.familyleague.service;

import com.divami.familyleague.domain.Venue;
import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.VenueRepository;
import com.divami.familyleague.web.dto.CreateVenueRequest;
import com.divami.familyleague.web.dto.UpdateVenueRequest;
import com.divami.familyleague.web.dto.VenueResponse;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class VenueServiceImpl implements VenueService {

    private final VenueRepository venueRepository;
    private final AuditorAware<UUID> auditorAware;

    public VenueServiceImpl(VenueRepository venueRepository, AuditorAware<UUID> auditorAware) {
        this.venueRepository = venueRepository;
        this.auditorAware = auditorAware;
    }

    @Override
    @Transactional
    public VenueResponse create(CreateVenueRequest request) {
        Venue venue = new Venue();
        apply(venue, request.name(), request.city(), request.country(), request.timezone(), request.capacity());
        return VenueResponse.from(venueRepository.save(venue));
    }

    @Override
    @Transactional(readOnly = true)
    public VenueResponse get(Long id) {
        return VenueResponse.from(findActive(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<VenueResponse> list(String search, Pageable pageable) {
        Page<Venue> page = StringUtils.hasText(search)
                ? venueRepository.findByNameContainingIgnoreCaseAndDeletedFalse(search, pageable)
                : venueRepository.findByDeletedFalse(pageable);
        return page.map(VenueResponse::from);
    }

    @Override
    @Transactional
    public VenueResponse update(Long id, UpdateVenueRequest request) {
        Venue venue = findActive(id);
        apply(venue, request.name(), request.city(), request.country(), request.timezone(), request.capacity());
        return VenueResponse.from(venueRepository.save(venue));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Venue venue = findActive(id);
        venue.setDeleted(true);
        venue.setDeletedAt(OffsetDateTime.now());
        venue.setDeletedBy(auditorAware.getCurrentAuditor().orElse(null));
        venueRepository.save(venue);
    }

    private void apply(Venue v, String name, String city, String country, String timezone, Integer capacity) {
        v.setName(name);
        v.setCity(city);
        v.setCountry(country.toUpperCase());
        v.setTimezone(timezone);
        v.setCapacity(capacity);
    }

    private Venue findActive(Long id) {
        return venueRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Venue not found: " + id));
    }
}
