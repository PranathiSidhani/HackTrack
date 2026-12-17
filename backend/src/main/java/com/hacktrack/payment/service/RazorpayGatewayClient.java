package com.hacktrack.payment.service;

import com.razorpay.Order;
import com.razorpay.Payment;
import com.razorpay.RazorpayClient;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

public interface RazorpayGatewayClient {
    record GatewayOrder(String id, long amountPaise, String currency) {}
    record GatewayPayment(String id, String orderId, long amountPaise, String currency, String status) {}

    GatewayOrder createOrder(long amountPaise, String currency, String receipt, String registrationId) throws Exception;
    GatewayPayment fetchPayment(String razorpayPaymentId) throws Exception;

    @Component
    class DefaultRazorpayGatewayClient implements RazorpayGatewayClient {
        private final String keyId;
        private final String keySecret;

        public DefaultRazorpayGatewayClient(
                @Value("${razorpay.key.id}") String keyId,
                @Value("${razorpay.key.secret}") String keySecret) {
            this.keyId = keyId;
            this.keySecret = keySecret;
        }

        @Override
        public GatewayOrder createOrder(long amountPaise, String currency, String receipt, String registrationId) throws Exception {
            RazorpayClient client = new RazorpayClient(keyId, keySecret);
            JSONObject req = new JSONObject();
            req.put("amount", amountPaise);
            req.put("currency", currency);
            req.put("receipt", receipt);
            req.put("notes", new JSONObject().put("registration_id", registrationId));
            Order order = client.orders.create(req);
            long amt = ((Number) order.get("amount")).longValue();
            return new GatewayOrder(order.get("id"), amt, order.get("currency"));
        }

        @Override
        public GatewayPayment fetchPayment(String razorpayPaymentId) throws Exception {
            RazorpayClient client = new RazorpayClient(keyId, keySecret);
            Payment payment = client.payments.fetch(razorpayPaymentId);
            long amt = ((Number) payment.get("amount")).longValue();
            return new GatewayPayment(
                    payment.get("id"),
                    payment.get("order_id"),
                    amt,
                    payment.get("currency"),
                    payment.get("status")
            );
        }
    }
}