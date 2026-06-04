package com.divami.familyleague.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.divami.familyleague.security.SecurityConfig;
import com.divami.familyleague.service.LeagueService;
import com.divami.familyleague.web.dto.LeagueResponse;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Web slice: authorization on an admin route — enforced by both URL rule and @PreAuthorize. */
@WebMvcTest(AdminLeagueController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = "jwt.secret=test-secret-that-is-at-least-32-bytes-long-xx")
class SecurityRoutesTest {

    @Autowired MockMvc mvc;
    @MockitoBean LeagueService leagueService;

    private static final String BODY = """
            {"name":"Premier League","description":"top flight"}""";

    @Test
    void adminRoute_noAuth_returns401() throws Exception {
        mvc.perform(post("/api/v1/admin/leagues")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminRoute_userRole_returns403() throws Exception {
        mvc.perform(post("/api/v1/admin/leagues")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminRoute_adminRole_passesSecurity() throws Exception {
        when(leagueService.create(any()))
                .thenReturn(new LeagueResponse(UUID.randomUUID(), "Premier League", "top flight",
                        OffsetDateTime.parse("2026-01-01T00:00:00Z")));

        mvc.perform(post("/api/v1/admin/leagues")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated());
    }
}
