package com.questify.security;

import com.questify.model.AppUser;
import com.questify.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CurrentUser {

    private final AppUserRepository appUserRepository;

    /** Equivalent of Django's request.user inside a @login_required view. */
    public AppUser get(Authentication authentication) {
        String username = authentication.getName();
        return appUserRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found: " + username));
    }
}
