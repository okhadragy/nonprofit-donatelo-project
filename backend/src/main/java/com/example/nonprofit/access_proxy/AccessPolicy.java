package com.example.nonprofit.access_proxy;

import com.example.nonprofit.models.users.User;
import com.example.nonprofit.repositories.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class AccessPolicy {

    private final UserRepository userRepository;

    public AccessPolicy(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new AccessDeniedException("Please log in first");
        }
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new AccessDeniedException("Unknown user"));
    }

    public boolean isAdmin(User user) {
        return "ADMIN".equalsIgnoreCase(user.getRole());
    }

    public User requireAdmin() {
        User user = currentUser();
        if (!isAdmin(user)) {
            throw new AccessDeniedException("Admins only");
        }
        return user;
    }

    public User requireRole(String... roles) {
        User user = currentUser();
        if (isAdmin(user)) return user;
        for (String role : roles) {
            if (role.equalsIgnoreCase(user.getRole())) return user;
        }
        throw new AccessDeniedException("Your role is not allowed to do this");
    }

    public User requireOwnerOrAdmin(Long ownerId) {
        User user = currentUser();
        if (isAdmin(user) || user.getId().equals(ownerId)) return user;
        throw new AccessDeniedException("You can only use your own records");
    }
}
