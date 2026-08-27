package com.agrispray.controllers;

import com.agrispray.models.Dsp;
import com.agrispray.repositories.DspRepository;
import com.agrispray.repositories.RatingRepository;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/dsps")
public class DspController {

    private final DspRepository dspRepository;
    private final RatingRepository ratingRepository;

    public DspController(DspRepository dspRepository, RatingRepository ratingRepository) {
        this.dspRepository = dspRepository;
        this.ratingRepository = ratingRepository;
    }

    @GetMapping
    public List<Dsp> getAllDsps() {
        return dspRepository.findAll();
    }

    @GetMapping("/{dspId}")
    public ResponseEntity<Dsp> getDspDetails(@PathVariable String dspId) {
        return dspRepository.findById(dspId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
    @PostMapping("/save")
    public ResponseEntity<Dsp> saveDsp(@RequestBody Dsp dsp) {
        System.out.println("Incoming DSP registration request for: " + dsp.getDspName() + " (ID: " + dsp.getId() + ")");
        return ResponseEntity.ok(dspRepository.save(dsp));
    }

    @PostMapping("/fcm-token")
    public ResponseEntity<Void> updateFcmToken(@RequestParam String dspId, @RequestParam String token) {
        dspRepository.findById(dspId).ifPresent(dsp -> {
            dsp.setFcmToken(token);
            dspRepository.save(dsp);
        });
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{dspId}/availability")
    public ResponseEntity<Void> updateAvailability(@PathVariable String dspId, @RequestParam boolean available) {
        dspRepository.findById(dspId).ifPresent(dsp -> {
            dsp.setIsAvailable(available);
            dspRepository.save(dsp);
        });
        return ResponseEntity.ok().build();
    }

    @GetMapping("/nearby")
    public List<Dsp> getNearbyDsps() {
        // Only DSPs currently free show up here — busy operators are excluded.
        return dspRepository.findByIsAvailableTrue();
    }

    // Bookings/payments keep dsp_id as a plain denormalized column (no DB
    // foreign key), so deleting the dsp row itself doesn't cascade-break
    // anything — only the ratings they received need explicit cleanup.
    @DeleteMapping("/{dspId}")
    @Transactional
    public ResponseEntity<Void> deleteAccount(@PathVariable String dspId) {
        ratingRepository.deleteByDspId(dspId);
        dspRepository.deleteById(dspId);
        return ResponseEntity.ok().build();
    }
}
