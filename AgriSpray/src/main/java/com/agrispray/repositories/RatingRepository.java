package com.agrispray.repositories;

import com.agrispray.models.Rating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

public interface RatingRepository extends JpaRepository<Rating, Long> {
    List<Rating> findByDspId(String dspId);
    
    @Transactional
    void deleteByBookingId(String bookingId);

    @Transactional
    void deleteByFarmerId(String farmerId);

    @Transactional
    void deleteByDspId(String dspId);
}