package com.example.nonprofit.donation_observer;

public class ExternalEmailProvider {

    public boolean deliverEmail(String fromAddress, String toAddress, String subject, String content) {
        if (toAddress == null || toAddress.isBlank()) {
            return false;
        }
        System.out.println("[ExternalEmailProvider] From=" + fromAddress
                + " To=" + toAddress + " Subject=" + subject + " Content=" + content);
        return true;
    }
}
