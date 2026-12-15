package com.example.nonprofit.donation_observer;

import java.util.List;

public interface SmsGateway {
    void sendSms(List<String> phoneNumbers, String message);
}
