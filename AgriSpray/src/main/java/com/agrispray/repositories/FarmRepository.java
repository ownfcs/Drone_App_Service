package com.agrispray.repositories;

import com.agrispray.models.Farm;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FarmRepository extends JpaRepository<Farm, Long> {
    List<Farm> findByUserIdOrderByCreatedAtDesc(String userId);
    java.util.Optional<Farm> findByFarmId(String farmId);
    void deleteByFarmId(String farmId);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.transaction.annotation.Transactional
    void deleteByUserId(String userId);
}