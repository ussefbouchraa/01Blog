package com._Blog.app.auth.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.Optional;

import com._Blog.app.auth.dto.AuthResponse;
import com._Blog.app.auth.dto.ChangePasswordRequest;
import com._Blog.app.auth.dto.LoginRequest;
import com._Blog.app.auth.dto.RegisterRequest;
import com._Blog.app.exception.BlogExceptions.BadRequestException;
import com._Blog.app.exception.BlogExceptions.ResourceAlreadyExistsException;
import com._Blog.app.exception.BlogExceptions.ResourceNotFoundException;
import com._Blog.app.exception.BlogExceptions.UnauthorizedException;
import com._Blog.app.security.JwtUtil;
import com._Blog.app.security.SecurityContext;
import com._Blog.app.user.entity.User;
import com._Blog.app.user.repository.UserRepository;

@Service
public class AuthService {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final SecurityContext securityContext;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil,
            SecurityContext securityContext) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.securityContext = securityContext;
    }

    // Handles user registration logic
    public String registerUser(RegisterRequest request) {
        // 1. Check if username or email already exists
        if (userRepository.findByUsername(request.getUsername()).isPresent()) {
            throw new ResourceAlreadyExistsException("Username is already taken.");
        }
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new ResourceAlreadyExistsException("Email is already taken.");
        }

        // 2. Create the new User entity
        User newUser = new User();
        newUser.setUsername(request.getUsername());
        newUser.setEmail(request.getEmail());
        newUser.setRole("USER"); // Default role
        newUser.setCreatedAt(LocalDateTime.now());

        // 3. Hash the password BEFORE saving it!
        String hashed = passwordEncoder.encode(request.getPassword());
        newUser.setPasswordHash(hashed);

        // 4. Save to the database
        userRepository.save(newUser);

        return "User registered successfully!";
    }

    // Handles user login logic
    public AuthResponse loginUser(LoginRequest request) {
        // 1. Find user by username, falling back to email
        Optional<User> optionalUser = userRepository.findByUsername(request.getUsername());
        if (optionalUser.isEmpty()) {
            optionalUser = userRepository.findByEmail(request.getUsername());
        }

        if (optionalUser.isEmpty()) {
            throw new UnauthorizedException("Invalid username or password.");
        }

        User user = optionalUser.get();

        // 2. Check if the typed password matches the hashed password in the DB
        boolean passwordsMatch = passwordEncoder.matches(request.getPassword(), user.getPasswordHash());

        if (!passwordsMatch) {
            throw new UnauthorizedException("Invalid username or password.");
        }

        // 3. Generate the real JWT Token!
        String token = jwtUtil.generateToken(user);

        // 4. Return it neatly in a JSON object
        return new AuthResponse(token);
    }

    // Changes the authenticated user's password after verifying the current one.
    @Transactional
    public String changePassword(ChangePasswordRequest request) {
        Long currentUserId = securityContext.getId();
        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + currentUserId));

        String currentPassword = request.getCurrentPassword();
        String newPassword = request.getNewPassword();
        String confirmNewPassword = request.getConfirmNewPassword();

        if (currentPassword == null || currentPassword.isBlank()) {
            throw new BadRequestException("Current password is required.");
        }
        if (newPassword == null || newPassword.isBlank()) {
            throw new BadRequestException("New password is required.");
        }
        if (newPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new BadRequestException("New password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        if (confirmNewPassword == null || !newPassword.equals(confirmNewPassword)) {
            throw new BadRequestException("New passwords do not match.");
        }
        if (newPassword.equals(currentPassword)) {
            throw new BadRequestException("New password must be different from your current password.");
        }
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        return "Password changed successfully!";
    }
}
