package com.edupulse.auth.service;

import com.edupulse.auth.model.Role;
import com.edupulse.auth.model.User;
import com.edupulse.auth.repository.UserRepository;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * Maps a GitHub account to an EduPulse user. GitHub's immutable numeric id is
 * used as the provider key; the GitHub login is used only as the display/user name.
 */
@Service
public class GitHubOAuth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    private final DefaultOAuth2UserService delegate = new DefaultOAuth2UserService();
    private final UserRepository userRepository;

    public GitHubOAuth2UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest request) throws OAuth2AuthenticationException {
        OAuth2User githubUser = delegate.loadUser(request);

        String provider = request.getClientRegistration().getRegistrationId();
        Object idValue = githubUser.getAttribute("id");
        String providerId = idValue == null ? null : String.valueOf(idValue);
        String login = githubUser.getAttribute("login");

        if (providerId == null || login == null || login.isBlank()) {
            throw new OAuth2AuthenticationException(
                    new org.springframework.security.oauth2.core.OAuth2Error("invalid_user_info"),
                    "GitHub did not return the required user id/login");
        }

        User user = userRepository.findByAuthProviderAndProviderId(provider, providerId)
                .orElseGet(User::new);

        user.setUsername(login);
        user.setFullName(valueOrDefault(githubUser.getAttribute("name"), login));
        user.setEmail(githubUser.getAttribute("email"));
        user.setAuthProvider(provider);
        user.setProviderId(providerId);
        if (user.getRoles() == null || user.getRoles().isEmpty()) {
            user.setRoles(Set.of(Role.STUDENT));
        }
        // Password is intentionally null for OAuth-only accounts.
        userRepository.save(user);

        return githubUser;
    }

    private String valueOrDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
