package com.divami.familyleague.service;

import com.divami.familyleague.web.dto.AuthResponse;
import com.divami.familyleague.web.dto.LoginRequest;
import com.divami.familyleague.web.dto.RegisterRequest;

/** Registration and credential-based login (interface-driven, vision line 148). */
public interface AuthService {

    void register(RegisterRequest request);

    AuthResponse login(LoginRequest request);
}
