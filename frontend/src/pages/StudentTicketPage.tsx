import React, { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import { QRCodeSVG } from "qrcode.react";
import { Printer, RefreshCw, ShieldCheck, Info, AlertCircle } from "lucide-react";
import { paymentTicketApi, type StudentTicket } from "../services/paymentTicketApi";

export const StudentTicketPage: React.FC = () => {
  const { registrationId } = useParams<{ registrationId: string }>();
  const [ticket, setTicket] = useState<StudentTicket | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [regenError, setRegenError] = useState("");
  const [regenerating, setRegenerating] = useState(false);

  const loadTicket = () => {
    if (!registrationId) {
      setLoading(false);
      setError("Registration ID is missing.");
      return;
    }
    setLoading(true);
    setError("");
    paymentTicketApi
      .getTicketsByRegistration(registrationId)
      .then((list) => setTicket(list[0] || null))
      .catch((err) =>
        setError(
          err?.response?.data?.message ||
            "Ticket unavailable until team payment is confirmed."
        )
      )
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    loadTicket();
  }, [registrationId]);

  const handleRegenerate = async () => {
    if (!ticket) return;
    setRegenerating(true);
    setRegenError("");
    try {
      const updated = await paymentTicketApi.regenerateTicket(ticket.id);
      setTicket(updated);
    } catch (err: any) {
      setRegenError(
        err?.response?.data?.message || "Failed to regenerate QR token."
      );
    } finally {
      setRegenerating(false);
    }
  };

  if (loading) return <div>Loading your individual QR ticket...</div>;
  if (error) return <div className="banner error">{error}</div>;
  if (!ticket) {
    return (
      <div className="banner warning">
        No individual QR ticket has been issued for this registration yet.
      </div>
    );
  }

  return (
    <div className="ticket-page">
      {regenError && (
        <div className="banner error no-print">
          <AlertCircle size={18} /> <span>{regenError}</span>
        </div>
      )}

      <div className="ticket-card printable-area">
        <div className="ticket-header">
          <ShieldCheck size={22} />
          <h2>HackTrack Individual Entry Pass</h2>
          <span className={`badge ${ticket.status.toLowerCase()}`}>
            {ticket.status}
          </span>
        </div>

        <div className="qr-box">
          <QRCodeSVG value={ticket.qrToken} size={220} level="H" includeMargin />
        </div>

        <div className="ticket-details">
          <p>
            <strong>Ticket Code:</strong> <code>{ticket.ticketCode}</code>
          </p>
          <p>
            <strong>Registration ID:</strong> <code>{ticket.registrationId}</code>
          </p>
          <p>
            <strong>Issued At:</strong>{" "}
            {new Date(ticket.createdAt).toLocaleString()}
          </p>
          {ticket.checkedInAt && (
            <p>
              <strong>Checked In At:</strong>{" "}
              {new Date(ticket.checkedInAt).toLocaleString()}
            </p>
          )}
        </div>

        <div className="checkin-instructions">
          <h4>
            <Info size={16} /> Check-In Instructions
          </h4>
          <ol>
            <li>
              Open this QR ticket from your logged-in HackTrack account at the
              venue checkpoint.
            </li>
            <li>Present your valid college ID card alongside your pass.</li>
            <li>
              Each ticket is bound to your account—teammates cannot scan your QR
              code.
            </li>
          </ol>
        </div>
      </div>

      <div className="ticket-actions no-print">
        <button className="btn-secondary" onClick={() => window.print()}>
          <Printer size={16} /> Download / Print Ticket
        </button>
        {ticket.status === "ACTIVE" && (
          <button
            className="btn-outline"
            disabled={regenerating}
            onClick={handleRegenerate}
          >
            <RefreshCw size={16} />{" "}
            {regenerating ? "Regenerating..." : "Regenerate QR Token"}
          </button>
        )}
      </div>
    </div>
  );
};