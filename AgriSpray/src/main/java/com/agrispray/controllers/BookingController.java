package com.agrispray.controllers;

import com.agrispray.models.Booking;
import com.agrispray.models.Dsp;
import com.agrispray.repositories.BookingRepository;
import com.agrispray.repositories.DspRepository;
import com.agrispray.repositories.PaymentRepository;
import com.agrispray.repositories.RatingRepository;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {

    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final RatingRepository ratingRepository;
    private final DspRepository dspRepository;

    public BookingController(
            BookingRepository bookingRepository,
            PaymentRepository paymentRepository,
            RatingRepository ratingRepository,
            DspRepository dspRepository) {
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.ratingRepository = ratingRepository;
        this.dspRepository = dspRepository;
    }

    @PostMapping("/create")
    public ResponseEntity<Booking> createBooking(@RequestBody Booking booking) {
        return ResponseEntity.ok(bookingRepository.save(booking));
    }

    @GetMapping("/farmer/{farmerId}")
    public List<Booking> getFarmerBookings(@PathVariable String farmerId) {
        return bookingRepository.findByFarmerIdOrderByCreatedAtDesc(farmerId);
    }

    @GetMapping("/dsp/{dspId}")
    public List<Booking> getDspBookings(@PathVariable String dspId) {
        return bookingRepository.findByDspIdOrderByCreatedAtDesc(dspId);
    }

    @GetMapping("/{bookingId}")
    public ResponseEntity<Booking> getBookingDetails(@PathVariable String bookingId) {
        return bookingRepository.findById(bookingId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PatchMapping("/{bookingId}/status")
    @Transactional
    public ResponseEntity<?> updateBookingStatus(@PathVariable String bookingId, @RequestParam String status) {
        Booking booking = bookingRepository.findById(bookingId).orElse(null);
        if (booking == null) {
            return ResponseEntity.notFound().build();
        }

        String s = status.toUpperCase();

        // One job at a time: refuse to hand a DSP a second job while they're
        // still marked busy from an earlier CONFIRMED booking.
        if ("CONFIRMED".equals(s) && booking.getDspId() != null) {
            Dsp dsp = dspRepository.findById(booking.getDspId()).orElse(null);
            if (dsp != null && !dsp.getIsAvailable()) {
                return ResponseEntity.status(409).body("You're already handling another job. Finish it before accepting a new one.");
            }
        }

        booking.setStatus(status);
        bookingRepository.save(booking);

        if (booking.getDspId() != null) {
            dspRepository.findById(booking.getDspId()).ifPresent(dsp -> {
                if ("CONFIRMED".equals(s)) {
                    dsp.setIsAvailable(false); // LOCK OPERATOR
                } else if ("COMPLETED".equals(s)) {
                    dsp.setIsAvailable(true);  // UNLOCK OPERATOR
                    int count = (dsp.getJobsCompleted() == null) ? 0 : dsp.getJobsCompleted();
                    dsp.setJobsCompleted(count + 1);
                } else if ("CANCELLED".equals(s) || "REJECTED".equals(s)) {
                    dsp.setIsAvailable(true);  // UNLOCK OPERATOR
                }

                dspRepository.save(dsp);
            });
        }

        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{bookingId}")
    @Transactional
    public ResponseEntity<Void> deleteBooking(@PathVariable String bookingId) {
        try {
            // First, delete associated payments and ratings to avoid Foreign Key errors
            paymentRepository.deleteByBookingId(bookingId);
            ratingRepository.deleteByBookingId(bookingId);
            
            // Now safe to delete the booking
            bookingRepository.deleteById(bookingId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }
}
