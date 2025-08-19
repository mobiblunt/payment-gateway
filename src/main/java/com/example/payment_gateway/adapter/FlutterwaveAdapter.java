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

import java.util.UUID;

@Component
@Slf4j
public class FlutterwaveAdapter implements PaymentGatewayAdapter {
    
    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;
    
    @Value("${flutterwave.secret-key}")
    private String secretKey;
    
    @Value("${flutterwave.base-url}")
    private String baseUrl;
    
    public FlutterwaveAdapter() {
        this.httpClient = new OkHttpClient();
        this.objectMapper = new ObjectMapper();
    }
    
    @Override
    public GatewayResponse initiatePayment(Payment payment) {
        try {
            String txRef = "tx_" + UUID.randomUUID().toString().substring(0, 8);
            String json = String.format(
                "{\"tx_ref\":\"%s\",\"amount\":\"%s\",\"currency\":\"%s\",\"customer\":{\"email\":\"customer@example.com\"},\"redirect_url\":\"https://example.com/callback\"}",
                txRef,
                payment.getAmount(),
                payment.getCurrency()
            );
            
            RequestBody body = RequestBody.create(json, MediaType.get("application/json"));
            Request request = new Request.Builder()
                    .url(baseUrl + "/payments")
                    .post(body)
                    .addHeader("Authorization", "Bearer " + secretKey)
                    .addHeader("Content-Type", "application/json")
                    .build();
            
            try (Response response = httpClient.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    JsonNode jsonNode = objectMapper.readTree(response.body().string());
                    if ("success".equals(jsonNode.get("status").asText())) {
                        JsonNode data = jsonNode.get("data");
                        return GatewayResponse.builder()
                                .success(true)
                                .paymentId(data.get("tx_ref").asText())
                                .authorizationUrl(data.get("link").asText())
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
            log.error("Error initiating Flutterwave payment", e);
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
                    .url(baseUrl + "/transactions/verify_by_reference?tx_ref=" + gatewayPaymentId)
                    .get()
                    .addHeader("Authorization", "Bearer " + secretKey)
                    .build();
            
            try (Response response = httpClient.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    JsonNode jsonNode = objectMapper.readTree(response.body().string());
                    if ("success".equals(jsonNode.get("status").asText())) {
                        String status = jsonNode.get("data").get("status").asText();
                        return mapFlutterwaveStatus(status);
                    }
                }
            }
        } catch (Exception e) {
            log.error("Error fetching payment status from Flutterwave", e);
        }
        return PaymentStatus.FAILED;
    }
    
    @Override
    public String getGatewayName() {
        return "FLUTTERWAVE";
    }
    
    private PaymentStatus mapFlutterwaveStatus(String status) {
        return switch (status.toLowerCase()) {
            case "successful" -> PaymentStatus.SUCCESS;
            case "failed" -> PaymentStatus.FAILED;
            case "cancelled" -> PaymentStatus.CANCELLED;
            default -> PaymentStatus.PENDING;
        };
    }
}