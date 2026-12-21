
import { useState } from "react";
import { getPublishedHackathonResults } from "../../services/member4Api";
import type { HackathonResult } from "../../types/member4";
import "./ResultsManagement.css";

function JuryResults() {
  const [hackathonId, setHackathonId] = useState("");
  const [results, setResults] = useState<HackathonResult[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const loadResults = async () => {
    if (!hackathonId.trim()) {
      setError("Enter a hackathon ID.");
      return;
    }

    try {
      setLoading(true);
      setError("");

      const data = await getPublishedHackathonResults(
        hackathonId.trim()
      );

      setResults(data);
    } catch {
      setError("Unable to load published results. Check the hackathon ID.");
      setResults([]);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="results-page">
      <div className="results-header">
        <div>
          <h2>Published Results</h2>
          <p>View final hackathon rankings and team scores.</p>
        </div>
      </div>

      {error && <div className="results-error">{error}</div>}

      <section className="results-card">
        <h3>Find Hackathon Results</h3>

        <div className="results-form-grid">
          <div className="results-field">
            <label>Hackathon ID</label>
            <input
              value={hackathonId}
              onChange={(event) => setHackathonId(event.target.value)}
              placeholder="Enter hackathon UUID"
            />
          </div>
        </div>

        <button
          className="primary-button"
          onClick={loadResults}
          disabled={loading}
        >
          {loading ? "Loading..." : "Load Published Results"}
        </button>
      </section>

      <section className="results-card">
        <div className="results-section-heading">
          <div>
            <h3>Final Rankings</h3>
            <p>Only published results are displayed.</p>
          </div>

          <span className="results-count">
            {results.length} results
          </span>
        </div>

        {results.length === 0 ? (
          <div className="results-empty">
            No published results loaded.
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
                </tr>
              </thead>

              <tbody>
                {results
                  .slice()
                  .sort(
                    (a, b) =>
                      (a.finalRank ?? Number.MAX_SAFE_INTEGER) -
                      (b.finalRank ?? Number.MAX_SAFE_INTEGER)
                  )
                  .map((result) => (
                    <tr key={result.id}>
                      <td>{result.finalRank ?? "—"}</td>
                      <td className="results-id">{result.teamId}</td>
                      <td className="results-id">{result.roundId}</td>
                      <td>{result.finalScore?.toFixed(2) ?? "—"}</td>
                      <td>
                        <span className="results-status status-published">
                          PUBLISHED
                        </span>
                      </td>
                    </tr>
                  ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}

export default JuryResults;
