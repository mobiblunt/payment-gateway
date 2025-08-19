package com.example.payment_gateway.repository;



import com.example.payment_gateway.model.Payment;
import com.example.payment_gateway.model.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    
    Optional<Payment> findByGatewayPaymentId(String gatewayPaymentId);
    
    List<Payment> findByStatus(PaymentStatus status);
    
    List<Payment> findByStatusOrderByCreatedAtDesc(PaymentStatus status);
}
