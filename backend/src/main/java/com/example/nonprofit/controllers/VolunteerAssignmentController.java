package com.example.nonprofit.controllers;

import com.example.nonprofit.access_proxy.AccessPolicy;
import com.example.nonprofit.dto.VolunteerAssignmentRequest;
import com.example.nonprofit.dto.VolunteerAssignmentResponse;
import com.example.nonprofit.models.VolunteerManagement.Qualification;
import com.example.nonprofit.models.VolunteerManagement.Role;
import com.example.nonprofit.services.VolunteerAssignmentService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/volunteer-assignments")
public class VolunteerAssignmentController {
    private final AccessPolicy policy;

    private final VolunteerAssignmentService volunteerAssignmentService;

    public VolunteerAssignmentController(VolunteerAssignmentService volunteerAssignmentService, AccessPolicy policy) {
        this.policy = policy;
        this.volunteerAssignmentService = volunteerAssignmentService;
    }

    @GetMapping("/event/{eventId}")
    public List<VolunteerAssignmentResponse> getAssignmentsByEvent(@PathVariable Long eventId) {
        policy.requireAdmin();
        return volunteerAssignmentService.getAssignmentsByEvent(eventId);
    }

    @GetMapping("/event/{eventId}/roles")
    public List<Role> getRolesForEvent(@PathVariable Long eventId) {
        policy.requireAdmin();
        return volunteerAssignmentService.getRolesForEvent(eventId);
    }

    @GetMapping("/event/{eventId}/qualifications")
    public List<Qualification> getQualificationsForEvent(@PathVariable Long eventId) {
        policy.requireAdmin();
        return volunteerAssignmentService.getQualificationsForEvent(eventId);
    }

    @GetMapping("/volunteer/{volunteerId}")
    public List<VolunteerAssignmentResponse> getAssignmentsByVolunteer(@PathVariable Long volunteerId) {
        policy.requireOwnerOrAdmin(volunteerId);
        return volunteerAssignmentService.getAssignmentsByVolunteer(volunteerId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VolunteerAssignmentResponse create(@RequestBody VolunteerAssignmentRequest request) {
        policy.requireAdmin();
        return volunteerAssignmentService.createAssignment(request);
    }

    @PutMapping("/{id}")
    public VolunteerAssignmentResponse update(
            @PathVariable Long id,
            @RequestBody VolunteerAssignmentRequest request) {
        policy.requireAdmin();
        return volunteerAssignmentService.updateAssignment(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        policy.requireAdmin();
        volunteerAssignmentService.deleteAssignment(id);
    }
}

