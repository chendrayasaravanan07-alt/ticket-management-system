package com.ticketmanagement.controller;

import com.ticketmanagement.dto.RoleUpdateRequest;
import com.ticketmanagement.dto.UserResponse;
import com.ticketmanagement.service.UserService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{userId}/role")
    public ResponseEntity<UserResponse> updateUserRole(
            @PathVariable Long userId,
            @Valid @RequestBody RoleUpdateRequest request) {

        return ResponseEntity.ok(
                userService.updateUserRole(userId, request));
    }
}