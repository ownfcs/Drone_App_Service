package com.agrispray.controllers;

import com.agrispray.models.User;
import com.agrispray.repositories.BookingRepository;
import com.agrispray.repositories.FarmRepository;
import com.agrispray.repositories.PaymentRepository;
import com.agrispray.repositories.RatingRepository;
import com.agrispray.repositories.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final FarmRepository farmRepository;
    private final RatingRepository ratingRepository;

    public UserController(
            UserRepository userRepository,
            BookingRepository bookingRepository,
            PaymentRepository paymentRepository,
            FarmRepository farmRepository,
            RatingRepository ratingRepository) {
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.farmRepository = farmRepository;
        this.ratingRepository = ratingRepository;
    }

    @GetMapping("/{uid}")
    public ResponseEntity<User> getProfile(@PathVariable String uid) {
        return userRepository.findById(uid)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/phone/{phone}")
    public ResponseEntity<User> getProfileByPhone(@PathVariable String phone) {
        return userRepository.findByPhone(phone)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/save")
    public ResponseEntity<User> saveProfile(@RequestBody User user) {
        System.out.println("Incoming save request for UID: " + user.getUid());
        User savedUser = userRepository.save(user);
        return ResponseEntity.ok(savedUser);
    }

    @PostMapping("/fcm-token")
    public ResponseEntity<Void> updateFcmToken(@RequestParam String uid, @RequestParam String token) {
        userRepository.findById(uid).ifPresent(user -> {
            user.setFcmToken(token);
            userRepository.save(user);
        });
        return ResponseEntity.ok().build();
    }

    @GetMapping("/check")
    public String check() {
        return "AgriSpray Backend is Live!";
    }

    // Irreversible: wipes the farmer's ratings, payments, bookings, and
    // farms before the account row itself, since none of those FKs cascade
    // at the database level.
    @DeleteMapping("/{uid}")
    @Transactional
    public ResponseEntity<Void> deleteAccount(@PathVariable String uid) {
        ratingRepository.deleteByFarmerId(uid);
        paymentRepository.deleteByFarmerId(uid);
        bookingRepository.deleteByFarmerId(uid);
        farmRepository.deleteByUserId(uid);
        userRepository.deleteById(uid);
        return ResponseEntity.ok().build();
    }
}
