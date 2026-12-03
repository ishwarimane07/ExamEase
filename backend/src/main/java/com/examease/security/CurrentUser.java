package com.examease.security;

import com.examease.entity.User;
import com.examease.exception.ApiException;
import com.examease.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Small helper that returns the logged-in student.
 * Every service uses this so one student can never read another student's data.
 */
@Component
public class CurrentUser {

    private final UserRepository userRepository;

    public CurrentUser(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null || !auth.isAuthenticated()) {
            throw ApiException.unauthorized("Please log in to continue");
        }
        return userRepository.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> ApiException.unauthorized("Session expired, please log in again"));
    }

    public Long id() {
        return get().getId();
    }
}
