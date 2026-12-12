import React, { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Receipt } from "lucide-react";
import { paymentTicketApi, type PaymentDetails } from "../services/paymentTicketApi";

interface Props {
  registrationId?: string;
}

export const PaymentHistoryPage: React.FC<Props> = ({ registrationId }) => {
  const [items, setItems] = useState<PaymentDetails[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!registrationId) {
      setLoading(false);
      return;
    }
    paymentTicketApi
      .getPaymentsByRegistration(registrationId)
      .then((res) => setItems(res))
      .finally(() => setLoading(false));
  }, [registrationId]);

  if (loading) return <div>Loading payment history...</div>;

  return (
    <div className="payment-history-page">
      <h2>
        <Receipt size={20} /> Payment & Transaction History
      </h2>

      {items.length === 0 ? (
        <p>No payment transactions found.</p>
      ) : (
        <table className="history-table">
          <thead>
            <tr>
              <th>Date</th>
              <th>Registration ID</th>
              <th>Order Reference</th>
              <th>Amount</th>
              <th>Status</th>
              <th>Ticket</th>
            </tr>
          </thead>
          <tbody>
            {items.map((item) => (
              <tr key={item.id}>
                <td>{new Date(item.createdAt).toLocaleDateString()}</td>
                <td>
                  <code>{item.registrationId}</code>
                </td>
                <td>
                  <code>{item.razorpayOrderId}</code>
                </td>
                <td>₹{(item.amountPaise / 100).toFixed(2)}</td>
                <td>{item.status}</td>
                <td>
                  {item.status === "PAID" ? (
                    <Link to={`/tickets/registration/${item.registrationId}`}>
                      View QR Ticket
                    </Link>
                  ) : (
                    <span>—</span>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  );
};