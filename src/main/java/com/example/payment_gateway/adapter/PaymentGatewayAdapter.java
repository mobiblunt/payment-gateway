package com.example.payment_gateway.adapter;

import com.example.payment_gateway.dto.GatewayResponse;
import com.example.payment_gateway.model.Payment;
import com.example.payment_gateway.model.PaymentStatus;

public interface PaymentGatewayAdapter {
    
    GatewayResponse initiatePayment(Payment payment);
    
    PaymentStatus fetchPaymentStatus(String gatewayPaymentId);
    
    String getGatewayName();
}