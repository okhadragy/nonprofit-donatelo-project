package com.example.nonprofit.controllers;

import com.example.nonprofit.access_proxy.AccessPolicy;
import com.example.nonprofit.dto.UserPhoneUpdateRequest;
import com.example.nonprofit.dto.UserResponse;
import com.example.nonprofit.models.users.User;
import com.example.nonprofit.repositories.UserRepository;
import com.example.nonprofit.services.PhoneNumberValidator;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

        private final UserRepository userRepository;
        private final AccessPolicy policy;

        public UserController(UserRepository userRepository, AccessPolicy policy) {
                this.userRepository = userRepository;
                this.policy = policy;
        }

        @GetMapping("/me")
        public UserResponse getCurrentUser(Authentication authentication) {
                return userRepository.findByUsername(authentication.getName())
                                .map(UserResponse::fromEntity)
                                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                                                org.springframework.http.HttpStatus.NOT_FOUND,
                                                "Current user not found"));
        }

        @PutMapping("/me")
        public UserResponse updateCurrentUserPhone(
                        Authentication authentication,
                        @RequestBody(required = false) UserPhoneUpdateRequest request) {
                User user = userRepository.findByUsername(authentication.getName())
                                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                                                org.springframework.http.HttpStatus.NOT_FOUND,
                                                "Current user not found"));
                String normalizedPhone = PhoneNumberValidator.normalizeAndValidate(
                                request != null ? request.getPhone() : null);
                user.setPhone(normalizedPhone);
                return UserResponse.fromEntity(userRepository.save(user));
        }

        /**
         * Lists every user in the database (used by the registration attendee
         * drop-down).
         */
        @GetMapping
        public List<UserResponse> getAll() {
                var me = policy.currentUser();
                return userRepository.findAll().stream()
                                .filter(user -> policy.isAdmin(me) || user.getId().equals(me.getId()))
                                .map(UserResponse::fromEntity)
                                .sorted(Comparator.comparing(
                                                (UserResponse u) -> u.getName() == null ? ""
                                                                : u.getName().toLowerCase()))
                                .collect(Collectors.toList());
        }
}
