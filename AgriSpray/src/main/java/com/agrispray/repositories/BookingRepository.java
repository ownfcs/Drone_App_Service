package com.agrispray.repositories;

import com.agrispray.models.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, String> {
    List<Booking> findByFarmerIdOrderByCreatedAtDesc(String farmerId);
    List<Booking> findByDspIdOrderByCreatedAtDesc(String dspId);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.transaction.annotation.Transactional
    void deleteByFarmerId(String farmerId);
}
