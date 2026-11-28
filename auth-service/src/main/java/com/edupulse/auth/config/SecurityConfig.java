package com.edupulse.auth.config;

import com.edupulse.auth.service.GitHubOAuth2UserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    private final GitHubOAuth2UserService gitHubOAuth2UserService;
    private final GitHubOAuth2SuccessHandler gitHubOAuth2SuccessHandler;

    public SecurityConfig(GitHubOAuth2UserService gitHubOAuth2UserService,
                          GitHubOAuth2SuccessHandler gitHubOAuth2SuccessHandler) {
        this.gitHubOAuth2UserService = gitHubOAuth2UserService;
        this.gitHubOAuth2SuccessHandler = gitHubOAuth2SuccessHandler;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                // OAuth2 login needs a short-lived HTTP session during the GitHub handshake.
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/auth/**", "/oauth2/**", "/login/**", "/actuator/**").permitAll()
                        .anyRequest().permitAll())
                .oauth2Login(oauth -> oauth
                        .userInfoEndpoint(userInfo -> userInfo
                                .userService(gitHubOAuth2UserService))
                        .successHandler(gitHubOAuth2SuccessHandler));
        return http.build();
    }
}
