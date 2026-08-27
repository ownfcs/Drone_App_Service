package com.agrispray.controllers;

import com.agrispray.models.Rating;
import com.agrispray.models.Dsp;
import com.agrispray.repositories.RatingRepository;
import com.agrispray.repositories.DspRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/v1/ratings")
public class RatingController {

    private final RatingRepository ratingRepository;
    private final DspRepository dspRepository;

    public RatingController(RatingRepository ratingRepository, DspRepository dspRepository) {
        this.ratingRepository = ratingRepository;
        this.dspRepository = dspRepository;
    }

    @PostMapping("/submit")
    @Transactional
    public ResponseEntity<Void> submitRating(@RequestBody Rating rating) {
        // Save individual rating
        ratingRepository.save(rating);

        // Update DSP average rating
        dspRepository.findById(rating.getDspId()).ifPresent(dsp -> {
            int oldCount = dsp.getRatingCount() != null ? dsp.getRatingCount() : 0;
            float oldAvg = dsp.getRating() != null ? dsp.getRating() : 0.0f;
            
            float newAvg = ((oldAvg * oldCount) + rating.getStars()) / (oldCount + 1);
            
            dsp.setRating(newAvg);
            dsp.setRatingCount(oldCount + 1);
            dspRepository.save(dsp);
        });

        return ResponseEntity.ok().build();
    }
}
