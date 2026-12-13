import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useNavigate, useParams } from "react-router-dom";
import { FileUp, Send, Save, ArrowLeft } from "lucide-react";

import { getHackathonRounds } from "../../services/roundService";
import {
  saveSubmissionDraft,
  submitProject,
  uploadSubmissionFile,
  getTeamSubmissions,
  getSubmissionFiles,
  downloadSubmissionFile,
} from "../../services/submissionService";

import type { HackathonRound } from "../../types/rounds/round";
import type { SubmissionFile } from "../../types/submissions/submission";

import "./SubmitProject.css";

interface SubmitProjectProps {
  studentId?: string;
  teamId?: string;
}

function SubmitProject({ studentId, teamId }: SubmitProjectProps) {
  const { hackathonId } = useParams<{ hackathonId: string }>();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [roundId, setRoundId] = useState("");
  const [projectTitle, setProjectTitle] = useState("");
  const [description, setDescription] = useState("");
  const [githubUrl, setGithubUrl] = useState("");
  const [demoUrl, setDemoUrl] = useState("");
  const [videoUrl, setVideoUrl] = useState("");
  const [selectedFiles, setSelectedFiles] = useState<File[]>([]);
  const [message, setMessage] = useState("");

  const {
    data: rounds = [],
    isLoading: roundsLoading,
    isError: roundsError,
  } = useQuery({
    queryKey: ["hackathon-rounds", hackathonId],
    queryFn: () => getHackathonRounds(hackathonId!),
    enabled: Boolean(hackathonId),
  });

  const { data: submissions = [], isLoading: submissionsLoading } = useQuery({
    queryKey: ["team-submissions", teamId],
    queryFn: () => getTeamSubmissions(teamId!),
    enabled: Boolean(teamId),
  });

  const existingSubmission = submissions.find(
    (submission) => submission.roundId === roundId,
  );

  const { data: attachedFiles = [] } = useQuery({
    queryKey: ["submission-files", existingSubmission?.id],
    queryFn: () => getSubmissionFiles(existingSubmission!.id, studentId!),
    enabled: Boolean(existingSubmission?.id && studentId),
  });

  const draftMutation = useMutation({
    mutationFn: async () => {
      const submission = await saveSubmissionDraft(teamId!, roundId, {
        studentId: studentId!,
        projectTitle: projectTitle.trim(),
        description: description.trim(),
        githubUrl: githubUrl.trim() || undefined,
        demoUrl: demoUrl.trim() || undefined,
        videoUrl: videoUrl.trim() || undefined,
      });

      for (const file of selectedFiles) {
        await uploadSubmissionFile(submission.id, studentId!, file);
      }

      return submission;
    },

    onSuccess: async () => {
      setMessage("Draft saved successfully.");
      setSelectedFiles([]);

      await queryClient.invalidateQueries({
        queryKey: ["team-submissions", teamId],
      });

      await queryClient.invalidateQueries({
        queryKey: ["submission-files"],
      });
    },

    onError: () => {
      setMessage("Unable to save the draft. Please try again.");
    },
  });

  const submitMutation = useMutation({
    mutationFn: async () => {
      // Save the latest form data before final submission.
      const submission = await saveSubmissionDraft(teamId!, roundId, {
        studentId: studentId!,
        projectTitle: projectTitle.trim(),
        description: description.trim(),
        githubUrl: githubUrl.trim() || undefined,
        demoUrl: demoUrl.trim() || undefined,
        videoUrl: videoUrl.trim() || undefined,
      });

      // Upload any newly selected files.
      for (const file of selectedFiles) {
        await uploadSubmissionFile(submission.id, studentId!, file);
      }

      // Submit the saved draft.
      return submitProject(submission.id, studentId!);
    },

    onSuccess: async () => {
      setMessage("Project submitted successfully.");
      setSelectedFiles([]);

      await queryClient.invalidateQueries({
        queryKey: ["team-submissions", teamId],
      });

      await queryClient.invalidateQueries({
        queryKey: ["submission-files"],
      });
    },

    onError: () => {
      setMessage(
        "Unable to submit the project. Please check the deadline and try again.",
      );
    },
  });

  const currentSubmission = existingSubmission;

  const handleFileChange = (files: FileList | null) => {
    if (!files) return;

    const allowedExtensions = [
      "pdf",
      "zip",
      "txt",
      "png",
      "jpg",
      "jpeg",
      "doc",
      "docx",
      "ppt",
      "pptx",
    ];

    const validFiles: File[] = [];

    for (const file of Array.from(files)) {
      const extension = file.name.split(".").pop()?.toLowerCase();

      if (!extension || !allowedExtensions.includes(extension)) {
        setMessage(`${file.name}: file type is not allowed.`);
        continue;
      }

      if (file.size > 10 * 1024 * 1024) {
        setMessage(`${file.name}: maximum file size is 10 MB.`);
        continue;
      }

      validFiles.push(file);
    }

    setSelectedFiles((previous) => [...previous, ...validFiles]);
  };

  const formatDate = (date: string | null) =>
    date
      ? new Date(date).toLocaleString("en-IN", {
          dateStyle: "medium",
          timeStyle: "short",
        })
      : "Not specified";

  const isSaving = draftMutation.isPending || submitMutation.isPending;

  return (
    <section className="submit-project-page">
      <button
        type="button"
        className="submission-back-button"
        onClick={() => navigate(-1)}
      >
        <ArrowLeft size={17} />
        Back
      </button>

      <div className="submission-heading">
        <span>HACKATHON SUBMISSION</span>
        <h1>Submit Your Project</h1>
        <p>Share your team's work for the selected hackathon round.</p>
      </div>

      {!studentId || !teamId || !hackathonId ? (
        <div className="submission-notice">
          Student, team, or hackathon information is not connected yet.
        </div>
      ) : roundsLoading || submissionsLoading ? (
        <div className="submission-notice">Loading submission details...</div>
      ) : roundsError ? (
        <div className="submission-notice">
          Unable to load hackathon rounds. Please try again later.
        </div>
      ) : rounds.length === 0 ? (
        <div className="submission-notice">
          No rounds have been created for this hackathon yet.
        </div>
      ) : (
        <form
          className="submission-form"
          onSubmit={(event) => event.preventDefault()}
        >
          <div className="submission-field">
            <label htmlFor="roundId">Hackathon Round *</label>

            <select
              id="roundId"
              value={roundId}
              onChange={(event) => {
                const selectedRoundId = event.target.value;

                setRoundId(selectedRoundId);
                setMessage("");

                const selectedSubmission = submissions.find(
                  (submission) => submission.roundId === selectedRoundId,
                );

                setProjectTitle(selectedSubmission?.projectTitle ?? "");
                setDescription(selectedSubmission?.description ?? "");
                setGithubUrl(selectedSubmission?.githubUrl ?? "");
                setDemoUrl(selectedSubmission?.demoUrl ?? "");
                setVideoUrl(selectedSubmission?.videoUrl ?? "");
                setSelectedFiles([]);
              }}
              required
            >
              <option value="">Select a round</option>

              {rounds.map((round: HackathonRound) => (
                <option
                  key={round.id}
                  value={round.id}
                  disabled={round.status !== "ACTIVE"}
                >
                  Round {round.roundNumber}: {round.name} ({round.status})
                </option>
              ))}
            </select>

            {roundId && (
              <p className="submission-deadline">
                Submission deadline:{" "}
                {formatDate(
                  rounds.find((round) => round.id === roundId)
                    ?.submissionDeadline ?? null,
                )}
              </p>
            )}
          </div>

          {currentSubmission && (
            <div className="submission-status">
              Current status: <strong>{currentSubmission.status}</strong>
            </div>
          )}

          <div className="submission-field">
            <label htmlFor="projectTitle">Project Title *</label>
            <input
              id="projectTitle"
              value={projectTitle}
              onChange={(event) => setProjectTitle(event.target.value)}
              placeholder="Enter your project title"
              required
              maxLength={200}
              disabled={
                currentSubmission !== undefined &&
                currentSubmission.status !== "DRAFT"
              }
            />
          </div>

          <div className="submission-field">
            <label htmlFor="description">Project Description *</label>
            <textarea
              id="description"
              value={description}
              onChange={(event) => setDescription(event.target.value)}
              placeholder="Describe your project, its features, and the problem it solves"
              rows={5}
              required
              disabled={
                currentSubmission !== undefined &&
                currentSubmission.status !== "DRAFT"
              }
            />
          </div>

          <div className="submission-field">
            <label htmlFor="githubUrl">GitHub Repository URL</label>
            <input
              id="githubUrl"
              type="url"
              value={githubUrl}
              onChange={(event) => setGithubUrl(event.target.value)}
              placeholder="https://github.com/username/project"
              disabled={
                currentSubmission !== undefined &&
                currentSubmission.status !== "DRAFT"
              }
            />
          </div>

          <div className="submission-field">
            <label htmlFor="demoUrl">Live Demo URL</label>
            <input
              id="demoUrl"
              type="url"
              value={demoUrl}
              onChange={(event) => setDemoUrl(event.target.value)}
              placeholder="https://your-project.com"
              disabled={
                currentSubmission !== undefined &&
                currentSubmission.status !== "DRAFT"
              }
            />
          </div>

          <div className="submission-field">
            <label htmlFor="videoUrl">Demo Video URL</label>
            <input
              id="videoUrl"
              type="url"
              value={videoUrl}
              onChange={(event) => setVideoUrl(event.target.value)}
              placeholder="https://youtube.com/..."
              disabled={
                currentSubmission !== undefined &&
                currentSubmission.status !== "DRAFT"
              }
            />
          </div>

          <div className="submission-field">
            <label htmlFor="submissionFiles">Supporting Files</label>

            <div className="submission-upload">
              <FileUp size={24} />
              <p>Upload documents, presentations, images, or ZIP files.</p>
              <span>Maximum 10 MB per file.</span>

              <input
                id="submissionFiles"
                type="file"
                multiple
                accept=".pdf,.zip,.txt,.png,.jpg,.jpeg,.doc,.docx,.ppt,.pptx"
                onChange={(event) => handleFileChange(event.target.files)}
                disabled={
                  currentSubmission !== undefined &&
                  currentSubmission.status !== "DRAFT"
                }
              />
            </div>

            {selectedFiles.map((file, index) => (
              <p key={`${file.name}-${index}`} className="submission-file-name">
                {file.name}
              </p>
            ))}

            {attachedFiles.map((file: SubmissionFile) => (
              <div key={file.id} className="submission-attached-file">
                <span className="submission-file-name">
                  {file.originalFilename} —{" "}
                  {(file.fileSizeBytes / (1024 * 1024)).toFixed(2)} MB
                </span>

                <button
                  type="button"
                  className="submission-download-button"
                  onClick={() =>
                    downloadSubmissionFile(
                      file.id,
                      file.originalFilename,
                      studentId!,
                    )
                  }
                >
                  Download
                </button>
              </div>
            ))}
          </div>

          {message && (
            <p className="submission-message" role="status">
              {message}
            </p>
          )}

          {currentSubmission?.status === "DRAFT" || !currentSubmission ? (
            <div className="submission-actions">
              <button
                type="button"
                className="submission-save-button"
                disabled={isSaving}
                onClick={() => {
                  if (!roundId || !projectTitle.trim() || !description.trim()) {
                    setMessage(
                      "Please select a round and enter the project title and description.",
                    );
                    return;
                  }

                  setMessage("");
                  draftMutation.mutate();
                }}
              >
                <Save size={17} />
                {draftMutation.isPending ? "Saving..." : "Save Draft"}
              </button>

              <button
                type="button"
                className="submission-submit-button"
                disabled={isSaving}
                onClick={() => {
                  if (!roundId || !projectTitle.trim() || !description.trim()) {
                    setMessage(
                      "Please select a round and enter the project title and description.",
                    );
                    return;
                  }

                  if (
                    !window.confirm(
                      "Are you sure you want to submit? You cannot edit it after final submission.",
                    )
                  ) {
                    return;
                  }

                  setMessage("");
                  submitMutation.mutate();
                }}
              >
                <Send size={17} />
                {submitMutation.isPending ? "Submitting..." : "Submit Project"}
              </button>
            </div>
          ) : (
            <p className="submission-locked-message">
              This submission is locked because it has already been submitted.
            </p>
          )}
        </form>
      )}
    </section>
  );
}

export default SubmitProject;
