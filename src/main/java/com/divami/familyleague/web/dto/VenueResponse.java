package com.divami.familyleague.web.dto;

import com.divami.familyleague.domain.Venue;

public record VenueResponse(
        Long id, String name, String city, String country, String timezone, Integer capacity) {

    public static VenueResponse from(Venue v) {
        return new VenueResponse(v.getId(), v.getName(), v.getCity(), v.getCountry(),
                v.getTimezone(), v.getCapacity());
    }
}
