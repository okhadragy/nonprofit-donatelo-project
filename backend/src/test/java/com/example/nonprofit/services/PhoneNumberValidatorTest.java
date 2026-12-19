package com.example.nonprofit.services;

import com.example.nonprofit.access_proxy.AccessPolicy;
import com.example.nonprofit.controllers.UserController;
import com.example.nonprofit.dto.BeneficiaryRequest;
import com.example.nonprofit.dto.BeneficiaryResponse;
import com.example.nonprofit.dto.RegisterRequest;
import com.example.nonprofit.dto.UserPhoneUpdateRequest;
import com.example.nonprofit.dto.UserResponse;
import com.example.nonprofit.dto.VolunteerRequest;
import com.example.nonprofit.dto.VolunteerResponse;
import com.example.nonprofit.models.users.Beneficiary;
import com.example.nonprofit.models.users.Donor;
import com.example.nonprofit.models.users.User;
import com.example.nonprofit.models.users.Volunteer;
import com.example.nonprofit.repositories.BeneficiaryCategoryRepository;
import com.example.nonprofit.repositories.BeneficiaryRepository;
import com.example.nonprofit.repositories.QualificationRepository;
import com.example.nonprofit.repositories.RoleRepository;
import com.example.nonprofit.repositories.UserRepository;
import com.example.nonprofit.repositories.VolunteerRepository;
import com.example.nonprofit.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PhoneNumberValidatorTest {

    private static JwtService stubJwtService() {
        return new JwtService() {
            @Override
            public String generateToken(UserDetails userDetails) {
                return "jwt-token";
            }
        };
    }

    @Test
    void allowsNullAndBlankAsOptional() {
        assertNull(PhoneNumberValidator.normalizeAndValidate(null));
        assertNull(PhoneNumberValidator.normalizeAndValidate(""));
        assertNull(PhoneNumberValidator.normalizeAndValidate("   "));
    }

    @Test
    void acceptsValidPhoneFormatsAndTrimsWhitespace() {
        assertEquals("+20 100 123 4567", PhoneNumberValidator.normalizeAndValidate("  +20 100 123 4567  "));
        assertEquals("(555) 123-4567", PhoneNumberValidator.normalizeAndValidate("(555) 123-4567"));
        assertEquals("01012345678", PhoneNumberValidator.normalizeAndValidate("01012345678"));
    }

    @Test
    void rejectsInvalidCharactersOrDigitCounts() {
        assertThrows(ResponseStatusException.class, () -> PhoneNumberValidator.normalizeAndValidate("abc-123-4567"));
        assertThrows(ResponseStatusException.class, () -> PhoneNumberValidator.normalizeAndValidate("123+4567890"));
        assertThrows(ResponseStatusException.class, () -> PhoneNumberValidator.normalizeAndValidate("123456"));
        assertThrows(ResponseStatusException.class,
                () -> PhoneNumberValidator.normalizeAndValidate("+1234567890123456"));
    }

    @Test
    void registerStoresOptionalValidatedPhoneAndRejectsInvalidPhone() {
        UserRepository userRepository = mock(UserRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
        AuthService authService = new AuthService(userRepository, passwordEncoder, authenticationManager,
                stubJwtService());

        when(userRepository.existsByUsername("sara")).thenReturn(false);
        when(userRepository.existsByEmail("sara@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Secret123")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        RegisterRequest req = new RegisterRequest();
        req.setName("Sara");
        req.setEmail("sara@example.com");
        req.setPhone("  +20 100 123 4567 ");
        req.setUsername("sara");
        req.setPassword("Secret123");
        req.setRole("DONOR");

        authService.register(req);
        verify(userRepository).save(argThat(user -> "+20 100 123 4567".equals(user.getPhone())));

        req.setPhone("bad-phone");
        assertThrows(ResponseStatusException.class, () -> authService.register(req));
    }

    @Test
    void updateCurrentUserPhoneUpdatesAndClearsPhone() {
        UserRepository userRepository = mock(UserRepository.class);
        AccessPolicy policy = mock(AccessPolicy.class);
        UserController controller = new UserController(userRepository, policy);
        Donor donor = new Donor("Ahmed", "ahmed@example.com", "ahmed", "pw");

        when(userRepository.findByUsername("ahmed")).thenReturn(Optional.of(donor));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        var auth = new UsernamePasswordAuthenticationToken("ahmed", null);
        UserPhoneUpdateRequest update = new UserPhoneUpdateRequest();
        update.setPhone("01012345678");

        UserResponse updated = controller.updateCurrentUserPhone(auth, update);
        assertEquals("01012345678", updated.getPhone());

        update.setPhone("   ");
        UserResponse cleared = controller.updateCurrentUserPhone(auth, update);
        assertNull(cleared.getPhone());
    }

    @Test
    void volunteerAndBeneficiaryValidateAndPersistOptionalPhone() {
        VolunteerRepository volunteerRepository = mock(VolunteerRepository.class);
        RoleRepository roleRepository = mock(RoleRepository.class);
        QualificationRepository qualificationRepository = mock(QualificationRepository.class);
        VolunteerService volunteerService = new VolunteerService(volunteerRepository, roleRepository,
                qualificationRepository);

        Volunteer volunteer = new Volunteer("Ali", "ali@example.com", "ali", "pw");
        when(volunteerRepository.findById(1L)).thenReturn(Optional.of(volunteer));
        when(volunteerRepository.save(any(Volunteer.class))).thenAnswer(inv -> inv.getArgument(0));

        VolunteerRequest vReq = new VolunteerRequest();
        vReq.setName("Ali");
        vReq.setPhone("01012345678");
        VolunteerResponse vRes = volunteerService.update(1L, vReq);
        assertEquals("01012345678", vRes.getPhone());

        BeneficiaryRepository beneficiaryRepository = mock(BeneficiaryRepository.class);
        BeneficiaryCategoryRepository categoryRepository = mock(BeneficiaryCategoryRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        BeneficiaryService beneficiaryService = new BeneficiaryService(beneficiaryRepository, categoryRepository,
                passwordEncoder);
        when(passwordEncoder.encode(any())).thenReturn("encoded");
        when(beneficiaryRepository.save(any(Beneficiary.class))).thenAnswer(inv -> inv.getArgument(0));

        BeneficiaryRequest bReq = new BeneficiaryRequest();
        bReq.setName("Hadir Family");
        bReq.setCity("Giza");
        bReq.setPhone("+20 111 222 3333");
        BeneficiaryResponse bRes = beneficiaryService.create(bReq);
        assertEquals("+20 111 222 3333", bRes.getPhone());

        bReq.setPhone("123");
        assertThrows(ResponseStatusException.class, () -> beneficiaryService.create(bReq));
    }
}
