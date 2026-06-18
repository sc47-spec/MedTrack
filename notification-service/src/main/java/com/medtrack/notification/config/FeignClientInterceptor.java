package com.medtrack.notification.config;

import com.medtrack.notification.client.AuthClient;
import com.medtrack.notification.dto.JwtResponse;
import com.medtrack.notification.dto.LoginRequest;
import com.medtrack.notification.security.JwtUtil;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import java.util.Date;

@Configuration
@Slf4j
public class FeignClientInterceptor implements RequestInterceptor {

    @Value("${notification.inventory-client.username:superadmin}")
    private String username;

    @Value("${notification.inventory-client.password:superadmin123}")
    private String password;

    private final AuthClient authClient;
    private final JwtUtil jwtUtil;

    private String cachedToken = null;

    // Use @Lazy to prevent circular dependency since AuthClient is a Feign client that triggers RequestInterceptor initialization
    public FeignClientInterceptor(@Lazy AuthClient authClient, JwtUtil jwtUtil) {
        this.authClient = authClient;
        this.jwtUtil = jwtUtil;
    }

    @Override
    public void apply(RequestTemplate template) {
        // Avoid intercepting the login request itself
        if (template.url().contains("/api/auth/login")) {
            return;
        }

        String token = getOrRefreshToken();
        if (token != null) {
            template.header("Authorization", "Bearer " + token);
        }
    }

    private synchronized String getOrRefreshToken() {
        if (cachedToken == null || isTokenExpiringSoon(cachedToken)) {
            try {
                log.info("Requesting fresh JWT for scheduled task via AuthClient...");
                JwtResponse response = authClient.login(new LoginRequest(username, password));
                cachedToken = response.getToken();
                log.info("JWT successfully acquired and cached.");
            } catch (Exception e) {
                log.error("Failed to authenticate Feign client to Inventory Service: {}", e.getMessage());
            }
        }
        return cachedToken;
    }

    private boolean isTokenExpiringSoon(String token) {
        try {
            Date expiration = jwtUtil.extractClaim(token, io.jsonwebtoken.Claims::getExpiration);
            // If expiring in less than 60 seconds, refresh it
            return expiration.before(new Date(System.currentTimeMillis() + 60000));
        } catch (Exception e) {
            return true;
        }
    }
}
