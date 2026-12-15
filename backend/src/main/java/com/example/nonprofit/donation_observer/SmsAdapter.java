package com.example.nonprofit.donation_observer;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class SmsAdapter implements SmsGateway {

    private static final String SENDER_ID = "Donatelo";
    private final ExternalSmsProvider smsProvider = new ExternalSmsProvider();

    @Override
    public void sendSms(List<String> phoneNumbers, String message) {
        if (phoneNumbers == null || phoneNumbers.isEmpty()) {
            return;
        }
        for (String phoneNumber : phoneNumbers) {
            smsProvider.dispatchSms(SENDER_ID, phoneNumber, message);
        }
    }
}
