package com.example.payment_gateway.service;

import com.example.payment_gateway.adapter.PaymentGatewayAdapter;
import com.example.payment_gateway.dto.GatewayResponse;
import com.example.payment_gateway.dto.PaymentRequest;
import com.example.payment_gateway.dto.PaymentResponse;
import com.example.payment_gateway.model.Payment;
import com.example.payment_gateway.model.PaymentGateway;
import com.example.payment_gateway.model.PaymentStatus;
import com.example.payment_gateway.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    
    @Mock
    private PaymentRepository paymentRepository;
    
    @Mock
    private PaymentGatewayAdapter paystackAdapter;
    
    @InjectMocks
    private PaymentService paymentService;
    
    private PaymentRequest paymentRequest;
    private Payment payment;
    
    @BeforeEach
    void setUp() {
        paymentRequest = new PaymentRequest();
        paymentRequest.setAmount(new BigDecimal("100.00"));
        paymentRequest.setCurrency("NGN");
        
        payment = Payment.builder()
                .id(1L)
                .amount(new BigDecimal("100.00"))
                .currency("NGN")
                .status(PaymentStatus.PENDING)
                .gateway(PaymentGateway.PAYSTACK)
                .build();
        
        paymentService = new PaymentService(paymentRepository, List.of(paystackAdapter));
    }
    
    @Test
    void createPayment_Success() {
        // Arrange
        when(paystackAdapter.getGatewayName()).thenReturn("PAYSTACK");
        when(paymentRepository.save(any(Payment.class))).thenReturn(payment);
        when(paystackAdapter.initiatePayment(any(Payment.class)))
                .thenReturn(GatewayResponse.builder()
                        .success(true)
                        .paymentId("pay_123")
                        .build());
        
        // Act
        PaymentResponse response = paymentService.createPayment(paymentRequest);
        
        // Assert
        assertNotNull(response);
        assertEquals(PaymentStatus.PENDING, response.getStatus());
        assertEquals(PaymentGateway.PAYSTACK, response.getGateway());
        verify(paymentRepository, times(2)).save(any(Payment.class));
        verify(paystackAdapter).initiatePayment(any(Payment.class));
    }
    
    @Test
    void getPaymentStatus_Success() {
        // Arrange
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
        
        // Act
        PaymentResponse response = paymentService.getPaymentStatus(1L);
        
        // Assert
        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals(PaymentStatus.PENDING, response.getStatus());
    }
    
    @Test
    void getPaymentStatus_NotFound() {
        // Arrange
        when(paymentRepository.findById(1L)).thenReturn(Optional.empty());
        
        // Act & Assert
        assertThrows(RuntimeException.class, () -> paymentService.getPaymentStatus(1L));
    }
}
