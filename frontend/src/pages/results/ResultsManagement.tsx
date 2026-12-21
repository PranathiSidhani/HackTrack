
import { useState } from "react";
import {
  getHackathonResults,
  calculateRankings,
  approveResult,
  publishResult,
  createAward,
  getHackathonAwards,
} from "../../services/member4Api";

import type {
  HackathonResult,
  Award,
} from "../../types/member4";

import "./ResultsManagement.css";

function ResultsManagement() {
  const [hackathonId, setHackathonId] = useState("");
  const [frameworkId, setFrameworkId] = useState("");

  const [results, setResults] = useState<HackathonResult[]>([]);
  const [awards, setAwards] = useState<Award[]>([]);

  const [teamId, setTeamId] = useState("");
  const [awardName, setAwardName] = useState("");
  const [awardDescription, setAwardDescription] = useState("");

  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  const loadResults = async () => {
    if (!hackathonId.trim()) {
      setError("Enter a hackathon ID.");
      return;
    }

    try {
      setLoading(true);
      setError("");
      const data = await getHackathonResults(hackathonId.trim());
      setResults(data);
    } catch (err) {
      setError("Unable to load results. Check the hackathon ID.");
    } finally {
      setLoading(false);
    }
  };

  const loadAwards = async () => {
    if (!hackathonId.trim()) {
      setError("Enter a hackathon ID.");
      return;
    }

    try {
      setLoading(true);
      setError("");
      const data = await getHackathonAwards(hackathonId.trim());
      setAwards(data);
    } catch (err) {
      setError("Unable to load awards.");
    } finally {
      setLoading(false);
    }
  };

  const handleCalculateRankings = async () => {
    if (!frameworkId.trim()) {
      setError("Enter an evaluation framework ID.");
      return;
    }

    try {
      setLoading(true);
      setError("");
      setMessage("");

      await calculateRankings(frameworkId.trim());

      setMessage("Rankings calculated successfully.");

      if (hackathonId.trim()) {
        const data = await getHackathonResults(hackathonId.trim());
        setResults(data);
      }
    } catch (err) {
      setError("Unable to calculate rankings. Check the framework ID and ensure submitted evaluations exist.");
    } finally {
      setLoading(false);
    }
  };

  const handleApprove = async (resultId: string) => {
    try {
      setLoading(true);
      setError("");
      await approveResult(resultId);
      setMessage("Result approved successfully.");
      await loadResults();
    } catch (err) {
      setError("Unable to approve result. Only pending results can be approved.");
    } finally {
      setLoading(false);
    }
  };

  const handlePublish = async (resultId: string) => {
    try {
      setLoading(true);
      setError("");
      await publishResult(resultId);
      setMessage("Result published successfully.");
      await loadResults();
    } catch (err) {
      setError("Unable to publish result. Approve the result first.");
    } finally {
      setLoading(false);
    }
  };

  const handleCreateAward = async (
    event: React.FormEvent<HTMLFormElement>
  ) => {
    event.preventDefault();

    if (!hackathonId.trim() || !teamId.trim() || !awardName.trim()) {
      setError("Hackathon ID, team ID and award name are required.");
      return;
    }

    try {
      setLoading(true);
      setError("");
      setMessage("");

      await createAward({
        hackathonId: hackathonId.trim(),
        teamId: teamId.trim(),
        awardName: awardName.trim(),
        awardDescription: awardDescription.trim() || null,
      });

      setMessage("Award created successfully.");
      setTeamId("");
      setAwardName("");
      setAwardDescription("");

      await loadAwards();
    } catch (err) {
      setError("Unable to create award. It may already exist for this team.");
    } finally {
      setLoading(false);
    }
  };

  const getStatusClass = (status: string) => {
    switch (status.toUpperCase()) {
      case "PUBLISHED":
        return "status-published";
      case "APPROVED":
        return "status-approved";
      default:
        return "status-pending";
    }
  };

  return (
    <div className="results-page">
      <div className="results-header">
        <div>
          <h2>Results & Rankings</h2>
          <p>Calculate rankings, approve results and publish final standings.</p>
        </div>
      </div>

      {message && <div className="results-message">{message}</div>}
      {error && <div className="results-error">{error}</div>}

      <section className="results-card">
        <h3>Hackathon Selection</h3>

        <div className="results-form-grid">
          <div className="results-field">
            <label>Hackathon ID</label>
            <input
              value={hackathonId}
              onChange={(event) => setHackathonId(event.target.value)}
              placeholder="Enter hackathon UUID"
            />
          </div>

          <div className="results-field">
            <label>Evaluation Framework ID</label>
            <input
              value={frameworkId}
              onChange={(event) => setFrameworkId(event.target.value)}
              placeholder="Enter framework UUID"
            />
          </div>
        </div>

        <div className="results-actions">
          <button onClick={loadResults} disabled={loading}>
            Load Results
          </button>

          <button
            className="primary-button"
            onClick={handleCalculateRankings}
            disabled={loading}
          >
            Calculate Rankings
          </button>
        </div>
      </section>

      <section className="results-card">
        <div className="results-section-heading">
          <div>
            <h3>Team Rankings</h3>
            <p>Review scores and manage result publication.</p>
          </div>

          <span className="results-count">{results.length} results</span>
        </div>

        {results.length === 0 ? (
          <div className="results-empty">
            No results loaded. Enter a hackathon ID and select Load Results.
          </div>
        ) : (
          <div className="results-table-wrapper">
            <table className="results-table">
              <thead>
                <tr>
                  <th>Rank</th>
                  <th>Team ID</th>
                  <th>Round ID</th>
                  <th>Final Score</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>

              <tbody>
                {results.map((result) => (
                  <tr key={result.id}>
                    <td>
                      {result.finalRank ?? "—"}
                    </td>

                    <td className="results-id">
                      {result.teamId}
                    </td>

                    <td className="results-id">
                      {result.roundId}
                    </td>

                    <td>
                      {result.finalScore?.toFixed(2) ?? "—"}
                    </td>

                    <td>
                      <span
                        className={`results-status ${getStatusClass(
                          result.qualificationStatus
                        )}`}
                      >
                        {result.qualificationStatus}
                      </span>
                    </td>

                    <td>
                      <div className="results-row-actions">
                        {result.qualificationStatus.toUpperCase() ===
                          "PENDING" && (
                          <button
                            onClick={() => handleApprove(result.id)}
                            disabled={loading}
                          >
                            Approve
                          </button>
                        )}

                        {result.qualificationStatus.toUpperCase() ===
                          "APPROVED" && (
                          <button
                            className="primary-button"
                            onClick={() => handlePublish(result.id)}
                            disabled={loading}
                          >
                            Publish
                          </button>
                        )}

                        {result.qualificationStatus.toUpperCase() ===
                          "PUBLISHED" && (
                          <span className="published-label">
                            Published
                          </span>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <section className="results-card">
        <div className="results-section-heading">
          <div>
            <h3>Awards Management</h3>
            <p>Create awards and associate them with participating teams.</p>
          </div>

          <button onClick={loadAwards} disabled={loading}>
            Load Awards
          </button>
        </div>

        <form onSubmit={handleCreateAward}>
          <div className="results-form-grid">
            <div className="results-field">
              <label>Team ID</label>
              <input
                value={teamId}
                onChange={(event) => setTeamId(event.target.value)}
                placeholder="Enter team UUID"
              />
            </div>

            <div className="results-field">
              <label>Award Name</label>
              <input
                value={awardName}
                onChange={(event) => setAwardName(event.target.value)}
                placeholder="e.g. First Prize"
              />
            </div>

            <div className="results-field results-full-width">
              <label>Award Description</label>
              <textarea
                value={awardDescription}
                onChange={(event) =>
                  setAwardDescription(event.target.value)
                }
                placeholder="Enter award description"
                rows={3}
              />
            </div>
          </div>

          <button
            type="submit"
            className="primary-button"
            disabled={loading}
          >
            Create Award
          </button>
        </form>

        <div className="awards-list">
          <h4>Existing Awards</h4>

          {awards.length === 0 ? (
            <div className="results-empty">No awards loaded.</div>
          ) : (
            awards.map((award) => (
              <div className="award-item" key={award.id}>
                <div>
                  <strong>{award.awardName}</strong>
                  <p>{award.awardDescription || "No description"}</p>
                  <small>Team ID: {award.teamId}</small>
                </div>
              </div>
            ))
          )}
        </div>
      </section>
    </div>
  );
}

export default ResultsManagement;
