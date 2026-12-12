package com.example.nonprofit.payment_gateway;

public class GatewayResult {
    private final boolean successful;
    private final String providerReference;
    private final String failureReason;

    public GatewayResult(boolean successful, String providerReference, String failureReason) {
        this.successful = successful;
        this.providerReference = providerReference;
        this.failureReason = failureReason;
    }

    public boolean isSuccessful() { return successful; }
    public String getProviderReference() { return providerReference; }
    public String getFailureReason() { return failureReason; }
}
