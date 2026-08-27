package com.agrispray.services;

import com.agrispray.dto.AdminSummary;
import com.agrispray.dto.DspSettlementSummary;
import com.agrispray.dto.TransactionView;
import com.agrispray.models.Booking;
import com.agrispray.models.Dsp;
import com.agrispray.models.Payment;
import com.agrispray.repositories.BookingRepository;
import com.agrispray.repositories.DspRepository;
import com.agrispray.repositories.PaymentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminTransactionService {

    // Business operates in India (Razorpay, villages/districts/acres), so
    // "today" is evaluated in IST rather than server-local/UTC time.
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final DspRepository dspRepository;
    private final double defaultCommissionPercent;

    public AdminTransactionService(
            PaymentRepository paymentRepository,
            BookingRepository bookingRepository,
            DspRepository dspRepository,
            @Value("${company.default-commission-percent}") double defaultCommissionPercent) {
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.dspRepository = dspRepository;
        this.defaultCommissionPercent = defaultCommissionPercent;
    }

    /** Builds a settlement-aware view of every SUCCESS payment, newest first. */
    public List<TransactionView> getAllTransactions() {
        List<Payment> payments = paymentRepository.findAllByOrderByCreatedAtDesc();

        List<String> bookingIds = payments.stream().map(Payment::getBookingId)
                .filter(id -> id != null).distinct().toList();
        Map<String, Booking> bookingsById = new HashMap<>();
        for (Booking b : bookingRepository.findAllById(bookingIds)) {
            bookingsById.put(b.getBookingId(), b);
        }

        Map<String, Dsp> dspsById = new HashMap<>();
        for (Dsp d : dspRepository.findAll()) {
            dspsById.put(d.getId(), d);
        }

        List<TransactionView> views = new ArrayList<>();
        for (Payment p : payments) {
            if (!"SUCCESS".equalsIgnoreCase(p.getStatus())) {
                continue; // only settled money changes hands; skip failed/pending payments
            }
            Booking booking = bookingsById.get(p.getBookingId());
            String dspId = booking == null ? null : booking.getDspId();
            Dsp dsp = dspId == null ? null : dspsById.get(dspId);

            double commissionPercent = (dsp != null && dsp.getCommissionPercent() != null)
                    ? dsp.getCommissionPercent()
                    : defaultCommissionPercent;

            double amount = p.getAmount() == null ? 0.0 : p.getAmount();
            double companyShare = round2(amount * commissionPercent / 100.0);
            double dspShare = round2(amount - companyShare);

            boolean isOnline = "Online".equalsIgnoreCase(p.getMethod());

            TransactionView v = new TransactionView();
            v.setPaymentId(p.getPaymentId());
            v.setBookingId(p.getBookingId());
            v.setDspId(dspId);
            v.setDspName(p.getDspName() != null ? p.getDspName() : (dsp != null ? dsp.getDspName() : null));
            v.setFarmerName(p.getFarmerName());
            v.setFarmerPhone(p.getFarmerPhone());
            v.setVillage(p.getVillage());
            v.setDistrict(p.getDistrict());
            v.setState(p.getState());
            v.setAmount(amount);
            v.setMethod(p.getMethod());
            v.setStatus(p.getStatus());
            v.setCompanyShare(companyShare);
            v.setDspShare(dspShare);
            v.setOwedBy(isOnline ? "COMPANY" : "DSP");
            v.setSettlementStatus(p.getSettlementStatus() != null ? p.getSettlementStatus() : "PENDING");
            v.setSettledAt(p.getSettledAt());
            v.setCreatedAt(p.getCreatedAt());
            views.add(v);
        }

        views.sort(Comparator.comparing(TransactionView::getCreatedAt,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return views;
    }

    public AdminSummary getSummary() {
        List<TransactionView> all = getAllTransactions();

        long[] todayRange = todayRangeMillis();

        AdminSummary summary = new AdminSummary();
        summary.setTotalOrders(all.size());

        double todayRevenue = 0;
        long todayOrders = 0;
        double totalOnline = 0;
        double totalCash = 0;
        double pendingCompanyShareFromCash = 0;
        double pendingDspPayoutOnline = 0;
        long pendingSettlementsCount = 0;

        for (TransactionView v : all) {
            boolean isOnline = "Online".equalsIgnoreCase(v.getMethod());
            boolean isPending = "PENDING".equalsIgnoreCase(v.getSettlementStatus());

            if (isOnline) {
                totalOnline += v.getAmount();
            } else {
                totalCash += v.getAmount();
            }

            if (isPending) {
                pendingSettlementsCount++;
                if (isOnline) {
                    pendingDspPayoutOnline += v.getDspShare();
                } else {
                    pendingCompanyShareFromCash += v.getCompanyShare();
                }
            }

            if (v.getCreatedAt() != null && v.getCreatedAt() >= todayRange[0] && v.getCreatedAt() < todayRange[1]) {
                todayOrders++;
                todayRevenue += v.getAmount();
            }
        }

        summary.setTodayOrders(todayOrders);
        summary.setTodayRevenue(round2(todayRevenue));
        summary.setTotalOnlineAmount(round2(totalOnline));
        summary.setTotalCashAmount(round2(totalCash));
        summary.setPendingCompanyShareFromCash(round2(pendingCompanyShareFromCash));
        summary.setPendingDspPayoutOnline(round2(pendingDspPayoutOnline));
        summary.setPendingSettlementsCount(pendingSettlementsCount);
        summary.setUnconfirmedCashCount(paymentRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(p -> "CASH_PENDING".equalsIgnoreCase(p.getStatus()))
                .count());

        return summary;
    }

    public List<DspSettlementSummary> getDspSummaries() {
        List<TransactionView> all = getAllTransactions();
        Map<String, DspSettlementSummary> byDsp = new HashMap<>();

        for (TransactionView v : all) {
            String key = v.getDspId() != null ? v.getDspId() : ("unknown:" + v.getDspName());
            DspSettlementSummary s = byDsp.computeIfAbsent(key, k -> {
                DspSettlementSummary n = new DspSettlementSummary();
                n.setDspId(v.getDspId());
                n.setDspName(v.getDspName());
                return n;
            });

            boolean isOnline = "Online".equalsIgnoreCase(v.getMethod());
            boolean isPending = "PENDING".equalsIgnoreCase(v.getSettlementStatus());

            s.setTotalOrders(s.getTotalOrders() + 1);
            if (isOnline) {
                s.setTotalOnlineAmount(round2(s.getTotalOnlineAmount() + v.getAmount()));
            } else {
                s.setTotalCashAmount(round2(s.getTotalCashAmount() + v.getAmount()));
            }

            if (isPending) {
                s.setPendingCount(s.getPendingCount() + 1);
                if (isOnline) {
                    s.setDspShareOwedByCompany(round2(s.getDspShareOwedByCompany() + v.getDspShare()));
                } else {
                    s.setCompanyShareOwedByDsp(round2(s.getCompanyShareOwedByDsp() + v.getCompanyShare()));
                }
            }
        }

        List<DspSettlementSummary> result = new ArrayList<>(byDsp.values());
        result.sort(Comparator.comparing(DspSettlementSummary::getDspName,
                Comparator.nullsLast(Comparator.naturalOrder())));
        return result;
    }

    /** Marks one transaction's settlement as complete (money has actually changed hands). */
    public Payment markSettled(String paymentId) {
        Payment payment = paymentRepository.findById(paymentId).orElse(null);
        if (payment == null || !"SUCCESS".equalsIgnoreCase(payment.getStatus())) {
            return null;
        }
        payment.setSettlementStatus("SETTLED");
        payment.setSettledAt(System.currentTimeMillis());
        return paymentRepository.save(payment);
    }

    private long[] todayRangeMillis() {
        ZonedDateTime startOfDay = LocalDate.now(BUSINESS_ZONE).atStartOfDay(BUSINESS_ZONE);
        Instant start = startOfDay.toInstant();
        Instant end = startOfDay.plusDays(1).toInstant();
        return new long[] { start.toEpochMilli(), end.toEpochMilli() };
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
