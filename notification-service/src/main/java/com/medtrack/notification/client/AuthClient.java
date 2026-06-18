package com.medtrack.notification.client;

import com.medtrack.notification.dto.JwtResponse;
import com.medtrack.notification.dto.LoginRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "auth-client", url = "${notification.inventory-service.url:http://localhost:8081}")
public interface AuthClient {
    @PostMapping("/api/auth/login")
    JwtResponse login(@RequestBody LoginRequest request);
}
