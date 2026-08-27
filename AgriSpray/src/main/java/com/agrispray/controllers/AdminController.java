package com.agrispray.controllers;

import com.agrispray.dto.AdminSummary;
import com.agrispray.dto.DspSettlementSummary;
import com.agrispray.dto.TransactionView;
import com.agrispray.models.Payment;
import com.agrispray.services.AdminTransactionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminTransactionService adminTransactionService;

    public AdminController(AdminTransactionService adminTransactionService) {
        this.adminTransactionService = adminTransactionService;
    }

    @GetMapping("/transactions")
    public List<TransactionView> getTransactions(
            @RequestParam(required = false) String method,
            @RequestParam(required = false) String settlementStatus,
            @RequestParam(required = false) String dspId,
            @RequestParam(required = false) Long from,
            @RequestParam(required = false) Long to) {

        return adminTransactionService.getAllTransactions().stream()
                .filter(v -> method == null || method.equalsIgnoreCase(v.getMethod()))
                .filter(v -> settlementStatus == null || settlementStatus.equalsIgnoreCase(v.getSettlementStatus()))
                .filter(v -> dspId == null || dspId.equals(v.getDspId()))
                .filter(v -> from == null || (v.getCreatedAt() != null && v.getCreatedAt() >= from))
                .filter(v -> to == null || (v.getCreatedAt() != null && v.getCreatedAt() < to))
                .toList();
    }

    @GetMapping("/summary")
    public AdminSummary getSummary() {
        return adminTransactionService.getSummary();
    }

    @GetMapping("/dsps/summary")
    public List<DspSettlementSummary> getDspSummaries() {
        return adminTransactionService.getDspSummaries();
    }

    @PatchMapping("/transactions/{paymentId}/settle")
    public ResponseEntity<Payment> settleTransaction(@PathVariable String paymentId) {
        Payment settled = adminTransactionService.markSettled(paymentId);
        if (settled == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(settled);
    }
}
