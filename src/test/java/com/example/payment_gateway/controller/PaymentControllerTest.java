package com.example.payment_gateway.controller;



import com.example.payment_gateway.dto.PaymentRequest;
import com.example.payment_gateway.dto.PaymentResponse;
import com.example.payment_gateway.model.PaymentGateway;
import com.example.payment_gateway.model.PaymentStatus;
import com.example.payment_gateway.service.PaymentService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PaymentController.class)
class PaymentControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private PaymentService paymentService;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @Test
    void createPayment_Success() throws Exception {
        // Arrange
        PaymentRequest request = new PaymentRequest();
        request.setAmount(new BigDecimal("100.00"));
        request.setCurrency("NGN");
        
        PaymentResponse response = PaymentResponse.builder()
                .id(1L)
                .amount(new BigDecimal("100.00"))
                .currency("NGN")
                .status(PaymentStatus.PENDING)
                .gateway(PaymentGateway.PAYSTACK)
                .build();
        
        when(paymentService.createPayment(any(PaymentRequest.class))).thenReturn(response);
        
        // Act & Assert
        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.amount").value(100.00))
                .andExpect(jsonPath("$.currency").value("NGN"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.gateway").value("PAYSTACK"));
    }
    
    @Test
    void createPayment_ValidationError() throws Exception {
        // Arrange
        PaymentRequest request = new PaymentRequest();
        // Missing required fields
        
        // Act & Assert
        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
    
    @Test
    void getPaymentStatus_Success() throws Exception {
        // Arrange
        PaymentResponse response = PaymentResponse.builder()
                .id(1L)
                .amount(new BigDecimal("100.00"))
                .currency("NGN")
                .status(PaymentStatus.SUCCESS)
                .gateway(PaymentGateway.PAYSTACK)
                .build();
        
        when(paymentService.getPaymentStatus(eq(1L))).thenReturn(response);
        
        // Act & Assert
        mockMvc.perform(get("/api/payments/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("SUCCESS"));
    }
    
    @Test
    void getPaymentStatus_NotFound() throws Exception {
        // Arrange
        when(paymentService.getPaymentStatus(eq(1L))).thenThrow(new RuntimeException("Payment not found"));
        
        // Act & Assert
        mockMvc.perform(get("/api/payments/1"))
                .andExpect(status().isNotFound());
    }
}
