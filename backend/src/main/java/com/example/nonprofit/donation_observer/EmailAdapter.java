package com.example.nonprofit.donation_observer;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class EmailAdapter implements EmailGateway {

    private static final String FROM_ADDRESS = "no-reply@donatelo.org";
    private static final String DEFAULT_SUBJECT = "Donatelo Donation Update";
    private final ExternalEmailProvider emailProvider = new ExternalEmailProvider();

    @Override
    public void sendEmail(List<String> emails, String message) {
        if (emails == null || emails.isEmpty()) {
            return;
        }
        for (String email : emails) {
            emailProvider.deliverEmail(FROM_ADDRESS, email, DEFAULT_SUBJECT, message);
        }
    }
}
