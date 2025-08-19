package com.example.payment_gateway.dto;

// src/main/java/com/example/paymentgateway/dto/PaymentResponse.java


import com.example.payment_gateway.model.PaymentGateway;
import com.example.payment_gateway.model.PaymentStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class PaymentResponse {
    private Long id;
    private BigDecimal amount;
    private String currency;
    private PaymentStatus status;
    private PaymentGateway gateway;
    private String gatewayPaymentId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
