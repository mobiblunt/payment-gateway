package com.example.payment_gateway;

import com.example.payment_gateway.adapter.PaymentGatewayAdapter;
import com.example.payment_gateway.controller.PaymentController;
import com.example.payment_gateway.dto.GatewayResponse;
import com.example.payment_gateway.dto.PaymentRequest;
import com.example.payment_gateway.dto.PaymentResponse;
import com.example.payment_gateway.model.Payment;
import com.example.payment_gateway.model.PaymentGateway;
import com.example.payment_gateway.model.PaymentStatus;
import com.example.payment_gateway.repository.PaymentRepository;
import com.example.payment_gateway.service.PaymentService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PaymentController.class)
@ActiveProfiles("test")
class PaymentGatewayIntegrationTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @MockBean
    private PaymentService paymentService;
    
    @Test
    void fullPaymentFlow() throws Exception {
        // Create test response
        PaymentResponse mockResponse = PaymentResponse.builder()
                .id(1L)
                .amount(new BigDecimal("100.00"))
                .currency("USD")
                .status(PaymentStatus.PENDING)
                .gateway(PaymentGateway.PAYSTACK)
                .build();
        
        // Configure service mock
        when(paymentService.createPayment(any(PaymentRequest.class))).thenReturn(mockResponse);
        when(paymentService.getPaymentStatus(1L)).thenReturn(mockResponse);

        // Create payment request
        PaymentRequest request = new PaymentRequest();
        request.setAmount(new BigDecimal("100.00"));
        request.setCurrency("USD");
        request.setCustomerEmail("test@example.com");
        
        // Create payment
        MvcResult createResult = mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();
        
        PaymentResponse createdPayment = objectMapper.readValue(
                createResult.getResponse().getContentAsString(),
                PaymentResponse.class
        );
        
        assertNotNull(createdPayment.getId());
        assertEquals(PaymentStatus.PENDING, createdPayment.getStatus());
        
        // Get payment status
        MvcResult getResult = mockMvc.perform(get("/api/payments/" + createdPayment.getId()))
                .andExpect(status().isOk())
                .andReturn();
        
        PaymentResponse retrievedPayment = objectMapper.readValue(
                getResult.getResponse().getContentAsString(),
                PaymentResponse.class
        );
        
        assertEquals(createdPayment.getId(), retrievedPayment.getId());
        assertEquals(createdPayment.getAmount(), retrievedPayment.getAmount());
    }
}
