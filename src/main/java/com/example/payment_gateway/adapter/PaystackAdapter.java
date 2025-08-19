package com.example.payment_gateway.adapter;



import com.example.payment_gateway.dto.GatewayResponse;
import com.example.payment_gateway.model.Payment;
import com.example.payment_gateway.model.PaymentStatus;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@Slf4j
public class PaystackAdapter implements PaymentGatewayAdapter {
    
    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;
    
    @Value("${paystack.secret-key}")
    private String secretKey;
    
    @Value("${paystack.base-url}")
    private String baseUrl;
    
    public PaystackAdapter() {
        this.httpClient = new OkHttpClient();
        this.objectMapper = new ObjectMapper();
    }
    
    @Override
    public GatewayResponse initiatePayment(Payment payment) {
        try {
            String json = String.format(
                "{\"amount\":\"%s\",\"currency\":\"%s\",\"email\":\"%s\"}",
                payment.getAmount().multiply(new java.math.BigDecimal("100")).intValue(), // Paystack expects kobo
                payment.getCurrency(),
                "customer@example.com" // You might want to add email to Payment entity
            );
            
            RequestBody body = RequestBody.create(json, MediaType.get("application/json"));
            Request request = new Request.Builder()
                    .url(baseUrl + "/transaction/initialize")
                    .post(body)
                    .addHeader("Authorization", "Bearer " + secretKey)
                    .addHeader("Content-Type", "application/json")
                    .build();
            
            try (Response response = httpClient.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    JsonNode jsonNode = objectMapper.readTree(response.body().string());
                    if (jsonNode.get("status").asBoolean()) {
                        JsonNode data = jsonNode.get("data");
                        return GatewayResponse.builder()
                                .success(true)
                                .paymentId(data.get("reference").asText())
                                .authorizationUrl(data.get("authorization_url").asText())
                                .message("Payment initiated successfully")
                                .build();
                    }
                }
                return GatewayResponse.builder()
                        .success(false)
                        .message("Failed to initiate payment")
                        .build();
            }
        } catch (Exception e) {
            log.error("Error initiating Paystack payment", e);
            return GatewayResponse.builder()
                    .success(false)
                    .message("Error initiating payment: " + e.getMessage())
                    .build();
        }
    }
    
    @Override
    public PaymentStatus fetchPaymentStatus(String gatewayPaymentId) {
        try {
            Request request = new Request.Builder()
                    .url(baseUrl + "/transaction/verify/" + gatewayPaymentId)
                    .get()
                    .addHeader("Authorization", "Bearer " + secretKey)
                    .build();
            
            try (Response response = httpClient.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    JsonNode jsonNode = objectMapper.readTree(response.body().string());
                    if (jsonNode.get("status").asBoolean()) {
                        String status = jsonNode.get("data").get("status").asText();
                        return mapPaystackStatus(status);
                    }
                }
            }
        } catch (Exception e) {
            log.error("Error fetching payment status from Paystack", e);
        }
        return PaymentStatus.FAILED;
    }
    
    @Override
    public String getGatewayName() {
        return "PAYSTACK";
    }
    
    private PaymentStatus mapPaystackStatus(String status) {
        return switch (status.toLowerCase()) {
            case "success" -> PaymentStatus.SUCCESS;
            case "failed" -> PaymentStatus.FAILED;
            case "abandoned" -> PaymentStatus.CANCELLED;
            default -> PaymentStatus.PENDING;
        };
    }
}