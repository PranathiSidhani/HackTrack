
import { useState } from "react";
import {
  ClipboardCheck,
  RefreshCw,
  Send,
  Star,
} from "lucide-react";

import {
  getEvaluationCriteria,
  submitEvaluation,
} from "../../services/member4Api";

import type {
  EvaluationCriterion,
} from "../../types/member4";

import "./JuryEvaluation.css";

interface ScoreForm {
  criterionId: string;
  score: string;
  comments: string;
}

function JuryEvaluation() {
  const [juryAssignmentId, setJuryAssignmentId] = useState("");
  const [submissionId, setSubmissionId] = useState("");
  const [frameworkId, setFrameworkId] = useState("");
  const [feedback, setFeedback] = useState("");

  const [criteria, setCriteria] = useState<EvaluationCriterion[]>([]);
  const [scores, setScores] = useState<ScoreForm[]>([]);

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  const loadCriteria = async () => {
    if (!frameworkId.trim()) {
      setError("Enter an Evaluation Framework ID.");
      return;
    }

    try {
      setLoading(true);
      setError("");
      setMessage("");

      const data = await getEvaluationCriteria(frameworkId.trim());

      setCriteria(data);
      setScores(
        data.map((criterion) => ({
          criterionId: criterion.id,
          score: "",
          comments: "",
        }))
      );

      if (data.length === 0) {
        setError("No evaluation criteria found for this framework.");
      }
    } catch {
      setError("Unable to load evaluation criteria.");
    } finally {
      setLoading(false);
    }
  };

  const updateScore = (
    criterionId: string,
    field: "score" | "comments",
    value: string
  ) => {
    setScores((previous) =>
      previous.map((item) =>
        item.criterionId === criterionId
          ? { ...item, [field]: value }
          : item
      )
    );
  };

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    if (
      !juryAssignmentId.trim() ||
      !submissionId.trim() ||
      !frameworkId.trim()
    ) {
      setError("All three IDs are required.");
      return;
    }

    if (criteria.length === 0 || scores.length !== criteria.length) {
      setError("Load the evaluation criteria before submitting.");
      return;
    }

    const preparedScores = scores.map((item) => ({
      criterionId: item.criterionId,
      score: Number(item.score),
      comments: item.comments.trim() || null,
    }));

    const invalidScore = preparedScores.some((item) => {
      const criterion = criteria.find(
        (current) => current.id === item.criterionId
      );

      return (
        !criterion ||
        item.score < 0 ||
        !Number.isFinite(item.score) ||
        item.score > criterion.maxMarks
      );
    });

    if (scores.some((item) => item.score.trim() === "") || invalidScore) {
      setError("Enter a valid score for every criterion within its maximum marks.");
      return;
    }

    try {
      setLoading(true);
      setError("");
      setMessage("");

      const result = await submitEvaluation(
        juryAssignmentId.trim(),
        submissionId.trim(),
        frameworkId.trim(),
        feedback,
        preparedScores
      );

      setMessage(
        `Evaluation submitted successfully. Weighted total: ${result.totalScore ?? 0}%`
      );

      setFeedback("");
      setScores(
        criteria.map((criterion) => ({
          criterionId: criterion.id,
          score: "",
          comments: "",
        }))
      );
    } catch {
      setError(
        "Unable to submit evaluation. Check the IDs, assignment status, framework status, and whether an evaluation was already submitted."
      );
    } finally {
      setLoading(false);
    }
  };

  const totalWeight = criteria.reduce(
    (total, criterion) => total + criterion.weightPercentage,
    0
  );

  return (
    <div className="jury-evaluation-page">
      <section className="jury-evaluation-heading">
        <div>
          <p className="jury-evaluation-eyebrow">JURY PANEL</p>
          <h2>Evaluation & Scoring</h2>
          <p>
            Review submissions and score projects using the assigned evaluation
            framework.
          </p>
        </div>

        <div className="jury-evaluation-heading-icon">
          <ClipboardCheck size={27} />
        </div>
      </section>

      {error && <div className="jury-evaluation-alert error">{error}</div>}
      {message && <div className="jury-evaluation-alert success">{message}</div>}

      <section className="jury-evaluation-card">
        <div className="jury-evaluation-section-title">
          <div>
            <h3>Evaluation Details</h3>
            <p>Enter the IDs associated with your assigned submission.</p>
          </div>
        </div>

        <div className="jury-evaluation-form-grid">
          <label>
            Jury Assignment ID
            <input
              value={juryAssignmentId}
              onChange={(event) => setJuryAssignmentId(event.target.value)}
              placeholder="Enter Jury Assignment UUID"
            />
          </label>

          <label>
            Submission ID
            <input
              value={submissionId}
              onChange={(event) => setSubmissionId(event.target.value)}
              placeholder="Enter Submission UUID"
            />
          </label>

          <label>
            Evaluation Framework ID
            <input
              value={frameworkId}
              onChange={(event) => setFrameworkId(event.target.value)}
              placeholder="Enter Framework UUID"
            />
          </label>
        </div>

        <button
          type="button"
          className="jury-evaluation-load-button"
          onClick={loadCriteria}
          disabled={loading}
        >
          <RefreshCw size={16} />
          Load Criteria
        </button>
      </section>

      {criteria.length > 0 && (
        <form onSubmit={handleSubmit}>
          <section className="jury-evaluation-card">
            <div className="jury-evaluation-section-title">
              <div>
                <h3>Scoring Criteria</h3>
                <p>
                  {criteria.length} criteria configured · Total weight:{" "}
                  {totalWeight}%
                </p>
              </div>
              <Star size={21} />
            </div>

            {criteria.map((criterion) => {
              const currentScore = scores.find(
                (item) => item.criterionId === criterion.id
              );

              return (
                <div className="jury-criterion-card" key={criterion.id}>
                  <div className="jury-criterion-header">
                    <div>
                      <h4>{criterion.criterionName}</h4>
                      <p>{criterion.description || "No description provided."}</p>
                    </div>

                    <span>{criterion.weightPercentage}% weight</span>
                  </div>

                  <div className="jury-criterion-inputs">
                    <label>
                      Score (Max: {criterion.maxMarks})
                      <input
                        type="number"
                        min="0"
                        max={criterion.maxMarks}
                        step="0.01"
                        required
                        value={currentScore?.score ?? ""}
                        onChange={(event) =>
                          updateScore(
                            criterion.id,
                            "score",
                            event.target.value
                          )
                        }
                        placeholder={`0 - ${criterion.maxMarks}`}
                      />
                    </label>

                    <label>
                      Comments
                      <input
                        value={currentScore?.comments ?? ""}
                        onChange={(event) =>
                          updateScore(
                            criterion.id,
                            "comments",
                            event.target.value
                          )
                        }
                        placeholder="Add comments for this criterion"
                      />
                    </label>
                  </div>
                </div>
              );
            })}
          </section>

          <section className="jury-evaluation-card">
            <div className="jury-evaluation-section-title">
              <div>
                <h3>Overall Feedback</h3>
                <p>Provide your final comments about the submission.</p>
              </div>
            </div>

            <textarea
              className="jury-evaluation-feedback"
              value={feedback}
              onChange={(event) => setFeedback(event.target.value)}
              placeholder="Enter overall feedback..."
              rows={5}
            />

            <button
              type="submit"
              className="jury-evaluation-submit-button"
              disabled={loading}
            >
              <Send size={16} />
              {loading ? "Submitting..." : "Submit Evaluation"}
            </button>
          </section>
        </form>
      )}
    </div>
  );
}

export default JuryEvaluation;
