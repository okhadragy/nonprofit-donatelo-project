package com.example.nonprofit.donation_observer;

import com.example.nonprofit.models.users.User;
import com.example.nonprofit.repositories.UserRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DonationEmailNotifier implements DonationObserver {
    List<String> allUsersEmails = new ArrayList<>();
    private UserRepository userRepository;
    private EmailGateway emailSender;

    public DonationEmailNotifier(UserRepository userRepository, EmailGateway sender) {
        this.userRepository = userRepository;
        this.emailSender = sender;
    }

    void getEmails() {
        allUsersEmails = userRepository.findAll().stream().map(User::getEmail)
                .filter(e -> e != null && !e.isBlank()).toList();
    }

    @Override
    public void update(String message) {
        getEmails();
        emailSender.sendEmail(allUsersEmails, message);
    }
}