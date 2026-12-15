package com.example.nonprofit.donation_observer;

import com.example.nonprofit.models.users.User;
import com.example.nonprofit.repositories.UserRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DonationSmsNotifier implements DonationObserver {
    List<String> allUsersPhoneNumbers = new ArrayList<>();
    private UserRepository userRepository;
    private SmsGateway smsSender;

    public DonationSmsNotifier(UserRepository userRepository, SmsGateway sender) {
        this.userRepository = userRepository;
        this.smsSender = sender;
    }

    void getPhoneNumbers() {
        allUsersPhoneNumbers = userRepository.findAll().stream().map(User::getPhone)
                .filter(e -> e != null && !e.isBlank()).toList();
    }

    @Override
    public void update(String message) {
        getPhoneNumbers();
        smsSender.sendSms(allUsersPhoneNumbers, message);
    }
}
