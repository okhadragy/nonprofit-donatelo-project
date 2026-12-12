package com.example.nonprofit.payment_gateway;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PaymentGatewayConfiguration {
    @Bean
    @ConditionalOnMissingBean(PaymentGateway.class)
    public PaymentGateway simulatedPaymentGateway() {
        return new SimulatedPaymentGateway();
    }
}