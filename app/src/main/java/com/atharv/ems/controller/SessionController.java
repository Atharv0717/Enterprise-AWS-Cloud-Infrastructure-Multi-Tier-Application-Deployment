package com.atharv.ems.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

@RestController
public class SessionController {
    @GetMapping("/api/session")
    public Map<String, Object> session(Authentication authentication, CsrfToken csrfToken) {
        return Map.of("username", authentication.getName(), "roles", authentication.getAuthorities().stream().map(a -> a.getAuthority()).toList(), "csrfToken", csrfToken.getToken());
    }
}
