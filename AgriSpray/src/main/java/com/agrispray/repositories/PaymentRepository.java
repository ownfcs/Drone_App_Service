package com.agrispray.repositories;

import com.agrispray.models.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, String> {
    List<Payment> findByFarmerIdOrderByCreatedAtDesc(String farmerId);

    java.util.Optional<Payment> findFirstByBookingIdAndStatusOrderByCreatedAtDesc(String bookingId, String status);

    List<Payment> findAllByOrderByCreatedAtDesc();


    @Modifying
    @Transactional
    @Query("DELETE FROM Payment p WHERE p.bookingId = ?1")
    void deleteByBookingId(String bookingId);

    @Modifying
    @Transactional
    void deleteByFarmerId(String farmerId);
}