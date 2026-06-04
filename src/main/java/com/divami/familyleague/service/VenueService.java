package com.divami.familyleague.service;

import com.divami.familyleague.web.dto.CreateVenueRequest;
import com.divami.familyleague.web.dto.UpdateVenueRequest;
import com.divami.familyleague.web.dto.VenueResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface VenueService {

    VenueResponse create(CreateVenueRequest request);

    VenueResponse get(Long id);

    Page<VenueResponse> list(String search, Pageable pageable);

    VenueResponse update(Long id, UpdateVenueRequest request);

    void delete(Long id);
}
