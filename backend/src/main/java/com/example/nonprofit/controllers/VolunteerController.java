package com.example.nonprofit.controllers;

import com.example.nonprofit.access_proxy.AccessPolicy;
import com.example.nonprofit.dto.VolunteerRequest;
import com.example.nonprofit.dto.VolunteerResponse;
import com.example.nonprofit.models.VolunteerManagement.Qualification;
import com.example.nonprofit.models.VolunteerManagement.Role;
import com.example.nonprofit.services.VolunteerService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/volunteers")
public class VolunteerController {
    private final AccessPolicy policy;

    private final VolunteerService volunteerService;

    public VolunteerController(VolunteerService volunteerService, AccessPolicy policy) {
        this.policy = policy;
        this.volunteerService = volunteerService;
    }

    @GetMapping
    public List<VolunteerResponse> getAll(
            @RequestParam(required = false) List<Long> roleIds,
            @RequestParam(required = false) List<Long> qualificationIds) {
        policy.requireAdmin();
        if ((roleIds != null && !roleIds.isEmpty()) || (qualificationIds != null && !qualificationIds.isEmpty())) {
            return volunteerService.filterVolunteers(roleIds, qualificationIds);
        }
        return volunteerService.getAllVolunteers();
    }

    @GetMapping("/roles")
    public List<Role> getAllRoles() {
        policy.requireRole("VOLUNTEER");
        return volunteerService.getAllRoles();
    }

    @PostMapping("/roles")
    @ResponseStatus(HttpStatus.CREATED)
    public Role createRole(@RequestBody Role role) {
        policy.requireAdmin();
        return volunteerService.createRole(role);
    }

    @GetMapping("/qualifications")
    public List<Qualification> getAllQualifications() {
        policy.requireRole("VOLUNTEER");
        return volunteerService.getAllQualifications();
    }

    @PostMapping("/qualifications")
    @ResponseStatus(HttpStatus.CREATED)
    public Qualification createQualification(@RequestBody Qualification qualification) {
        policy.requireAdmin();
        return volunteerService.createQualification(qualification);
    }

    @GetMapping("/role/{roleId}")
    public List<VolunteerResponse> getByRole(@PathVariable Long roleId) {
        policy.requireAdmin();
        return volunteerService.filterByRoles(List.of(roleId));
    }

    @GetMapping("/qualification/{qualificationId}")
    public List<VolunteerResponse> getByQualification(@PathVariable Long qualificationId) {
        policy.requireAdmin();
        return volunteerService.filterByQualifications(List.of(qualificationId));
    }

    @GetMapping("/{id}")
    public VolunteerResponse getById(@PathVariable Long id) {
        policy.requireOwnerOrAdmin(id);
        return volunteerService.getVolunteerById(id);
    }

    @PutMapping("/{id}")
    public VolunteerResponse update(
            @PathVariable Long id,
            @RequestBody VolunteerRequest request) {
        policy.requireAdmin();
        return volunteerService.update(id, request);
    }

    @PutMapping("/{id}/qualifications")
    public VolunteerResponse assignQualifications(
            @PathVariable Long id,
            @RequestBody List<Long> qualificationIds) {
        policy.requireOwnerOrAdmin(id);
        return volunteerService.assignQualifications(id, qualificationIds);
    }

    @PutMapping("/{id}/roles")
    public VolunteerResponse assignRoles(
            @PathVariable Long id,
            @RequestBody List<Long> roleIds) {
        policy.requireOwnerOrAdmin(id);
        return volunteerService.assignRoles(id, roleIds);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        policy.requireAdmin();
        volunteerService.deleteVolunteer(id);
    }
}

