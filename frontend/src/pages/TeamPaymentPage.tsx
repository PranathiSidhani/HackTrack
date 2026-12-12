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
import { paymentTicketApi } from "../services/paymentTicketApi";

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

interface MemberItem {
  id: string;
  name: string;
  email: string;
  role: string;
}

interface Props {
  hackathonTitle?: string;
  teamName?: string;
  members?: MemberItem[];
  feeInr?: number;
  isTeamLeader?: boolean;
}

export const TeamPaymentPage: React.FC<Props> = ({
  hackathonTitle = "Hackathon Registration",
  teamName = "Team",
  members = [],
  feeInr = 0,
  isTeamLeader = true,
}) => {
  const { registrationId } = useParams<{ registrationId: string }>();
  const navigate = useNavigate();

  const [status, setStatus] = useState<
    "IDLE" | "PROCESSING" | "SUCCESS" | "FAILED" | "CANCELLED"
  >("IDLE");
  const [errorMessage, setErrorMessage] = useState("");
  const [paymentRef, setPaymentRef] = useState("");

  useEffect(() => {
    if (!registrationId) return;
    paymentTicketApi
      .getPaymentsByRegistration(registrationId)
      .then((payments) => {
        const paid = payments.find((p) => p.status === "PAID");
        if (paid) {
          setStatus("SUCCESS");
          setPaymentRef(paid.razorpayPaymentId || paid.razorpayOrderId);
        }
      })
      .catch(() => {});
  }, [registrationId]);

  const handlePay = async () => {
    if (!registrationId) return;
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
        description: `${hackathonTitle} — ${teamName}`,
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
            setPaymentRef(verified.razorpayPaymentId || response.razorpay_payment_id);
            setStatus("SUCCESS");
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

  return (
    <div className="payment-page">
      <h2>Team Registration Payment</h2>

      <div className="summary-card">
        <h3>{hackathonTitle}</h3>
        <p>
          <strong>Registration ID:</strong> <code>{registrationId}</code>
        </p>
        {feeInr > 0 && (
          <p>
            <strong>Total Payable (Covers Entire Team):</strong> ₹{feeInr.toFixed(2)}
          </p>
        )}

        {members.length > 0 && (
          <>
            <h4>
              <Users size={16} /> Registered Team Members ({members.length})
            </h4>
            <ul>
              {members.map((m) => (
                <li key={m.id}>
                  {m.name} ({m.email}) — {m.role}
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
        (isTeamLeader ? (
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