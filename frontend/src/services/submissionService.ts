import api from "./api";

import type {
  Submission,
  SubmissionFile,
  CreateSubmissionRequest,
} from "../types/submissions/submission";

export const saveSubmissionDraft = async (
  teamId: string,
  roundId: string,
  request: CreateSubmissionRequest,
): Promise<Submission> => {
  const response = await api.post<Submission>(
    `/teams/${teamId}/rounds/${roundId}/submissions`,
    request,
  );

  return response.data;
};

export const submitProject = async (
  submissionId: string,
  studentId: string,
): Promise<Submission> => {
  const response = await api.patch<Submission>(
    `/submissions/${submissionId}/submit`,
    { studentId },
  );

  return response.data;
};

export const getTeamSubmissions = async (
  teamId: string,
): Promise<Submission[]> => {
  const response = await api.get<Submission[]>(`/teams/${teamId}/submissions`);

  return response.data;
};

export const getHackathonSubmissions = async (
  hackathonId: string,
  organizerId: string,
): Promise<Submission[]> => {
  const response = await api.get<Submission[]>(
    `/hackathons/${hackathonId}/submissions`,
    {
      params: { organizerId },
    },
  );

  return response.data;
};

export const getRoundSubmissions = async (
  roundId: string,
  organizerId: string,
): Promise<Submission[]> => {
  const response = await api.get<Submission[]>(
    `/rounds/${roundId}/submissions`,
    {
      params: { organizerId },
    },
  );

  return response.data;
};

export const uploadSubmissionFile = async (
  submissionId: string,
  studentId: string,
  file: File,
): Promise<SubmissionFile> => {
  const formData = new FormData();
  formData.append("studentId", studentId);
  formData.append("file", file);

  const response = await api.post<SubmissionFile>(
    `/submissions/${submissionId}/files`,
    formData,
    {
      headers: {
        "Content-Type": "multipart/form-data",
      },
    },
  );

  return response.data;
};

export const getSubmissionFiles = async (
  submissionId: string,
  studentId: string,
  organizerId?: string,
): Promise<SubmissionFile[]> => {
  const response = await api.get<SubmissionFile[]>(
    `/submissions/${submissionId}/files`,
    {
      params: {
        studentId,
        organizerId,
      },
    },
  );

  return response.data;
};

export const downloadSubmissionFile = async (
  fileId: string,
  filename: string,
  studentId: string,
  organizerId?: string,
): Promise<void> => {
  const response = await api.get(`/submissions/files/${fileId}/download`, {
    params: {
      studentId,
      organizerId,
    },
    responseType: "blob",
  });

  const fileUrl = window.URL.createObjectURL(response.data);
  const link = document.createElement("a");

  link.href = fileUrl;
  link.download = filename;

  document.body.appendChild(link);
  link.click();
  link.remove();

  window.URL.revokeObjectURL(fileUrl);
};
