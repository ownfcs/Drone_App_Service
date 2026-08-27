package com.agrispray.repositories;

import com.agrispray.models.Dsp;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DspRepository extends JpaRepository<Dsp, String> {
    List<Dsp> findByIsAvailableTrue();
}
