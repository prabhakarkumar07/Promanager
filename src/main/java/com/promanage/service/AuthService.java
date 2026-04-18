package com.promanage.service;

import com.promanage.dto.request.LoginRequest;
import com.promanage.dto.request.GithubOAuthRequest;
import com.promanage.dto.request.RefreshTokenRequest;
import com.promanage.dto.request.RegisterRequest;
import com.promanage.dto.response.AuthResponse;
import com.promanage.dto.response.OAuthUrlResponse;
import com.promanage.dto.response.TokenRefreshResponse;
import java.util.UUID;

public interface AuthService {
    AuthResponse register(RegisterRequest req);
    AuthResponse login(LoginRequest req);
    OAuthUrlResponse githubAuthorizeUrl(String tenantSlug, String redirectUri, String state);
    AuthResponse githubLogin(GithubOAuthRequest req);
    TokenRefreshResponse refresh(RefreshTokenRequest req);
    void logout(String refreshToken);
    void logoutAll(UUID userId);
}
