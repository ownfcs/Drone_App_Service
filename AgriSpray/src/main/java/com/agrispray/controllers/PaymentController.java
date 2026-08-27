package com.agrispray.controllers;

import com.agrispray.dto.CreateOrderRequest;
import com.agrispray.dto.CreateOrderResponse;
import com.agrispray.dto.VerifyPaymentRequest;
import com.agrispray.models.Booking;
import com.agrispray.models.Payment;
import com.agrispray.repositories.PaymentRepository;
import com.agrispray.repositories.BookingRepository;
import com.agrispray.services.RazorpayService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final RazorpayService razorpayService;

    public PaymentController(PaymentRepository paymentRepository, BookingRepository bookingRepository, RazorpayService razorpayService) {
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.razorpayService = razorpayService;
    }

    @PostMapping("/create-order")
    public ResponseEntity<?> createOrder(@RequestBody CreateOrderRequest request) {
        // Prefer the booking's own stored estimate over whatever amount the
        // app sent — this is what stops a tampered client from paying less
        // than the real price. Only fall back to the app-sent amount if the
        // booking has no estimate on file.
        double amount = request.getAmount();
        Booking booking = bookingRepository.findById(request.getBookingId()).orElse(null);
        if (booking != null && booking.getEstimate() != null && booking.getEstimate() > 0) {
            amount = booking.getEstimate();
        }

        if (amount <= 0) {
            return ResponseEntity.badRequest().body("Invalid amount");
        }

        try {
            CreateOrderResponse response = razorpayService.createOrder(request.getBookingId(), amount);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Could not create Razorpay order: " + e.getMessage());
        }
    }

    @PostMapping("/verify")
    @Transactional
    public ResponseEntity<?> verifyPayment(@RequestBody VerifyPaymentRequest request) {
        boolean valid = razorpayService.verifySignature(
                request.getRazorpayOrderId(),
                request.getRazorpayPaymentId(),
                request.getRazorpaySignature()
        );

        if (!valid) {
            return ResponseEntity.status(400).body("Signature verification failed");
        }

        Payment payment = new Payment();
        payment.setPaymentId(UUID.randomUUID().toString());
        payment.setBookingId(request.getBookingId());
        payment.setFarmerId(request.getFarmerId());
        payment.setDspName(request.getDspName());
        payment.setAmount(request.getAmount());
        payment.setMethod("Online");
        payment.setStatus("SUCCESS");
        payment.setRazorpayId(request.getRazorpayPaymentId());
        payment.setCropType(request.getCropType());
        payment.setAcres(request.getAcres());
        payment.setFarmerName(request.getFarmerName());
        payment.setFarmerPhone(request.getFarmerPhone());
        payment.setVillage(request.getVillage());
        payment.setDistrict(request.getDistrict());
        payment.setState(request.getState());
        payment.setCreatedAt(System.currentTimeMillis());

        Payment savedPayment = paymentRepository.save(payment);

        bookingRepository.findById(payment.getBookingId()).ifPresent(booking -> {
            booking.setPaymentStatus("PAID");
            booking.setPaymentMethod("Online");
            bookingRepository.save(booking);
        });

        return ResponseEntity.ok(savedPayment);
    }

    @PostMapping("/save")
    @Transactional
    public ResponseEntity<Payment> savePayment(@RequestBody Payment payment) {
        // Save the payment record
        Payment savedPayment = paymentRepository.save(payment);

        // Update the corresponding booking with payment details
        bookingRepository.findById(payment.getBookingId()).ifPresent(booking -> {
            booking.setPaymentStatus(payment.getMethod().equals("Online") ? "PAID" : payment.getStatus());
            booking.setPaymentMethod(payment.getMethod());
            bookingRepository.save(booking);
        });

        return ResponseEntity.ok(savedPayment);
    }

    @GetMapping("/{paymentId}")
    public ResponseEntity<Payment> getPaymentDetails(@PathVariable String paymentId) {
        return paymentRepository.findById(paymentId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/farmer/{farmerId}")
    public java.util.List<Payment> getFarmerPayments(@PathVariable String farmerId) {
        return paymentRepository.findByFarmerIdOrderByCreatedAtDesc(farmerId);
    }

    @PatchMapping("/booking/{bookingId}/confirm-cash")
    @Transactional
    public ResponseEntity<?> confirmCashPayment(@PathVariable String bookingId) {
        Payment payment = paymentRepository
                .findFirstByBookingIdAndStatusOrderByCreatedAtDesc(bookingId, "CASH_PENDING")
                .orElse(null);

        if (payment == null) {
            return ResponseEntity.status(404).body("No pending cash payment found for this booking");
        }

        payment.setStatus("SUCCESS");
        paymentRepository.save(payment);

        bookingRepository.findById(bookingId).ifPresent(booking -> {
            booking.setPaymentStatus("PAID");
            bookingRepository.save(booking);
        });

        return ResponseEntity.ok(payment);
    }
}