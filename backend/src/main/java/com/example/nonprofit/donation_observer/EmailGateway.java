package com.example.nonprofit.donation_observer;

import java.util.List;

public interface EmailGateway {

    void sendEmail(List<String> emails, String message);
}
