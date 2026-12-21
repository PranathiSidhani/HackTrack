export const dashboards = {
  student: "/student/dashboard",
  organizer: "/organizer/dashboard",
  college: "/college/dashboard",
  jury: "/jury/dashboard",
  admin: "/admin/dashboard",
} as const;

export type UserRole = keyof typeof dashboards;

export interface Profile {
  userId: string;
  fullName: string;
  email: string;
  studentId: string | null;
  phoneNumber: string | null;
  student?: {
    collegeId: string; collegeName: string; collegeStatus: string;
    departmentId: string | null; departmentName: string | null;
    course: string | null; graduationYear: number | null; rollNumber: string;
    verificationStatus: string; completeness: number;
  } | null;
  roles: string[];
  role: UserRole;
}

export interface CollegeOption {
  id: string;
  name: string;
  departments: { id: string; name: string }[];
}
