package com.agrispray.controllers;

import com.agrispray.models.Farm;
import com.agrispray.repositories.FarmRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@RestController
@RequestMapping("/api/v1/farms")
public class FarmController {

    private final FarmRepository farmRepository;

    public FarmController(FarmRepository farmRepository) {
        this.farmRepository = farmRepository;
    }

    @GetMapping("/user/{userId}")
    public List<Farm> getFarms(@PathVariable String userId) {
        return farmRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @PostMapping("/save")
    public ResponseEntity<Farm> saveFarm(@RequestBody Farm farm) {
        return ResponseEntity.ok(farmRepository.save(farm));
    }

    // Was missing entirely — the Android app has always called PUT here,
    // which is why editing a farm failed with 405 (no handler existed for
    // this method on this path, only GET/POST/DELETE).
    @PutMapping("/{farmId}")
    public ResponseEntity<Farm> updateFarm(@PathVariable String farmId, @RequestBody Farm updatedFarm) {
        return farmRepository.findByFarmId(farmId)
                .map(existing -> {
                    existing.setFarmName(updatedFarm.getFarmName());
                    existing.setAcres(updatedFarm.getAcres());
                    existing.setCropType(updatedFarm.getCropType());
                    return ResponseEntity.ok(farmRepository.save(existing));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{farmId}")
    @Transactional
    public ResponseEntity<Void> deleteFarm(@PathVariable String farmId) {
        farmRepository.deleteByFarmId(farmId);
        return ResponseEntity.ok().build();
    }
}