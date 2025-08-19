package com.example.payment_gateway.service;



import com.example.payment_gateway.adapter.PaymentGatewayAdapter;
import com.example.payment_gateway.dto.GatewayResponse;
import com.example.payment_gateway.dto.PaymentRequest;
import com.example.payment_gateway.dto.PaymentResponse;
import com.example.payment_gateway.model.Payment;
import com.example.payment_gateway.model.PaymentGateway;
import com.example.payment_gateway.model.PaymentStatus;
import com.example.payment_gateway.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {
    
    private final PaymentRepository paymentRepository;
    private final List<PaymentGatewayAdapter> gatewayAdapters;
    
    @Transactional
    public PaymentResponse createPayment(PaymentRequest request) {
        // Create payment entity
        Payment payment = Payment.builder()
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .status(PaymentStatus.PENDING)
                .gateway(selectPaymentGateway(request))
                .createdAt(LocalDateTime.now())
                .build();
        
        // Save payment
        payment = paymentRepository.save(payment);
        
        // Get the appropriate adapter
        PaymentGatewayAdapter adapter = getAdapter(payment.getGateway());
        
        // Initiate payment with gateway
        GatewayResponse gatewayResponse = adapter.initiatePayment(payment);
        
        if (gatewayResponse.isSuccess()) {
            payment.setGatewayPaymentId(gatewayResponse.getPaymentId());
            payment = paymentRepository.save(payment);
            log.info("Payment initiated successfully with ID: {}", payment.getId());
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            payment = paymentRepository.save(payment);
            log.error("Failed to initiate payment: {}", gatewayResponse.getMessage());
        }
        
        return mapToResponse(payment);
    }
    
    public PaymentResponse getPaymentStatus(Long id) {
        Optional<Payment> paymentOpt = paymentRepository.findById(id);
        
        if (paymentOpt.isEmpty()) {
            throw new RuntimeException("Payment not found with ID: " + id);
        }
        
        Payment payment = paymentOpt.get();
        
        // If payment is still pending and has a gateway payment ID, check with gateway
        if (payment.getStatus() == PaymentStatus.PENDING && payment.getGatewayPaymentId() != null) {
            PaymentGatewayAdapter adapter = getAdapter(payment.getGateway());
            PaymentStatus updatedStatus = adapter.fetchPaymentStatus(payment.getGatewayPaymentId());
            
            if (updatedStatus != payment.getStatus()) {
                payment.setStatus(updatedStatus);
                payment = paymentRepository.save(payment);
                log.info("Updated payment {} status to {}", id, updatedStatus);
            }
        }
        
        return mapToResponse(payment);
    }
    
    private PaymentGateway selectPaymentGateway(PaymentRequest request) {
        // Simple logic - you can implement more sophisticated routing
        // For example, based on currency, amount, customer location, etc.
        if ("NGN".equals(request.getCurrency())) {
            return PaymentGateway.PAYSTACK;
        }
        return PaymentGateway.FLUTTERWAVE;
    }
    
    private PaymentGatewayAdapter getAdapter(PaymentGateway gateway) {
        return gatewayAdapters.stream()
                .filter(adapter -> adapter.getGatewayName().equals(gateway.name()))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("No adapter found for gateway: " + gateway));
    }
    
    private PaymentResponse mapToResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus())
                .gateway(payment.getGateway())
                .gatewayPaymentId(payment.getGatewayPaymentId())
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .build();
    }
}