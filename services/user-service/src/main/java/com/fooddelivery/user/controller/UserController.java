package com.fooddelivery.user.controller;

import com.fooddelivery.user.dto.request.CreateAddressRequest;
import com.fooddelivery.user.dto.request.UpdateProfileRequest;
import com.fooddelivery.user.dto.response.ApiResponse;
import com.fooddelivery.user.dto.response.UserResponse;
import com.fooddelivery.user.model.Address;
import com.fooddelivery.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getProfile(
            @RequestHeader("X-User-Id") UUID userId) {
        UserResponse response = userService.getUserById(userId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PutMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> updateProfile(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestBody UpdateProfileRequest request) {
        UserResponse response = userService.updateProfile(userId, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/me/addresses")
    public ResponseEntity<ApiResponse<List<Address>>> getAddresses(
            @RequestHeader("X-User-Id") UUID userId) {
        List<Address> addresses = userService.getAddresses(userId);
        return ResponseEntity.ok(ApiResponse.success(addresses));
    }

    @PostMapping("/me/addresses")
    public ResponseEntity<ApiResponse<Address>> createAddress(
            @RequestHeader("X-User-Id") UUID userId,
            @Valid @RequestBody CreateAddressRequest request) {
        Address address = userService.createAddress(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(address));
    }
}
