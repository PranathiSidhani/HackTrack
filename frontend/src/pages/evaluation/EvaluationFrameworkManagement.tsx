
import { useState } from "react";
import {
  ClipboardList,
  Plus,
  RefreshCw,
  CheckCircle,
  Save,
} from "lucide-react";

import {
  createEvaluationFramework,
  activateEvaluationFramework,
  getEvaluationFrameworks,
  getEvaluationCriteria,
  saveEvaluationCriteria,
} from "../../services/member4Api";

import type {
  EvaluationFramework,
  EvaluationCriterion,
} from "../../types/member4";

import "./EvaluationFrameworkManagement.css";

interface CriterionForm {
  criterionName: string;
  description: string;
  maxMarks: string;
  weightPercentage: string;
}

const emptyCriterion: CriterionForm = {
  criterionName: "",
  description: "",
  maxMarks: "10",
  weightPercentage: "0",
};

function EvaluationFrameworkManagement() {
  const [hackathonId, setHackathonId] = useState("");
  const [roundId, setRoundId] = useState("");
  const [frameworkName, setFrameworkName] = useState("");
  const [evaluationMethod, setEvaluationMethod] = useState("WEIGHTED");
  const [aggregationMethod, setAggregationMethod] = useState("AVERAGE");

  const [frameworks, setFrameworks] = useState<EvaluationFramework[]>([]);
  const [selectedFramework, setSelectedFramework] = useState("");
  const [criteria, setCriteria] = useState<EvaluationCriterion[]>([]);
  const [newCriteria, setNewCriteria] = useState<CriterionForm[]>([
    { ...emptyCriterion },
  ]);

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  const loadFrameworks = async () => {
    if (!hackathonId.trim()) {
      setError("Enter a Hackathon ID first.");
      return;
    }

    try {
      setLoading(true);
      setError("");
      setMessage("");

      const data = await getEvaluationFrameworks(hackathonId.trim());
      setFrameworks(data);
      setCriteria([]);
      setSelectedFramework("");
    } catch {
      setError("Unable to load evaluation frameworks.");
    } finally {
      setLoading(false);
    }
  };

  const handleCreateFramework = async (
    event: React.FormEvent<HTMLFormElement>
  ) => {
    event.preventDefault();

    if (!hackathonId.trim() || !roundId.trim() || !frameworkName.trim()) {
      setError("Hackathon ID, Round ID and Framework Name are required.");
      return;
    }

    try {
      setLoading(true);
      setError("");
      setMessage("");

      await createEvaluationFramework({
        hackathonId: hackathonId.trim(),
        roundId: roundId.trim(),
        frameworkName: frameworkName.trim(),
        evaluationMethod,
        aggregationMethod,
      });

      setFrameworkName("");
      setMessage("Evaluation framework created successfully.");
      await loadFrameworks();
    } catch {
      setError("Unable to create evaluation framework.");
    } finally {
      setLoading(false);
    }
  };

  const loadCriteria = async (frameworkId: string) => {
    try {
      setLoading(true);
      setError("");
      setMessage("");

      const data = await getEvaluationCriteria(frameworkId);
      setSelectedFramework(frameworkId);
      setCriteria(data);
    } catch {
      setError("Unable to load evaluation criteria.");
    } finally {
      setLoading(false);
    }
  };

  const handleCriterionChange = (
    index: number,
    field: keyof CriterionForm,
    value: string
  ) => {
    setNewCriteria((previous) =>
      previous.map((criterion, currentIndex) =>
        currentIndex === index
          ? { ...criterion, [field]: value }
          : criterion
      )
    );
  };

  const addCriterionRow = () => {
    setNewCriteria((previous) => [
      ...previous,
      { ...emptyCriterion },
    ]);
  };

  const removeCriterionRow = (index: number) => {
    setNewCriteria((previous) =>
      previous.filter((_, currentIndex) => currentIndex !== index)
    );
  };

  const handleSaveCriteria = async () => {
    if (!selectedFramework) {
      setError("Select a framework first.");
      return;
    }

    if (newCriteria.some((item) => !item.criterionName.trim())) {
      setError("Enter a name for every criterion.");
      return;
    }

    const preparedCriteria = newCriteria.map((item, index) => ({
      criterionName: item.criterionName.trim(),
      description: item.description.trim() || null,
      maxMarks: Number(item.maxMarks),
      weightPercentage: Number(item.weightPercentage),
      displayOrder: index + 1,
    }));

    if (
      preparedCriteria.some(
        (item) =>
          !Number.isFinite(item.maxMarks) ||
          item.maxMarks <= 0 ||
          !Number.isFinite(item.weightPercentage) ||
          item.weightPercentage < 0 ||
          item.weightPercentage > 100
      )
    ) {
      setError("Enter valid marks and weights between 0 and 100.");
      return;
    }

    const totalWeight = preparedCriteria.reduce(
      (total, item) => total + item.weightPercentage,
      0
    );

    if (Math.abs(totalWeight - 100) > 0.01) {
      setError(
        `Criterion weights must total 100%. Current total: ${totalWeight}%.`
      );
      return;
    }

    try {
      setLoading(true);
      setError("");
      setMessage("");

      const data = await saveEvaluationCriteria(
        selectedFramework,
        preparedCriteria
      );

      setCriteria(data);
      setNewCriteria([{ ...emptyCriterion }]);
      setMessage("Evaluation criteria saved successfully.");
    } catch {
      setError("Unable to save evaluation criteria.");
    } finally {
      setLoading(false);
    }
  };

  const handleActivateFramework = async (frameworkId: string) => {
    try {
      setLoading(true);
      setError("");
      setMessage("");

      await activateEvaluationFramework(frameworkId);
      setMessage("Evaluation framework activated successfully.");
      await loadFrameworks();
    } catch {
      setError("Unable to activate evaluation framework.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="evaluation-page">
      <section className="evaluation-heading">
        <div>
          <p className="evaluation-eyebrow">ORGANIZER PANEL</p>
          <h2>Evaluation Framework</h2>
          <p>
            Create scoring frameworks and define criteria for hackathon rounds.
          </p>
        </div>

        <div className="evaluation-heading-icon">
          <ClipboardList size={27} />
        </div>
      </section>

      {error && <div className="evaluation-alert error">{error}</div>}
      {message && <div className="evaluation-alert success">{message}</div>}

      <section className="evaluation-card">
        <div className="evaluation-section-title">
          <div>
            <h3>Hackathon Selection</h3>
            <p>Load existing evaluation frameworks.</p>
          </div>
        </div>

        <div className="evaluation-search">
          <input
            value={hackathonId}
            onChange={(event) => setHackathonId(event.target.value)}
            placeholder="Enter Hackathon UUID"
          />

          <button onClick={loadFrameworks} disabled={loading}>
            <RefreshCw size={16} />
            Load Frameworks
          </button>
        </div>
      </section>

      <section className="evaluation-card">
        <div className="evaluation-section-title">
          <div>
            <h3>Create Framework</h3>
            <p>Configure the evaluation method for a round.</p>
          </div>
          <Plus size={21} />
        </div>

        <form onSubmit={handleCreateFramework}>
          <div className="evaluation-form-grid">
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
              Framework Name
              <input
                value={frameworkName}
                onChange={(event) => setFrameworkName(event.target.value)}
                placeholder="Example: Final Round Evaluation"
                required
              />
            </label>

            <label>
              Evaluation Method
              <select
                value={evaluationMethod}
                onChange={(event) => setEvaluationMethod(event.target.value)}
              >
                <option value="WEIGHTED">Weighted</option>
                <option value="SIMPLE">Simple</option>
              </select>
            </label>

            <label>
              Aggregation Method
              <select
                value={aggregationMethod}
                onChange={(event) => setAggregationMethod(event.target.value)}
              >
                <option value="AVERAGE">Average</option>
                <option value="MEDIAN">Median</option>
                <option value="HIGHEST">Highest</option>
                <option value="LOWEST">Lowest</option>
              </select>
            </label>
          </div>

          <button
            type="submit"
            className="evaluation-primary-button"
            disabled={loading}
          >
            <Plus size={17} />
            Create Framework
          </button>
        </form>
      </section>

      <section className="evaluation-card">
        <div className="evaluation-section-title">
          <div>
            <h3>Evaluation Frameworks</h3>
            <p>{frameworks.length} framework(s) found.</p>
          </div>
        </div>

        {frameworks.length === 0 ? (
          <div className="evaluation-empty">
            No frameworks loaded. Enter a Hackathon ID above.
          </div>
        ) : (
          <div className="evaluation-table-wrapper">
            <table className="evaluation-table">
              <thead>
                <tr>
                  <th>Framework</th>
                  <th>Round ID</th>
                  <th>Method</th>
                  <th>Aggregation</th>
                  <th>Version</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>

              <tbody>
                {frameworks.map((framework) => (
                  <tr key={framework.id}>
                    <td>{framework.frameworkName}</td>
                    <td>{framework.roundId}</td>
                    <td>{framework.evaluationMethod}</td>
                    <td>{framework.aggregationMethod}</td>
                    <td>{framework.version}</td>
                    <td>
                      <span className="evaluation-status">
                        {framework.status}
                      </span>
                    </td>
                    <td>
                      <div className="evaluation-actions">
                        <button
                          type="button"
                          className="evaluation-view-button"
                          onClick={() => loadCriteria(framework.id)}
                          disabled={loading}
                        >
                          View Criteria
                        </button>

                        <button
                          type="button"
                          className="evaluation-activate-button"
                          onClick={() => handleActivateFramework(framework.id)}
                          disabled={loading || framework.status === "ACTIVE"}
                        >
                          <CheckCircle size={14} />
                          Activate
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {selectedFramework && (
        <>
          <section className="evaluation-card">
            <div className="evaluation-section-title">
              <div>
                <h3>Saved Criteria</h3>
                <p>{criteria.length} criterion/criteria configured.</p>
              </div>
            </div>

            {criteria.length === 0 ? (
              <div className="evaluation-empty">
                No saved criteria for this framework.
              </div>
            ) : (
              <div className="evaluation-table-wrapper">
                <table className="evaluation-table">
                  <thead>
                    <tr>
                      <th>Criterion</th>
                      <th>Description</th>
                      <th>Maximum Marks</th>
                      <th>Weight</th>
                      <th>Order</th>
                    </tr>
                  </thead>

                  <tbody>
                    {criteria.map((criterion) => (
                      <tr key={criterion.id}>
                        <td>{criterion.criterionName}</td>
                        <td>{criterion.description || "—"}</td>
                        <td>{criterion.maxMarks}</td>
                        <td>{criterion.weightPercentage}%</td>
                        <td>{criterion.displayOrder ?? "—"}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>

          <section className="evaluation-card">
            <div className="evaluation-section-title">
              <div>
                <h3>Add Evaluation Criteria</h3>
                <p>Configure weights totaling exactly 100%.</p>
              </div>
            </div>

            {newCriteria.map((criterion, index) => (
              <div className="criterion-form-row" key={index}>
                <label>
                  Criterion Name
                  <input
                    value={criterion.criterionName}
                    onChange={(event) =>
                      handleCriterionChange(
                        index,
                        "criterionName",
                        event.target.value
                      )
                    }
                    placeholder="Example: Innovation"
                  />
                </label>

                <label>
                  Description
                  <input
                    value={criterion.description}
                    onChange={(event) =>
                      handleCriterionChange(
                        index,
                        "description",
                        event.target.value
                      )
                    }
                    placeholder="Describe the criterion"
                  />
                </label>

                <label>
                  Max Marks
                  <input
                    type="number"
                    min="0.01"
                    step="0.01"
                    value={criterion.maxMarks}
                    onChange={(event) =>
                      handleCriterionChange(
                        index,
                        "maxMarks",
                        event.target.value
                      )
                    }
                  />
                </label>

                <label>
                  Weight (%)
                  <input
                    type="number"
                    min="0"
                    max="100"
                    step="0.01"
                    value={criterion.weightPercentage}
                    onChange={(event) =>
                      handleCriterionChange(
                        index,
                        "weightPercentage",
                        event.target.value
                      )
                    }
                  />
                </label>

                {newCriteria.length > 1 && (
                  <button
                    type="button"
                    className="criterion-remove-button"
                    onClick={() => removeCriterionRow(index)}
                  >
                    Remove
                  </button>
                )}
              </div>
            ))}

            <div className="evaluation-form-actions">
              <button
                type="button"
                className="evaluation-secondary-button"
                onClick={addCriterionRow}
                disabled={loading}
              >
                <Plus size={16} />
                Add Criterion
              </button>

              <button
                type="button"
                className="evaluation-primary-button"
                onClick={handleSaveCriteria}
                disabled={loading}
              >
                <Save size={16} />
                Save Criteria
              </button>
            </div>
          </section>
        </>
      )}
    </div>
  );
}

export default EvaluationFrameworkManagement;
