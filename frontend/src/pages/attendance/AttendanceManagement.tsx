
import { useState } from "react";
import {
  ClipboardCheck,
  Plus,
  RefreshCw,
  Eye,
} from "lucide-react";

import {
  createCheckpoint,
  getHackathonCheckpoints,
  getCheckpointAttendance,
} from "../../services/member4Api";

import type {
  AttendanceCheckpoint,
  AttendanceRecord,
} from "../../types/member4";

import "./AttendanceManagement.css";

function AttendanceManagement() {
  const [hackathonId, setHackathonId] = useState("");
  const [checkpoints, setCheckpoints] = useState<AttendanceCheckpoint[]>([]);
  const [records, setRecords] = useState<AttendanceRecord[]>([]);

  const [checkpointName, setCheckpointName] = useState("");
  const [checkpointType, setCheckpointType] = useState("ENTRY");
  const [activeFrom, setActiveFrom] = useState("");
  const [activeUntil, setActiveUntil] = useState("");

  const [selectedCheckpoint, setSelectedCheckpoint] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  const loadCheckpoints = async () => {
    if (!hackathonId.trim()) {
      setError("Enter a Hackathon ID first.");
      return;
    }

    try {
      setLoading(true);
      setError("");
      setMessage("");

      const data = await getHackathonCheckpoints(hackathonId.trim());
      setCheckpoints(data);
      setRecords([]);
      setSelectedCheckpoint("");
    } catch {
      setError("Unable to load checkpoints. Check the Hackathon ID.");
    } finally {
      setLoading(false);
    }
  };

  const handleCreateCheckpoint = async (
    event: React.FormEvent<HTMLFormElement>
  ) => {
    event.preventDefault();

    if (!hackathonId.trim()) {
      setError("Enter a Hackathon ID first.");
      return;
    }

    try {
      setLoading(true);
      setError("");
      setMessage("");

      await createCheckpoint({
        hackathonId: hackathonId.trim(),
        checkpointName,
        checkpointType,
        activeFrom: activeFrom || null,
        activeUntil: activeUntil || null,
      });

      setCheckpointName("");
      setActiveFrom("");
      setActiveUntil("");

      setMessage("Checkpoint created successfully.");
      await loadCheckpoints();
    } catch {
      setError("Unable to create checkpoint. Please verify the details.");
    } finally {
      setLoading(false);
    }
  };

  const viewAttendance = async (checkpointId: string) => {
    try {
      setLoading(true);
      setError("");
      setMessage("");

      const data = await getCheckpointAttendance(checkpointId);

      setSelectedCheckpoint(checkpointId);
      setRecords(data);
    } catch {
      setError("Unable to load attendance records.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="attendance-page">
      <section className="attendance-heading">
        <div>
          <p className="attendance-eyebrow">ORGANIZER PANEL</p>
          <h2>Attendance Management</h2>
          <p>
            Create attendance checkpoints and monitor participant check-in
            records.
          </p>
        </div>

        <div className="attendance-heading-icon">
          <ClipboardCheck size={27} />
        </div>
      </section>

      {error && <div className="attendance-alert error">{error}</div>}
      {message && <div className="attendance-alert success">{message}</div>}

      <section className="attendance-card">
        <div className="attendance-section-title">
          <div>
            <h3>Hackathon Selection</h3>
            <p>Load checkpoints for a hackathon.</p>
          </div>
        </div>

        <div className="attendance-search">
          <input
            value={hackathonId}
            onChange={(event) => setHackathonId(event.target.value)}
            placeholder="Enter Hackathon UUID"
          />

          <button onClick={loadCheckpoints} disabled={loading}>
            <RefreshCw size={16} />
            Load Checkpoints
          </button>
        </div>
      </section>

      <section className="attendance-card">
        <div className="attendance-section-title">
          <div>
            <h3>Create Checkpoint</h3>
            <p>Set up a new attendance checkpoint.</p>
          </div>
          <Plus size={21} />
        </div>

        <form onSubmit={handleCreateCheckpoint}>
          <div className="attendance-form-grid">
            <label>
              Checkpoint Name
              <input
                value={checkpointName}
                onChange={(event) => setCheckpointName(event.target.value)}
                placeholder="Example: Main Entry"
                required
              />
            </label>

            <label>
              Checkpoint Type
              <select
                value={checkpointType}
                onChange={(event) => setCheckpointType(event.target.value)}
              >
                <option value="ENTRY">Entry</option>
                <option value="EXIT">Exit</option>
                <option value="ROUND">Round</option>
                <option value="GENERAL">General</option>
              </select>
            </label>

            <label>
              Active From
              <input
                type="datetime-local"
                value={activeFrom}
                onChange={(event) => setActiveFrom(event.target.value)}
              />
            </label>

            <label>
              Active Until
              <input
                type="datetime-local"
                value={activeUntil}
                onChange={(event) => setActiveUntil(event.target.value)}
                min={activeFrom || undefined}
              />
            </label>
          </div>

          <button
            type="submit"
            className="attendance-primary-button"
            disabled={loading}
          >
            <Plus size={17} />
            Create Checkpoint
          </button>
        </form>
      </section>

      <section className="attendance-card">
        <div className="attendance-section-title">
          <div>
            <h3>Attendance Checkpoints</h3>
            <p>{checkpoints.length} checkpoint(s) found.</p>
          </div>
        </div>

        {checkpoints.length === 0 ? (
          <div className="attendance-empty">
            No checkpoints loaded. Enter a Hackathon ID above.
          </div>
        ) : (
          <div className="attendance-table-wrapper">
            <table className="attendance-table">
              <thead>
                <tr>
                  <th>Checkpoint</th>
                  <th>Type</th>
                  <th>Status</th>
                  <th>Active From</th>
                  <th>Active Until</th>
                  <th>Action</th>
                </tr>
              </thead>

              <tbody>
                {checkpoints.map((checkpoint) => (
                  <tr key={checkpoint.id}>
                    <td>{checkpoint.checkpointName}</td>
                    <td>{checkpoint.checkpointType}</td>
                    <td>
                      <span
                        className={`attendance-status ${
                          checkpoint.status.toLowerCase()
                        }`}
                      >
                        {checkpoint.status}
                      </span>
                    </td>
                    <td>{checkpoint.activeFrom || "Not set"}</td>
                    <td>{checkpoint.activeUntil || "Not set"}</td>
                    <td>
                      <button
                        className="attendance-view-button"
                        onClick={() => viewAttendance(checkpoint.id)}
                        disabled={loading}
                      >
                        <Eye size={15} />
                        Records
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {selectedCheckpoint && (
        <section className="attendance-card">
          <div className="attendance-section-title">
            <div>
              <h3>Attendance Records</h3>
              <p>Records for the selected checkpoint.</p>
            </div>
          </div>

          {records.length === 0 ? (
            <div className="attendance-empty">
              No attendance records found for this checkpoint.
            </div>
          ) : (
            <div className="attendance-table-wrapper">
              <table className="attendance-table">
                <thead>
                  <tr>
                    <th>Ticket ID</th>
                    <th>Attendance Type</th>
                    <th>Scanned At</th>
                    <th>Verification</th>
                    <th>Verified By</th>
                  </tr>
                </thead>

                <tbody>
                  {records.map((record) => (
                    <tr key={record.id}>
                      <td>{record.ticketId}</td>
                      <td>{record.attendanceType}</td>
                      <td>{record.scannedAt}</td>
                      <td>{record.verificationStatus}</td>
                      <td>{record.verifiedBy || "—"}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}
    </div>
  );
}

export default AttendanceManagement;
