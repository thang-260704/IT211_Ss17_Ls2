package com.example.it211_ss17_ls2.controller;

import com.example.it211_ss17_ls2.jwt.JwtTokenProvider;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final JwtTokenProvider tokenProvider;

    private final UserDetailsService userDetailsService;

    public AuthController(
            JwtTokenProvider tokenProvider,
            UserDetailsService userDetailsService
    ) {
        this.tokenProvider = tokenProvider;
        this.userDetailsService = userDetailsService;
    }

    @PostMapping("/login")
    public String login() {
        UserDetails userDetails =
                userDetailsService.loadUserByUsername("user");

        return tokenProvider.generateToken(userDetails);
    }
}