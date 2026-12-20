package com.example.nonprofit.controllers;

import com.example.nonprofit.access_proxy.AccessPolicy;
import com.example.nonprofit.services.ResourceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ResourceControllerSecurityTest {

    private ResourceService service;
    private AccessPolicy policy;
    private ResourceController controller;

    @BeforeEach
    void setUp() {
        service = mock(ResourceService.class);
        policy = mock(AccessPolicy.class);
        controller = new ResourceController(service, policy);
        when(policy.requireAdmin()).thenThrow(new AccessDeniedException("Admins only"));
    }

    @Test
    void restockRequiresAdmin() {
        ResourceController.CommandRequest body = new ResourceController.CommandRequest(null, null, 5, null);
        assertThrows(AccessDeniedException.class, () -> controller.restock(1L, body));
        verify(policy).requireAdmin();
        verifyNoInteractions(service);
    }

    @Test
    void restockLowStockRequiresAdmin() {
        ResourceController.CommandRequest body = new ResourceController.CommandRequest(null, null, 5, 5);
        assertThrows(AccessDeniedException.class, () -> controller.restockLowStock(body));
        verify(policy).requireAdmin();
        verifyNoInteractions(service);
    }

    @Test
    void undoLastCommandRequiresAdmin() {
        assertThrows(AccessDeniedException.class, () -> controller.undoLastCommand());
        verify(policy).requireAdmin();
        verifyNoInteractions(service);
    }

    @Test
    void getCommandHistoryRequiresAdmin() {
        assertThrows(AccessDeniedException.class, () -> controller.getCommandHistory());
        verify(policy).requireAdmin();
        verifyNoInteractions(service);
    }
}
