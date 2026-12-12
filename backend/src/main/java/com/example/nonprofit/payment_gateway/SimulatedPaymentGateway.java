package com.example.nonprofit.payment_gateway;

import java.math.BigDecimal;
import java.util.UUID;

public class SimulatedPaymentGateway implements PaymentGateway {
    @Override
    public GatewayResult charge(BigDecimal amount, String paymentToken) {
        if (paymentToken == null || paymentToken.isBlank()) {
            return new GatewayResult(false, null, "A payment token is required");
        }
        return new GatewayResult(true, "SIM-" + UUID.randomUUID(), null);
    }
}