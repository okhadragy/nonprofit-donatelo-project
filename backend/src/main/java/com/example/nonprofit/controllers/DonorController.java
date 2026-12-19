package com.example.nonprofit.controllers;

import com.example.nonprofit.access_proxy.AccessPolicy;
import com.example.nonprofit.dto.DonorResponse;
import com.example.nonprofit.repositories.UserRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/donors")
public class DonorController {

    private final UserRepository userRepository;
    private final AccessPolicy policy;

    public DonorController(UserRepository userRepository, AccessPolicy policy) {
        this.userRepository = userRepository;
        this.policy = policy;
    }

    @GetMapping
    public List<DonorResponse> getAll() {
        var me = policy.currentUser();
        return userRepository.findAll().stream()
                .filter(user -> "DONOR".equals(user.getRole()))
                .filter(user -> policy.isAdmin(me) || user.getId().equals(me.getId()))
                .map(user -> new DonorResponse(user.getId(), user.getName()))
                .collect(Collectors.toList());
    }
}
