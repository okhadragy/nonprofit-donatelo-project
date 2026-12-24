package com.example.nonprofit.access_proxy;

import com.example.nonprofit.dto.DonationRequest;
import com.example.nonprofit.dto.DonationResponse;
import com.example.nonprofit.models.users.Admin;
import com.example.nonprofit.models.users.Donor;
import com.example.nonprofit.models.users.User;
import com.example.nonprofit.models.users.Volunteer;
import com.example.nonprofit.services.DonationService;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DonationServiceProxyTest {

    static class FakeDonationService extends DonationService {
        boolean permanentDeleteCalled = false;
        DonationRequest lastCreateRequest;

        FakeDonationService() { super(null, null, null, null, null, null); }

        @Override public void permanentlyDelete(Long id) { permanentDeleteCalled = true; }

        @Override public DonationResponse create(DonationRequest request) {
            lastCreateRequest = request;
            return null;
        }
    }

    static AccessPolicy loggedInAs(User user) {
        return new AccessPolicy(null) {
            @Override public User currentUser() { return user; }
        };
    }

    static DonationServiceProxy proxyFor(FakeDonationService real, User user) {
        AccessPolicy policy = loggedInAs(user);
        return new DonationServiceProxy(
                new AdminDonationHandler(real),
                new UserDonationHandler(real, policy),
                policy);
    }

    static User withId(User user, long id) throws Exception {
        Field field = User.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(user, id);
        return user;
    }

    @Test
    void donorCannotPermanentlyDelete() throws Exception {
        FakeDonationService real = new FakeDonationService();
        User donor = withId(new Donor("Dina", "d@x.com", "dina", "pw"), 7L);
        DonationServiceProxy proxy = proxyFor(real, donor);

        assertThrows(AccessDeniedException.class, () -> proxy.permanentlyDelete(1L));
        assertFalse(real.permanentDeleteCalled);    }

    @Test
    void adminCanPermanentlyDelete() throws Exception {
        FakeDonationService real = new FakeDonationService();
        User admin = withId(new Admin("Ali", "a@x.com", "ali", "pw"), 1L);
        DonationServiceProxy proxy = proxyFor(real, admin);

        proxy.permanentlyDelete(1L);
        assertTrue(real.permanentDeleteCalled);
    }

    @Test
    void donorAlwaysDonatesAsThemselves() throws Exception {
        FakeDonationService real = new FakeDonationService();
        User donor = withId(new Donor("Dina", "d@x.com", "dina", "pw"), 7L);
        DonationServiceProxy proxy = proxyFor(real, donor);

        DonationRequest request = new DonationRequest();
        request.setDonorId(99L);        proxy.create(request);

        assertEquals(7L, real.lastCreateRequest.getDonorId());
    }

    @Test
    void volunteerCanDonateAsThemselves() throws Exception {
        FakeDonationService real = new FakeDonationService();
        User volunteer = withId(new Volunteer("Omar", "o@x.com", "omar", "pw"), 12L);
        DonationServiceProxy proxy = proxyFor(real, volunteer);

        DonationRequest request = new DonationRequest();
        request.setDonorId(99L);
        proxy.create(request);

        assertEquals(12L, real.lastCreateRequest.getDonorId());
    }
}
