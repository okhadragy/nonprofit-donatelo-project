package com.example.nonprofit.payment_gateway;

import java.math.BigDecimal;

public interface PaymentGateway {
    GatewayResult charge(BigDecimal amount, String paymentToken);
}
