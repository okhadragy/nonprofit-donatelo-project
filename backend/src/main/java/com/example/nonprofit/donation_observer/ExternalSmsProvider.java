package com.example.nonprofit.donation_observer;

public class ExternalSmsProvider {

    public String dispatchSms(String senderId, String recipientPhone, String body) {
        if (recipientPhone == null || recipientPhone.isBlank()) {
            return "FAILED";
        }
        System.out.println("[ExternalSmsProvider] From=" + senderId
                + " To=" + recipientPhone + " Body=" + body);
        return "SENT";
    }
}
