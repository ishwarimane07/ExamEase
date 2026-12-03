package com.examease.service;

import com.examease.dto.AuthDtos.*;
import com.examease.entity.StudentPreferences;
import com.examease.entity.User;
import com.examease.exception.ApiException;
import com.examease.repository.StudentPreferencesRepository;
import com.examease.repository.UserRepository;
import com.examease.security.CurrentUser;
import com.examease.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final StudentPreferencesRepository preferencesRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final CurrentUser currentUser;

    public AuthService(UserRepository userRepository,
                       StudentPreferencesRepository preferencesRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService,
                       CurrentUser currentUser) {
        this.userRepository = userRepository;
        this.preferencesRepository = preferencesRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.currentUser = currentUser;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("An account with this email already exists");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password())); // BCrypt
        user.setPhone(request.phone());
        user.setCollege(request.college());
        user.setCourse(request.course());
        user = userRepository.save(user);

        // Every student gets default study preferences immediately.
        StudentPreferences preferences = new StudentPreferences();
        preferences.setUser(user);
        preferencesRepository.save(preferences);

        String token = jwtService.generateToken(user.getEmail());
        return new AuthResponse(token, "Bearer", toUserResponse(user));
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        // AuthenticationManager uses CustomUserDetailsService + BCrypt.
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password()));

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));

        String token = jwtService.generateToken(user.getEmail());
        return new AuthResponse(token, "Bearer", toUserResponse(user));
    }

    public UserResponse me() {
        return toUserResponse(currentUser.get());
    }

    public UserResponse updateProfile(UpdateProfileRequest request) {
        User user = currentUser.get();
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone());
        user.setCollege(request.college());
        user.setCourse(request.course());
        user = userRepository.save(user);
        return toUserResponse(user);
    }

    public void changePassword(ChangePasswordRequest request) {
        User user = currentUser.get();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw ApiException.badRequest("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw ApiException.badRequest("New password must be different from the current password");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    public UserResponse toUserResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getCollege(),
                user.getCourse(),
                user.getCreatedAt()
        );
    }
}
