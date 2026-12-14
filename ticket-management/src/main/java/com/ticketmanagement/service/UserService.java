package com.ticketmanagement.service;

import com.ticketmanagement.dto.LoginRequest;
import com.ticketmanagement.dto.RegisterRequest;
import com.ticketmanagement.dto.RoleUpdateRequest;
import com.ticketmanagement.dto.UserResponse;
import com.ticketmanagement.entity.User;
import com.ticketmanagement.repository.UserRepository;
import com.ticketmanagement.enums.Role;
import com.ticketmanagement.service.JwtService;
import com.ticketmanagement.dto.AuthResponse;

import org.springframework.stereotype.Service;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Service
public class UserService {

    private final UserRepository userRepository;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final JwtService jwtService;

    public UserService(UserRepository userRepository, JwtService jwtService) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
    }

    public UserResponse registerUser(RegisterRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalStateException("Email is already registered");
        }

        User user = new User();

        user.setName(request.getName());
        user.setEmail(request.getEmail());

        // Store the encrypted password, not the original password
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        // Public registration always creates a normal USER
        user.setRole(Role.USER);

        User savedUser = userRepository.save(user);

        // Never send the password back in the API response
        return new UserResponse(
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail(),
                savedUser.getRole());
    }

    public AuthResponse loginUser(LoginRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalStateException("Invalid email or password"));

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword())) {

            throw new IllegalStateException("Invalid email or password");
        }

        String token = jwtService.generateToken(user.getEmail());

        UserResponse userResponse = new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole());

        return new AuthResponse(token, userResponse);
    }

    public UserResponse getCurrentUser(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("User not found"));

        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole());
    }

    public UserResponse updateUserRole(Long userId, RoleUpdateRequest request) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException("User not found"));

        user.setRole(request.getRole());

        User updatedUser = userRepository.save(user);

        return new UserResponse(
                updatedUser.getId(),
                updatedUser.getName(),
                updatedUser.getEmail(),
                updatedUser.getRole());
    }
}
