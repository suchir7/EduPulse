package com.edupulse.auth.config;

import com.edupulse.auth.dto.AuthResponse;
import com.edupulse.auth.model.Role;
import com.edupulse.auth.model.User;
import com.edupulse.auth.repository.UserRepository;
import com.edupulse.security.JwtUtil;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

/** Creates the platform JWT after a successful GitHub login. */
@Component
public class GitHubOAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;
    private final long expirationMs;

    public GitHubOAuth2SuccessHandler(UserRepository userRepository, JwtUtil jwtUtil, ObjectMapper objectMapper,
                                      @Value("${jwt.expiration-ms}") long expirationMs) {
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
        this.objectMapper = objectMapper;
        this.expirationMs = expirationMs;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        OAuth2AuthenticationToken oauth = (OAuth2AuthenticationToken) authentication;
        OAuth2User principal = oauth.getPrincipal();
        String provider = oauth.getAuthorizedClientRegistrationId();
        Object idValue = principal.getAttribute("id");
        String providerId = String.valueOf(idValue);

        User user = userRepository.findByAuthProviderAndProviderId(provider, providerId)
                .orElseThrow(() -> new IllegalStateException("GitHub user was not provisioned"));

        List<String> roles = user.getRoles().stream().map(Role::name).collect(Collectors.toList());
        String token = jwtUtil.generateToken(user.getUsername(), roles);

        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(),
                new AuthResponse(token, user.getUsername(), roles, expirationMs));
    }
}
