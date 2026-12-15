import React, { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { Receipt, AlertCircle } from "lucide-react";
import { paymentTicketApi, type PaymentDetails } from "../services/paymentTicketApi";

interface Props {
  registrationId?: string;
}

export const PaymentHistoryPage: React.FC<Props> = ({ registrationId }) => {
  const [searchParams] = useSearchParams();
  const effectiveRegistrationId =
    registrationId || searchParams.get("registrationId") || undefined;

  const [items, setItems] = useState<PaymentDetails[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    setLoading(true);
    setError("");

    const request = effectiveRegistrationId
      ? paymentTicketApi.getPaymentsByRegistration(effectiveRegistrationId)
      : paymentTicketApi.getMyPayments();

    request
      .then((res) => setItems(res))
      .catch((err) =>
        setError(
          err?.response?.data?.message || "Unable to load payment history."
        )
      )
      .finally(() => setLoading(false));
  }, [effectiveRegistrationId]);

  if (loading) return <div>Loading payment history...</div>;

  return (
    <div className="payment-history-page">
      <h2>
        <Receipt size={20} /> Payment & Transaction History
      </h2>

      {error ? (
        <div className="banner error">
          <AlertCircle size={18} /> <span>{error}</span>
        </div>
      ) : items.length === 0 ? (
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
                <td>
                  {item.currency?.trim() === "INR" ? "₹" : `${item.currency?.trim()} `}
                  {(item.amountPaise / 100).toFixed(2)}
                </td>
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