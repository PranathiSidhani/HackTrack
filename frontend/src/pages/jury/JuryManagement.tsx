import { useEffect, useState } from "react";
import {
  Users,
  UserPlus,
  RefreshCw,
  ClipboardList,
  Mail,
  Phone,
} from "lucide-react";

import { assignJury } from "../../services/member4Api";

import type { JuryAssignment } from "../../types/member4";

import {
  getOrganizerJuryMembers,
  registerJuryMember,
  getOrganizerJuryAssignments,
} from "../../services/organizerJuryService";

import type { JuryMember } from "../../services/organizerJuryService";

import "./JuryManagement.css";

import { getOrganizerHackathons } from "../../services/hackathonService";
import { getHackathonRounds } from "../../services/roundService";

import type { Hackathon } from "../../types/hackathons/hackathon";
import type { HackathonRound } from "../../types/rounds/round";

import { getHackathonTeams } from "../../services/teamService";
import type { Team } from "../../types/teams/team";

function JuryManagement() {
  const [members, setMembers] = useState<JuryMember[]>([]);

  const [assignments, setAssignments] = useState<JuryAssignment[]>([]);
  const [assignmentsLoading, setAssignmentsLoading] = useState(true);

  const [hackathons, setHackathons] = useState<Hackathon[]>([]);
  const [rounds, setRounds] = useState<HackathonRound[]>([]);
  const [allRounds, setAllRounds] = useState<HackathonRound[]>([]);
  const [allTeams, setAllTeams] = useState<Team[]>([]);
  const [roundsLoading, setRoundsLoading] = useState(false);

  const [teams, setTeams] = useState<Team[]>([]);
  const [teamsLoading, setTeamsLoading] = useState(false);

  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [phoneNumber, setPhoneNumber] = useState("");

  const [hackathonId, setHackathonId] = useState("");
  const [roundId, setRoundId] = useState("");
  useEffect(() => {
    if (!hackathonId) {
      setRounds([]);
      setRoundId("");
      return;
    }

    const loadRounds = async () => {
      setRoundsLoading(true);

      try {
        const data = await getHackathonRounds(hackathonId);
        setRounds(data);
      } catch (error) {
        console.error("Failed to load hackathon rounds:", error);
        setRounds([]);
      } finally {
        setRoundsLoading(false);
      }
    };

    setRoundId("");
    loadRounds();
  }, [hackathonId]);

  useEffect(() => {
    if (!hackathonId) {
      setTeams([]);
      setTeamId("");
      return;
    }

    const loadTeams = async () => {
      setTeamsLoading(true);

      try {
        const data = await getHackathonTeams(hackathonId);
        setTeams(data);
      } catch (error) {
        console.error("Failed to load hackathon teams:", error);
        setTeams([]);
      } finally {
        setTeamsLoading(false);
      }
    };

    setTeamId("");
    loadTeams();
  }, [hackathonId]);
  const [juryUserId, setJuryUserId] = useState("");
  const [teamId, setTeamId] = useState("");

  const [loading, setLoading] = useState(false);
  const [rosterLoading, setRosterLoading] = useState(true);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  const loadMembers = async () => {
    try {
      setRosterLoading(true);
      const data = await getOrganizerJuryMembers();
      setMembers(data);
    } catch {
      setError("Unable to load your registered jury members.");
    } finally {
      setRosterLoading(false);
    }
  };

  const loadAssignments = async () => {
    try {
      setAssignmentsLoading(true);
      const data = await getOrganizerJuryAssignments();
      setAssignments(data);
    } catch (error) {
      console.error("Failed to load jury assignments:", error);
      setError("Unable to load jury assignments.");
    } finally {
      setAssignmentsLoading(false);
    }
  };

  useEffect(() => {
    void loadMembers();
  }, []);

  useEffect(() => {
    void loadAssignments();
  }, []);

  useEffect(() => {
    const loadHackathons = async () => {
      try {
        const data = await getOrganizerHackathons();
        setHackathons(data);
      } catch (error) {
        console.error("Failed to load organizer hackathons:", error);
      }
    };

    loadHackathons();
  }, []);

  useEffect(() => {
    if (hackathons.length === 0) {
      setAllRounds([]);
      setAllTeams([]);
      return;
    }

    const loadAllLookupData = async () => {
      const roundResults = await Promise.all(
        hackathons.map(async (hackathon) => {
          try {
            return await getHackathonRounds(hackathon.id);
          } catch (error) {
            console.error(
              `Failed to load rounds for ${hackathon.title}:`,
              error,
            );
            return [];
          }
        }),
      );

      const teamResults = await Promise.all(
        hackathons.map(async (hackathon) => {
          try {
            return await getHackathonTeams(hackathon.id);
          } catch (error) {
            console.error(
              `Failed to load teams for ${hackathon.title}:`,
              error,
            );
            return [];
          }
        }),
      );

      setAllRounds(roundResults.flat());
      setAllTeams(teamResults.flat());
    };

    void loadAllLookupData();
  }, [hackathons]);

  const handleRegisterJury = async (
    event: React.FormEvent<HTMLFormElement>,
  ) => {
    event.preventDefault();

    try {
      setLoading(true);
      setError("");
      setMessage("");

      const member = await registerJuryMember({
        fullName: fullName.trim(),
        email: email.trim(),
        phoneNumber: phoneNumber.trim() || undefined,
      });

      setMembers((current) => [
        member,
        ...current.filter((item) => item.id !== member.id),
      ]);

      setFullName("");
      setEmail("");
      setPhoneNumber("");

      setMessage(
        "Jury account created. The member should check their email for the password setup link. If it does not arrive, they can use Forgot Password.",
      );
    } catch (err: any) {
      setError(
        err?.response?.data?.message ||
          "Unable to register jury member. Please check the details.",
      );
    } finally {
      setLoading(false);
    }
  };

  const handleAssignJury = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    if (!hackathonId.trim() || !roundId.trim() || !juryUserId) {
      setError("Hackathon, round and jury member are required.");
      return;
    }

    try {
      setLoading(true);
      setError("");
      setMessage("");

      await assignJury(
        hackathonId.trim(),
        roundId.trim(),
        juryUserId,
        teamId.trim() || undefined,
      );

      setMessage("Jury member assigned successfully.");
      setRoundId("");
      setJuryUserId("");
      setTeamId("");
    } catch (err: any) {
      setError(
        err?.response?.data?.message ||
          "Unable to assign jury member. Please verify the details.",
      );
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
          <p>Register jury members and assign them to your hackathon rounds.</p>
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
            <h3>Register Jury Member</h3>
            <p>
              Create a jury account. The member will receive a password setup
              link by email.
            </p>
          </div>
          <UserPlus size={21} />
        </div>

        <form onSubmit={handleRegisterJury}>
          <div className="jury-form-grid">
            <label>
              Full Name *
              <input
                value={fullName}
                onChange={(event) => setFullName(event.target.value)}
                placeholder="Enter full name"
                maxLength={150}
                required
              />
            </label>

            <label>
              Email Address *
              <input
                type="email"
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                placeholder="jury@example.com"
                maxLength={255}
                required
              />
            </label>

            <label>
              Phone Number
              <input
                type="tel"
                value={phoneNumber}
                onChange={(event) => setPhoneNumber(event.target.value)}
                placeholder="Enter phone number"
                maxLength={20}
              />
            </label>
          </div>

          <button
            type="submit"
            className="jury-primary-button"
            disabled={loading}
          >
            <UserPlus size={17} />
            Register Jury Member
          </button>
        </form>
      </section>

      <section className="jury-card">
        <div className="jury-section-title">
          <div>
            <h3>Registered Jury Members</h3>
            <p>Jury members registered under your organizer account.</p>
          </div>

          <button type="button" onClick={loadMembers} disabled={rosterLoading}>
            <RefreshCw size={16} />
            Refresh
          </button>
        </div>

        <div className="jury-table-wrapper">
          <table className="jury-table">
            <thead>
              <tr>
                <th>Name</th>
                <th>Email</th>
                <th>Phone</th>
                <th>Registered On</th>
                <th>Jury User ID</th>
              </tr>
            </thead>

            <tbody>
              {rosterLoading ? (
                <tr>
                  <td colSpan={5} className="jury-empty-cell">
                    Loading jury members...
                  </td>
                </tr>
              ) : members.length === 0 ? (
                <tr>
                  <td colSpan={5} className="jury-empty-cell">
                    No jury members registered yet.
                  </td>
                </tr>
              ) : (
                members.map((member) => (
                  <tr key={member.id}>
                    <td>{member.fullName}</td>
                    <td>
                      <span className="jury-contact">
                        <Mail size={14} />
                        {member.email}
                      </span>
                    </td>
                    <td>
                      <span className="jury-contact">
                        <Phone size={14} />
                        {member.phoneNumber || "Not provided"}
                      </span>
                    </td>
                    <td>
                      {new Date(member.registeredAt).toLocaleDateString()}
                    </td>
                    <td className="jury-id-cell">{member.id}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>

      <section className="jury-card">
        <div className="jury-section-title">
          <div>
            <h3>Assign Jury Member</h3>
            <p>
              Assign one of your registered jury members to a hackathon round.
            </p>
          </div>
          <ClipboardList size={21} />
        </div>

        <form onSubmit={handleAssignJury}>
          <div className="jury-form-grid">
            <label>
              Hackathon *
              <select
                value={hackathonId}
                onChange={(event) => setHackathonId(event.target.value)}
                required
              >
                <option value="">Select a hackathon</option>

                {hackathons.map((hackathon) => (
                  <option key={hackathon.id} value={hackathon.id}>
                    {hackathon.title} ({hackathon.status})
                  </option>
                ))}
              </select>
            </label>

            <label>
              Round *
              <select
                value={roundId}
                onChange={(event) => setRoundId(event.target.value)}
                required
                disabled={!hackathonId || roundsLoading || rounds.length === 0}
              >
                <option value="">
                  {!hackathonId
                    ? "Select a hackathon first"
                    : roundsLoading
                      ? "Loading rounds..."
                      : rounds.length === 0
                        ? "No rounds available"
                        : "Select a round"}
                </option>

                {rounds.map((round) => (
                  <option key={round.id} value={round.id}>
                    Round {round.roundNumber}: {round.name} ({round.status})
                  </option>
                ))}
              </select>
            </label>

            <label>
              Jury Member *
              <select
                value={juryUserId}
                onChange={(event) => setJuryUserId(event.target.value)}
                required
              >
                <option value="">Select a registered jury member</option>

                {members.map((member) => (
                  <option key={member.id} value={member.id}>
                    {member.fullName} ({member.email})
                  </option>
                ))}
              </select>
            </label>

            <label>
              Team (Optional)
              <select
                value={teamId}
                onChange={(event) => setTeamId(event.target.value)}
                disabled={!hackathonId || teamsLoading || teams.length === 0}
              >
                <option value="">
                  {!hackathonId
                    ? "Select a hackathon first"
                    : teamsLoading
                      ? "Loading teams..."
                      : teams.length === 0
                        ? "No teams available"
                        : "All teams (no specific team)"}
                </option>

                {teams.map((team) => (
                  <option key={team.id} value={team.id}>
                    {team.teamName}
                  </option>
                ))}
              </select>
            </label>
          </div>

          <button
            type="submit"
            className="jury-primary-button"
            disabled={
              loading ||
              rosterLoading ||
              roundsLoading ||
              teamsLoading ||
              members.length === 0 ||
              hackathons.length === 0
            }
          >
            <UserPlus size={17} />
            Assign Jury
          </button>

          {members.length === 0 && !rosterLoading && (
            <p className="jury-hint">
              Register a jury member before creating an assignment.
            </p>
          )}

          {hackathons.length === 0 && (
            <p className="jury-hint">No organizer hackathons are available.</p>
          )}
        </form>
      </section>
      <section className="jury-card">
        <div className="jury-section-title">
          <div>
            <h3>Jury Assignment Overview</h3>
            <p>View jury assignments across your hackathons.</p>
          </div>

          <button
            type="button"
            onClick={loadAssignments}
            disabled={assignmentsLoading}
          >
            <RefreshCw size={16} />
            Refresh
          </button>
        </div>

        <div className="jury-table-wrapper">
          <table className="jury-table">
            <thead>
              <tr>
                <th>Hackathon</th>
                <th>Round</th>
                <th>Jury Member</th>
                <th>Team</th>
                <th>Status</th>
              </tr>
            </thead>

            <tbody>
              {assignmentsLoading ? (
                <tr>
                  <td colSpan={5} className="jury-empty-cell">
                    Loading assignments...
                  </td>
                </tr>
              ) : assignments.length === 0 ? (
                <tr>
                  <td colSpan={5} className="jury-empty-cell">
                    No jury assignments found.
                  </td>
                </tr>
              ) : (
                assignments.map((assignment) => {
                  const hackathon = hackathons.find(
                    (item) => item.id === assignment.hackathonId,
                  );

                  const member = members.find(
                    (item) => item.id === assignment.juryUserId,
                  );

                  const round = allRounds.find(
                    (item) => item.id === assignment.roundId,
                  );

                  const team = allTeams.find(
                    (item) => item.id === assignment.teamId,
                  );

                  return (
                    <tr key={assignment.id}>
                      <td>{hackathon?.title || assignment.hackathonId}</td>
                      <td>
                        {round
                          ? `Round ${round.roundNumber}: ${round.name}`
                          : assignment.roundId}
                      </td>
                      <td>{member?.fullName || assignment.juryUserId}</td>
                      <td>
                        {assignment.teamId
                          ? team?.teamName || assignment.teamId
                          : "All teams"}
                      </td>
                      <td>{assignment.assignmentStatus}</td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}

export default JuryManagement;
