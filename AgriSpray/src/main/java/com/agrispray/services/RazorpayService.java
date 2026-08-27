package com.agrispray.services;

import com.agrispray.dto.CreateOrderResponse;
import com.razorpay.RazorpayClient;
import com.razorpay.Utils;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class RazorpayService {

    @Value("${razorpay.key.id}")
    private String keyId;

    @Value("${razorpay.key.secret}")
    private String keySecret;

    public String getKeyId() {
        return keyId;
    }

    public CreateOrderResponse createOrder(String bookingId, double amountRupees) throws Exception {
        RazorpayClient client = new RazorpayClient(keyId, keySecret);

        long amountPaise = Math.round(amountRupees * 100);

        // Razorpay caps "receipt" at 56 characters, and a booking id alone can
        // already be a 36-char UUID, so keep this short: booking id + a
        // millisecond timestamp is enough to stay unique across retries.
        JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount", amountPaise);
        orderRequest.put("currency", "INR");
        orderRequest.put("receipt", bookingId + "_" + System.currentTimeMillis());
        orderRequest.put("payment_capture", 1);

        com.razorpay.Order order = client.orders.create(orderRequest);

        return new CreateOrderResponse(order.get("id").toString(), amountPaise, "INR", keyId);
    }

    public boolean verifySignature(String orderId, String paymentId, String signature) {
        try {
            JSONObject options = new JSONObject();
            options.put("razorpay_order_id", orderId);
            options.put("razorpay_payment_id", paymentId);
            options.put("razorpay_signature", signature);
            return Utils.verifyPaymentSignature(options, keySecret);
        } catch (Exception e) {
            return false;
        }
    }
}
