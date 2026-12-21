import React, { useEffect, useState } from "react";
import { useParams, useNavigate } from "react-router-dom";
import {
  CreditCard,
  CheckCircle2,
  XCircle,
  AlertTriangle,
  Loader2,
  Users,
} from "lucide-react";
import {
  paymentTicketApi,
  type RegistrationPaymentSummary,
} from "../services/paymentTicketApi";

declare global {
  interface Window {
    Razorpay: any;
  }
}

const loadRazorpayScript = (): Promise<boolean> => {
  return new Promise((resolve) => {
    if (window.Razorpay) {
      resolve(true);
      return;
    }
    const script = document.createElement("script");
    script.src = "https://checkout.razorpay.com/v1/checkout.js";
    script.onload = () => resolve(true);
    script.onerror = () => resolve(false);
    document.body.appendChild(script);
  });
};

export const TeamPaymentPage: React.FC = () => {
  const { registrationId } = useParams<{ registrationId: string }>();
  const navigate = useNavigate();

  const [summary, setSummary] = useState<RegistrationPaymentSummary | null>(null);
  const [loadingSummary, setLoadingSummary] = useState(true);
  const [status, setStatus] = useState<
    "IDLE" | "PROCESSING" | "SUCCESS" | "FAILED" | "CANCELLED"
  >("IDLE");
  const [errorMessage, setErrorMessage] = useState("");
  const [paymentRef, setPaymentRef] = useState("");

  useEffect(() => {
    if (!registrationId) {
      setLoadingSummary(false);
      setErrorMessage("Registration ID is missing.");
      return;
    }

    setLoadingSummary(true);
    paymentTicketApi
      .getRegistrationSummary(registrationId)
      .then((data) => {
        setSummary(data);
        if (data.alreadyPaid) {
          setStatus("SUCCESS");
          setPaymentRef(data.confirmedPaymentRef || "");
        }
      })
      .catch((err) => {
        setErrorMessage(
          err?.response?.data?.message ||
            "Unable to load registration payment details."
        );
      })
      .finally(() => setLoadingSummary(false));
  }, [registrationId]);

  const handlePay = async () => {
    if (!registrationId || !summary?.teamLeader) return;
    setStatus("PROCESSING");
    setErrorMessage("");

    const scriptLoaded = await loadRazorpayScript();
    if (!scriptLoaded) {
      setStatus("FAILED");
      setErrorMessage("Failed to load Razorpay Checkout SDK.");
      return;
    }

    try {
      const order = await paymentTicketApi.createOrder(registrationId);

      const rzp = new window.Razorpay({
        key: order.keyId,
        amount: order.amountPaise,
        currency: order.currency,
        name: "HackTrack",
        description: `${summary.hackathonTitle} - ${summary.teamName}`,
        order_id: order.razorpayOrderId,
        handler: async (response: {
          razorpay_order_id: string;
          razorpay_payment_id: string;
          razorpay_signature: string;
        }) => {
          try {
            const verified = await paymentTicketApi.verifyPayment({
              razorpayOrderId: response.razorpay_order_id,
              razorpayPaymentId: response.razorpay_payment_id,
              razorpaySignature: response.razorpay_signature,
            });
            if (verified.status === "PAID") {
              setPaymentRef(
                verified.razorpayPaymentId || response.razorpay_payment_id
              );
              setStatus("SUCCESS");
            } else {
              setStatus("FAILED");
              setErrorMessage("Payment was not confirmed by the server.");
            }
          } catch (err: any) {
            setStatus("FAILED");
            setErrorMessage(
              err?.response?.data?.message || "Payment verification failed."
            );
          }
        },
        modal: {
          ondismiss: () => setStatus("CANCELLED"),
        },
        theme: { color: "#2563eb" },
      });

      rzp.on("payment.failed", (resp: any) => {
        setStatus("FAILED");
        setErrorMessage(resp?.error?.description || "Payment failed at gateway.");
      });

      rzp.open();
    } catch (err: any) {
      setStatus("FAILED");
      setErrorMessage(
        err?.response?.data?.message || "Could not create payment order."
      );
    }
  };

  if (loadingSummary) {
    return (
      <div className="payment-page">
        <Loader2 className="spin" size={20} /> Loading registration payment summary...
      </div>
    );
  }

  if (!summary) {
    return (
      <div className="payment-page">
        <div className="banner error">
          <XCircle size={20} />
          <div>{errorMessage || "Registration not found."}</div>
        </div>
      </div>
    );
  }

  const feeAmount = Number(summary.registrationFee || 0);
  const currencySymbol = summary.currency?.trim() === "INR" ? "₹" : `${summary.currency?.trim()} `;

  return (
    <div className="payment-page">
      <h2>Team Registration Payment</h2>

      <div className="summary-card">
        <h3>{summary.hackathonTitle}</h3>
        <p>
          <strong>Team:</strong> {summary.teamName}
        </p>
        <p>
          <strong>Registration ID:</strong> <code>{registrationId}</code>
        </p>
        <p>
          <strong>Registration Status:</strong> {summary.registrationStatus}
        </p>
        {feeAmount > 0 && (
          <p>
            <strong>Total Payable (Covers Entire Team):</strong> {currencySymbol}
            {feeAmount.toFixed(2)}
          </p>
        )}

        {summary.members.length > 0 && (
          <>
            <h4>
              <Users size={16} /> Registered Team Members ({summary.members.length})
            </h4>
            <ul>
              {summary.members.map((m) => (
                <li key={m.studentId}>
                  {m.name} ({m.email}) - {m.role}
                </li>
              ))}
            </ul>
          </>
        )}
      </div>

      {status === "SUCCESS" && (
        <div className="banner success">
          <CheckCircle2 size={20} />
          <div>
            <strong>Payment Confirmed!</strong> Individual QR tickets have been
            issued for all team members.
            {paymentRef && (
              <p>
                Transaction Reference: <code>{paymentRef}</code>
              </p>
            )}
            <button
              onClick={() => navigate(`/tickets/registration/${registrationId}`)}
            >
              View My QR Ticket
            </button>
          </div>
        </div>
      )}

      {status === "FAILED" && (
        <div className="banner error">
          <XCircle size={20} />
          <div>
            <strong>Payment Failed:</strong> {errorMessage}
          </div>
        </div>
      )}

      {status === "CANCELLED" && (
        <div className="banner warning">
          <AlertTriangle size={20} />
          <div>
            <strong>Payment Cancelled:</strong> No charges were made. You may
            retry when ready.
          </div>
        </div>
      )}

      {status !== "SUCCESS" &&
        (summary.teamLeader ? (
          <button
            className="btn-primary"
            disabled={status === "PROCESSING"}
            onClick={handlePay}
          >
            {status === "PROCESSING" ? (
              <>
                <Loader2 className="spin" size={16} /> Processing...
              </>
            ) : (
              <>
                <CreditCard size={16} /> Pay Registration Fee via Razorpay
              </>
            )}
          </button>
        ) : (
          <p>
            Only the designated team leader can initiate team registration
            payment.
          </p>
        ))}
    </div>
  );
};