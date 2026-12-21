
import { useState } from "react";
import {
  Users,
  UserPlus,
  RefreshCw,
  ClipboardList,
} from "lucide-react";

import {
  assignJury,
  getMyJuryAssignments,
} from "../../services/member4Api";

import type { JuryAssignment } from "../../types/member4";

import "./JuryManagement.css";

function JuryManagement() {
  const [hackathonId, setHackathonId] = useState("");
  const [roundId, setRoundId] = useState("");
  const [juryUserId, setJuryUserId] = useState("");
  const [teamId, setTeamId] = useState("");

  const [searchJuryId, setSearchJuryId] = useState("");
  const [assignments, setAssignments] = useState<JuryAssignment[]>([]);

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  const handleAssignJury = async (
    event: React.FormEvent<HTMLFormElement>
  ) => {
    event.preventDefault();

    if (!hackathonId.trim() || !roundId.trim() || !juryUserId.trim()) {
      setError("Hackathon ID, Round ID and Jury User ID are required.");
      return;
    }

    try {
      setLoading(true);
      setError("");
      setMessage("");

      await assignJury(
        hackathonId.trim(),
        roundId.trim(),
        juryUserId.trim(),
        teamId.trim() || undefined
      );

      setMessage("Jury member assigned successfully.");
      setRoundId("");
      setJuryUserId("");
      setTeamId("");
    } catch {
      setError("Unable to assign jury member. Please verify the IDs.");
    } finally {
      setLoading(false);
    }
  };

  const loadAssignments = async () => {
    if (!searchJuryId.trim()) {
      setError("Enter a Jury User ID first.");
      return;
    }

    try {
      setLoading(true);
      setError("");
      setMessage("");

      const data = await getMyJuryAssignments(searchJuryId.trim());
      setAssignments(data);
    } catch {
      setError("Unable to load jury assignments.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="jury-page">
      <section className="jury-heading">
        <div>
          <p className="jury-eyebrow">ORGANIZER PANEL</p>
          <h2>Jury Management</h2>
          <p>
            Assign jury members to hackathon rounds and monitor their
            assignments.
          </p>
        </div>

        <div className="jury-heading-icon">
          <Users size={27} />
        </div>
      </section>

      {error && <div className="jury-alert error">{error}</div>}
      {message && <div className="jury-alert success">{message}</div>}

      <section className="jury-card">
        <div className="jury-section-title">
          <div>
            <h3>Assign Jury Member</h3>
            <p>Connect a jury member to a hackathon round.</p>
          </div>
          <UserPlus size={21} />
        </div>

        <form onSubmit={handleAssignJury}>
          <div className="jury-form-grid">
            <label>
              Hackathon ID
              <input
                value={hackathonId}
                onChange={(event) => setHackathonId(event.target.value)}
                placeholder="Enter Hackathon UUID"
                required
              />
            </label>

            <label>
              Round ID
              <input
                value={roundId}
                onChange={(event) => setRoundId(event.target.value)}
                placeholder="Enter Round UUID"
                required
              />
            </label>

            <label>
              Jury User ID
              <input
                value={juryUserId}
                onChange={(event) => setJuryUserId(event.target.value)}
                placeholder="Enter Jury User UUID"
                required
              />
            </label>

            <label>
              Team ID (Optional)
              <input
                value={teamId}
                onChange={(event) => setTeamId(event.target.value)}
                placeholder="Enter Team UUID"
              />
            </label>
          </div>

          <button
            type="submit"
            className="jury-primary-button"
            disabled={loading}
          >
            <UserPlus size={17} />
            Assign Jury
          </button>
        </form>
      </section>

      <section className="jury-card">
        <div className="jury-section-title">
          <div>
            <h3>View Jury Assignments</h3>
            <p>Find assignments using a jury member's user ID.</p>
          </div>
          <ClipboardList size={21} />
        </div>

        <div className="jury-search">
          <input
            value={searchJuryId}
            onChange={(event) => setSearchJuryId(event.target.value)}
            placeholder="Enter Jury User UUID"
          />

          <button onClick={loadAssignments} disabled={loading}>
            <RefreshCw size={16} />
            Load Assignments
          </button>
        </div>

        <div className="jury-table-wrapper">
          <table className="jury-table">
            <thead>
              <tr>
                <th>Assignment ID</th>
                <th>Hackathon ID</th>
                <th>Round ID</th>
                <th>Jury User ID</th>
                <th>Team ID</th>
                <th>Status</th>
              </tr>
            </thead>

            <tbody>
              {assignments.length === 0 ? (
                <tr>
                  <td colSpan={6} className="jury-empty-cell">
                    No assignments loaded.
                  </td>
                </tr>
              ) : (
                assignments.map((assignment) => (
                  <tr key={assignment.id}>
                    <td>{assignment.id}</td>
                    <td>{assignment.hackathonId}</td>
                    <td>{assignment.roundId}</td>
                    <td>{assignment.juryUserId}</td>
                    <td>{assignment.teamId || "All teams"}</td>
                    <td>
                      <span className="jury-status">
                        {assignment.assignmentStatus}
                      </span>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}

export default JuryManagement;
