import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams, HttpErrorResponse } from '@angular/common/http';
import { forkJoin, Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { API_BASE_URL } from './api-base';

// ── Domain models ────────────────────────────────────────────────────────────

export interface Student {
  id?: number;
  admissionNo: string;
  name: string;
  className: string;
  section?: string;
  email?: string;
  parentName?: string;
  parentPhone?: string;
  parentRelationship?: string;
  dateOfBirth?: string;
  gender?: string;
  address?: string;
  status?: string;
}

export interface Teacher {
  id?: number;
  employeeId: string;
  name: string;
  subject?: string;
  department?: string;
  className?: string;
  phone?: string;
  email?: string;
  dateOfBirth?: string;
  qualification?: string;
  joiningDate?: string;
  address?: string;
  status?: string;
}

export interface Attendance {
  id?: number;
  studentId: number;
  className: string;
  attendanceDate: string;
  status: 'PRESENT' | 'ABSENT' | 'LATE';
}

export interface Examination {
  id?: number;
  name: string;
  className: string;
  startDate: string;
  endDate?: string;
  status: string;
}

export interface Fee {
  id?: number;
  studentId: number;
  feeType: string;
  amount: number;
  dueDate: string;
  paymentStatus: 'PENDING' | 'PAID' | 'OVERDUE';
}

export interface ExamPaper {
  id?: number;
  title: string;
  subject: string;
  className: string;
  totalMarks: number;
  durationMinutes: number;
  contentJson?: string;
  status: string;
  createdBy?: number;
  approvedBy?: number;
  approvedAt?: string;
}

export interface Menu {
  id?: number;
  title: string;
  route?: string;
  icon?: string;
  displayOrder?: number;
  active?: boolean;
  roles?: string[];
}

export interface MenuConfiguration {
  id: number;
  title: string;
  active: boolean;
  roles: string[];
  allowedRoles: string[];
  feature: PlanFeatureCode | null;
  featureAvailable: boolean;
}

export interface SchoolDepartment {
  id: number;
  name: string;
  description: string | null;
  teacherCount: number;
}

export interface TeacherAccount {
  id: number;
  username: string;
  role: 'TEACHER';
  teacherId: number;
  teacherName: string;
}

export interface SchoolSummary {
  schoolId: number;
  schoolName: string;
  schoolCode: string;
  subdomain: string;
  city: string;
  active: boolean;
  adminCustomId: string | null;
}

export interface SchoolDetails extends SchoolSummary {
  studentCount: number;
  userCount: number;
  adminAccountCount: number;
  teacherAccountCount: number;
  studentAccountCount: number;
  planCode: SubscriptionPlanCode | null;
  subscriptionStatus: SubscriptionStatus | null;
  subscriptionStudentCount: number | null;
  monthlyTotal: number | null;
  amountDue: number | null;
  currency: string;
}

export interface SuperAdminDashboard {
  totalSchools: number;
  activeSchools: number;
  inactiveSchools: number;
  totalStudents: number;
  totalUsers: number;
  adminAccountCount: number;
  teacherAccountCount: number;
  studentAccountCount: number;
  activeSubscriptionCount: number;
  pendingSubscriptionCount: number;
  cancelledSubscriptionCount: number;
  activeMonthlyEstimate: number | null;
  pendingDueEstimate: number | null;
  currency: string;
  planDistribution: { planCode: SubscriptionPlanCode; subscriptionCount: number }[];
  pendingSubscriptions: {
    schoolName: string;
    schoolCode: string;
    planCode: SubscriptionPlanCode;
    studentCount: number;
    estimatedMonthlyTotal: number | null;
  }[];
  schools: {
    schoolId: number;
    schoolName: string;
    schoolCode: string;
    city: string | null;
    active: boolean;
    studentCount: number;
    userCount: number;
    adminAccountCount: number;
    teacherAccountCount: number;
    studentAccountCount: number;
    planCode: SubscriptionPlanCode | null;
    subscriptionStatus: SubscriptionStatus | null;
    planStudentLimit: number | null;
    monthlyTotal: number | null;
    amountDueEstimate: number | null;
  }[];
}

export interface AuthApiResponse {
  userId: number;
  customId: string;
  role: 'SUPER_ADMIN' | 'ADMIN' | 'TEACHER' | 'STUDENT';
  schoolId: number | null;
  schoolName: string | null;
  teacherId: number | null;
  teacherName: string | null;
  accessToken: string | null;
  expiresIn: number;
}

export interface SchoolBranding {
  schoolName: string;
  schoolCode: string;
  subdomain: string;
  logoPath: string | null;
}

export interface CreateSchoolRequest {
  schoolName: string;
  schoolCode: string;
  subdomain: string;
  city: string;
  adminName: string;
  adminEmail: string;
  adminPassword: string;
  adminPhone: string;
  adminGovernmentIdType: GovernmentIdType;
  adminGovernmentIdNumber: string;
}

export type GovernmentIdType =
  | 'AADHAAR'
  | 'PAN'
  | 'PASSPORT'
  | 'VOTER_ID'
  | 'DRIVING_LICENCE'
  | 'OTHER';

export const GOVERNMENT_ID_TYPES: { code: GovernmentIdType; label: string }[] = [
  { code: 'AADHAAR', label: 'Aadhaar' },
  { code: 'PAN', label: 'PAN' },
  { code: 'PASSPORT', label: 'Passport' },
  { code: 'VOTER_ID', label: 'Voter ID' },
  { code: 'DRIVING_LICENCE', label: 'Driving licence' },
  { code: 'OTHER', label: 'Other government ID' },
];

export interface CreatedSchool extends Omit<SchoolSummary, 'adminCustomId'> {
  adminCustomId: string;
  adminEmail: string;
}

export type SubscriptionPlanCode = 'BASIC' | 'STANDARD' | 'PREMIUM' | 'CUSTOM';
export type SubscriptionStatus = 'PENDING' | 'ACTIVE' | 'CANCELLED';
export type CustomEnquiryStatus = 'NEW' | 'CONTACTED' | 'CLOSED';
export type PlanFeatureCode =
  | 'STUDENT_MANAGEMENT'
  | 'STAFF_MANAGEMENT'
  | 'ATTENDANCE'
  | 'BASIC_REPORTS'
  | 'EMAIL_SUPPORT'
  | 'STUDENT_APP_ACCESS'
  | 'STANDARD_ROLE_ACCESS'
  | 'IN_APP_NOTIFICATIONS'
  | 'TRANSPORT_MANAGEMENT'
  | 'FEE_MANAGEMENT'
  | 'HOMEWORK_MANAGEMENT'
  | 'EXAM_MANAGEMENT'
  | 'SMS_NOTIFICATIONS'
  | 'STAFF_APP_ACCESS'
  | 'TIMETABLE_MANAGEMENT'
  | 'AI_ASSESSMENTS'
  | 'ONLINE_COURSES'
  | 'WHATSAPP_NOTIFICATIONS'
  | 'FEEDBACK_FORMS'
  | 'CUSTOM_ROLES'
  | 'MULTI_BRANCH'
  | 'CUSTOM_INTEGRATIONS'
  | 'DATA_EXPORTS'
  | 'DEDICATED_ACCOUNT_MANAGER'
  | 'PRIORITY_SUPPORT';

export interface PlanFeatureOption {
  code: PlanFeatureCode;
  label: string;
  description: string;
  includedByDefault: boolean;
  availableInApp: boolean;
}

export interface SubscriptionPlan {
  code: SubscriptionPlanCode;
  name: string;
  description: string;
  monthlyPricePerStudent: number | null;
  currency: string;
  minimumStudents: number;
  features: string[];
  featureOptions: PlanFeatureOption[];
}

export interface SchoolSubscription {
  id: number;
  schoolId: number;
  schoolName: string;
  schoolCode: string;
  planCode: SubscriptionPlanCode;
  studentCount: number;
  monthlyPricePerStudent: number | null;
  estimatedMonthlyTotal: number | null;
  currency: string;
  status: SubscriptionStatus;
  featureOverridesConfigured: boolean;
  enabledFeatures: PlanFeatureCode[];
  createdAt: string;
  updatedAt: string;
}

export interface CustomPlanEnquiry {
  id: number;
  contactName: string;
  email: string;
  institutionName: string;
  studentCount: number;
  requirements: string | null;
  status: CustomEnquiryStatus;
  createdAt: string;
}

export interface CreateCustomPlanEnquiry {
  contactName: string;
  email: string;
  institutionName: string;
  studentCount: number;
  requirements: string;
}

export interface CreateMemberRequest {
  name: string;
  email: string;
  password: string;
  role: 'TEACHER' | 'STUDENT';
  phone: string;
  subject: string;
  department?: string;
  className: string;
  section: string;
  parentName: string;
  parentPhone: string;
  dateOfBirth: string;
  gender: string;
  parentRelationship: string;
  address: string;
  qualification: string;
  joiningDate: string;
  governmentIdType: GovernmentIdType;
  governmentIdNumber: string;
}

export interface CreatedMember {
  customId: string;
  username: string;
  role: 'ADMIN' | 'TEACHER' | 'STUDENT';
  name: string;
  email: string;
}

export interface SchoolMember extends Omit<CreatedMember, 'username'> {
  username: string | null;
  subject: string | null;
  className: string | null;
  maskedGovernmentId: string | null;
}

export type LeaveType = 'SICK' | 'CASUAL' | 'EARNED' | 'EMERGENCY';
export type LeaveStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

export interface LeaveApplication {
  id: number;
  teacherId: number;
  teacherName: string;
  teacherUsername: string | null;
  type: LeaveType;
  startDate: string;
  endDate: string;
  days: number;
  reason: string;
  status: LeaveStatus;
  reviewNote: string | null;
  reviewedBy: string | null;
  reviewedAt: string | null;
  createdAt: string;
}

export interface StudentStats  { totalActive: number; }
export interface TeacherStats  { totalActive: number; }
export interface FeeStats      { pendingCount: number; }

export interface AdminDashboardData {
  today: string;
  academicYear: string;
  schoolName: string;
  seatCapacity: number;
  totalStudents: number;
  collectedThisMonth: number;
  collectionGrowthPercent: number;
  attendancePercent: number;
  attendancePresent: number;
  attendanceAbsent: number;
  enrolledStudents: number;
  activeStaff: number;
  staffPresent: number;
  staffAway: number;
  pendingDuesAmount: number;
  pendingDuesCount: number;
  pendingAdmissions: number;
  admittedEnquiries: number;
  interestedAdmissions: number;
  rejectedAdmissions: number;
  occupiedSeatsPercent: number;
  libraryIssuedToday: number;
  libraryReturnedToday: number;
  libraryOverdue: number;
  modules: { id: number; title: string; icon: string | null; category: string | null; route: string | null }[];
  activities: { sourceId: number; type: string; title: string; detail: string; amount: number | null; occurredAt: string | null }[];
  classAttendance: { className: string; present: number; absent: number }[];
  dueStudents: { feeId: number; studentId: number | null; name: string; className: string; amount: number; dueDate: string | null }[];
  timetable: { id: number; period: number; startTime: string | null; className: string | null; subject: string; teacherName: string }[];
  events: { title: string; description: string; eventDate: string }[];
  buses: { vehicleNumber: string; route: string; driverName: string; studentCount: number; status: string }[];
  feeCollections: { date: string; amount: number }[];
  announcements: { title: string; body: string; publishedAt: string | null }[];
  exams: { name: string; className: string | null; startDate: string; status: string }[];
  birthdays: { personId: number; name: string; detail: string; age: number; role: string }[];
  staff: { teacherId: number; name: string; title: string; status: string }[];
  setupSteps: { key: string; label: string; complete: boolean }[];
}

// ── Service ──────────────────────────────────────────────────────────────────

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly base = API_BASE_URL;
  private http = inject(HttpClient);

  // ── helpers ────────────────────────────────────────────────────────────────

  private handle<T>(obs: Observable<T>): Observable<T> {
    return obs.pipe(
      catchError((err: HttpErrorResponse) => {
        const message =
          err.error?.message ?? err.error?.error ?? err.message ?? 'Unknown error';
        return throwError(() => new Error(message));
      }),
    );
  }

  private params(obj: Record<string, string | number | boolean | undefined>): HttpParams {
    let p = new HttpParams();
    for (const [k, v] of Object.entries(obj)) {
      if (v !== undefined && v !== null && v !== '') {
        p = p.set(k, String(v));
      }
    }
    return p;
  }

  // ── Authentication ─────────────────────────────────────────────────────────

  authLogin(
    identifier: string,
    password: string,
    tenantSlug: string | null,
  ): Observable<AuthApiResponse> {
    return this.http.post<AuthApiResponse>(`${this.base}/v1/auth/login`, {
      identifier,
      password,
      tenantSlug,
    });
  }

  authCurrentUser(): Observable<AuthApiResponse> {
    return this.http.get<AuthApiResponse>(`${this.base}/v1/auth/me`);
  }

  authLogout(): Observable<void> {
    return this.http.post<void>(`${this.base}/v1/auth/logout`, {});
  }

  // ── Students ───────────────────────────────────────────────────────────────

  students(search = ''): Observable<Student[]> {
    return this.handle(
      this.http.get<Student[]>(`${this.base}/students`, { params: this.params({ search }) }),
    );
  }

  studentStats(): Observable<StudentStats> {
    return this.handle(this.http.get<StudentStats>(`${this.base}/students/stats`));
  }

  addStudent(s: Student): Observable<Student> {
    return this.handle(this.http.post<Student>(`${this.base}/students`, s));
  }

  updateStudent(s: Student): Observable<Student> {
    return this.handle(this.http.put<Student>(`${this.base}/students/${s.id}`, s));
  }

  deleteStudent(id: number): Observable<void> {
    return this.handle(this.http.delete<void>(`${this.base}/students/${id}`));
  }

  // ── Teachers ───────────────────────────────────────────────────────────────

  teachers(search = ''): Observable<Teacher[]> {
    return this.handle(
      this.http.get<Teacher[]>(`${this.base}/teachers`, { params: this.params({ search }) }),
    );
  }

  teacherStats(): Observable<TeacherStats> {
    return this.handle(this.http.get<TeacherStats>(`${this.base}/teachers/stats`));
  }

  addTeacher(t: Teacher): Observable<Teacher> {
    return this.handle(this.http.post<Teacher>(`${this.base}/teachers`, t));
  }

  updateTeacher(t: Teacher): Observable<Teacher> {
    return this.handle(this.http.put<Teacher>(`${this.base}/teachers/${t.id}`, t));
  }

  deleteTeacher(id: number): Observable<void> {
    return this.handle(this.http.delete<void>(`${this.base}/teachers/${id}`));
  }

  departments(): Observable<SchoolDepartment[]> {
    return this.handle(this.http.get<SchoolDepartment[]>(`${this.base}/v1/admin/departments`));
  }

  createDepartment(department: { name: string; description: string }): Observable<SchoolDepartment> {
    return this.handle(
      this.http.post<SchoolDepartment>(`${this.base}/v1/admin/departments`, department),
    );
  }

  updateDepartment(
    id: number,
    department: { name: string; description: string },
  ): Observable<SchoolDepartment> {
    return this.handle(
      this.http.put<SchoolDepartment>(`${this.base}/v1/admin/departments/${id}`, department),
    );
  }

  deleteDepartment(id: number): Observable<void> {
    return this.handle(this.http.delete<void>(`${this.base}/v1/admin/departments/${id}`));
  }

  menuConfigurations(): Observable<MenuConfiguration[]> {
    return this.handle(this.http.get<MenuConfiguration[]>(`${this.base}/menus`));
  }

  setMenuVisibility(
    menuId: number,
    role: string,
    visible: boolean,
  ): Observable<MenuConfiguration> {
    return this.handle(
      this.http.put<MenuConfiguration>(`${this.base}/menus/${menuId}/visibility`, {
        role,
        visible,
      }),
    );
  }

  myMenuAccess(): Observable<string[]> {
    return this.handle(this.http.get<string[]>(`${this.base}/menus/my-access`));
  }

  teacherAccounts(): Observable<TeacherAccount[]> {
    return this.handle(this.http.get<TeacherAccount[]>(`${this.base}/teachers/accounts`));
  }

  createTeacherAccount(
    teacherId: number,
    account: { username: string; password: string },
  ): Observable<TeacherAccount> {
    return this.handle(
      this.http.post<TeacherAccount>(`${this.base}/teachers/${teacherId}/account`, account),
    );
  }

  myLeaveApplications(): Observable<LeaveApplication[]> {
    return this.handle(this.http.get<LeaveApplication[]>(`${this.base}/leaves/mine`));
  }

  applyForLeave(application: {
    type: LeaveType;
    startDate: string;
    endDate: string;
    reason: string;
  }): Observable<LeaveApplication> {
    return this.handle(this.http.post<LeaveApplication>(`${this.base}/leaves`, application));
  }

  leaveApplicationsForAdmin(): Observable<LeaveApplication[]> {
    return this.handle(this.http.get<LeaveApplication[]>(`${this.base}/leaves/admin`));
  }

  approveLeave(id: number, note = ''): Observable<LeaveApplication> {
    return this.handle(
      this.http.post<LeaveApplication>(`${this.base}/leaves/${id}/approve`, { note }),
    );
  }

  rejectLeave(id: number, note: string): Observable<LeaveApplication> {
    return this.handle(
      this.http.post<LeaveApplication>(`${this.base}/leaves/${id}/reject`, { note }),
    );
  }

  // ── Attendance ─────────────────────────────────────────────────────────────

  attendance(date?: string, className?: string): Observable<Attendance[]> {
    return this.handle(
      this.http.get<Attendance[]>(`${this.base}/attendance`, {
        params: this.params({ date: date ?? '', className: className ?? '' }),
      }),
    );
  }

  saveAttendance(records: Attendance[]): Observable<Attendance[]> {
    return this.handle(this.http.post<Attendance[]>(`${this.base}/attendance`, records));
  }

  // ── Examinations ──────────────────────────────────────────────────────────

  examinations(): Observable<Examination[]> {
    return this.handle(this.http.get<Examination[]>(`${this.base}/examinations`));
  }

  addExamination(e: Examination): Observable<Examination> {
    return this.handle(this.http.post<Examination>(`${this.base}/examinations`, e));
  }

  updateExamination(e: Examination): Observable<Examination> {
    return this.handle(this.http.put<Examination>(`${this.base}/examinations/${e.id}`, e));
  }

  deleteExamination(id: number): Observable<void> {
    return this.handle(this.http.delete<void>(`${this.base}/examinations/${id}`));
  }

  // ── Fees ───────────────────────────────────────────────────────────────────

  fees(studentId?: number): Observable<Fee[]> {
    return this.handle(
      this.http.get<Fee[]>(`${this.base}/fees`, {
        params: this.params({ studentId: studentId ?? '' }),
      }),
    );
  }

  feeStats(): Observable<FeeStats> {
    return this.handle(this.http.get<FeeStats>(`${this.base}/fees/stats`));
  }

  adminDashboard(): Observable<AdminDashboardData> {
    return this.handle(this.http.get<AdminDashboardData>(`${this.base}/admin/dashboard`));
  }

  addFee(f: Fee): Observable<Fee> {
    return this.handle(this.http.post<Fee>(`${this.base}/fees`, f));
  }

  updateFee(f: Fee): Observable<Fee> {
    return this.handle(this.http.put<Fee>(`${this.base}/fees/${f.id}`, f));
  }

  markFeePaid(id: number): Observable<Fee> {
    return this.handle(this.http.post<Fee>(`${this.base}/fees/${id}/pay`, null));
  }

  // ── Exam Papers ───────────────────────────────────────────────────────────

  examPapers(): Observable<ExamPaper[]> {
    return this.handle(this.http.get<ExamPaper[]>(`${this.base}/exam-papers`));
  }

  addExamPaper(p: ExamPaper): Observable<ExamPaper> {
    return this.handle(this.http.post<ExamPaper>(`${this.base}/exam-papers`, p));
  }

  approveExamPaper(id: number, adminId = 1): Observable<ExamPaper> {
    return this.handle(
      this.http.post<ExamPaper>(
        `${this.base}/exam-papers/${id}/approve`,
        null,
        { params: this.params({ adminId }) },
      ),
    );
  }

  printableExamPaper(id: number): Observable<ExamPaper> {
    return this.handle(this.http.get<ExamPaper>(`${this.base}/exam-papers/${id}/printable`));
  }

  // ── Menus ─────────────────────────────────────────────────────────────────

  menus(): Observable<Menu[]> {
    return this.handle(this.http.get<Menu[]>(`${this.base}/menus`));
  }

  menusForRole(role: string): Observable<Menu[]> {
    return this.handle(
      this.http.get<Menu[]>(`${this.base}/menus/my-access`, { params: this.params({ role }) }),
    );
  }

  addMenu(m: Menu): Observable<Menu> {
    return this.handle(this.http.post<Menu>(`${this.base}/menus`, m));
  }

  updateMenu(m: Menu): Observable<Menu> {
    return this.handle(this.http.put<Menu>(`${this.base}/menus/${m.id}`, m));
  }

  schools(): Observable<SchoolSummary[]> {
    return this.handle(this.http.get<SchoolSummary[]>(`${this.base}/v1/super-admin/schools`));
  }

  superAdminDashboard(): Observable<SuperAdminDashboard> {
    return this.handle(
      this.http.get<SuperAdminDashboard>(`${this.base}/v1/super-admin/dashboard`),
    );
  }

  schoolDetails(schoolId: number): Observable<SchoolDetails> {
    return this.handle(
      this.http.get<SchoolDetails>(`${this.base}/v1/super-admin/schools/${schoolId}/details`),
    );
  }

  subscriptionPlans(): Observable<SubscriptionPlan[]> {
    return this.handle(
      this.http.get<SubscriptionPlan[]>(`${this.base}/v1/super-admin/subscription-plans`),
    );
  }

  schoolSubscriptions(): Observable<SchoolSubscription[]> {
    return this.handle(
      this.http.get<SchoolSubscription[]>(`${this.base}/v1/super-admin/subscriptions`),
    );
  }

  assignSchoolSubscription(
    schoolId: number,
    planCode: SubscriptionPlanCode,
    studentCount: number,
  ): Observable<SchoolSubscription> {
    return this.handle(
      this.http.put<SchoolSubscription>(`${this.base}/v1/super-admin/schools/${schoolId}/subscription`, {
        planCode,
        studentCount,
      }),
    );
  }

  updateSchoolSubscriptionStatus(
    schoolId: number,
    status: SubscriptionStatus,
  ): Observable<SchoolSubscription> {
    return this.handle(
      this.http.patch<SchoolSubscription>(
        `${this.base}/v1/super-admin/schools/${schoolId}/subscription/status`,
        { status },
      ),
    );
  }

  updateSchoolSubscriptionEntitlements(
    schoolId: number,
    studentCount: number,
    featureCodes: PlanFeatureCode[],
  ): Observable<SchoolSubscription> {
    return this.handle(
      this.http.put<SchoolSubscription>(
        `${this.base}/v1/super-admin/schools/${schoolId}/subscription/entitlements`,
        { studentCount, featureCodes },
      ),
    );
  }

  customPlanEnquiries(): Observable<CustomPlanEnquiry[]> {
    return this.handle(
      this.http.get<CustomPlanEnquiry[]>(`${this.base}/v1/super-admin/custom-plan-enquiries`),
    );
  }

  loadSubscriptionWorkspace() {
    return forkJoin({
      plans: this.subscriptionPlans(),
      schools: this.schools(),
      subscriptions: this.schoolSubscriptions(),
      enquiries: this.customPlanEnquiries(),
    });
  }

  createCustomPlanEnquiry(
    request: CreateCustomPlanEnquiry,
  ): Observable<CustomPlanEnquiry> {
    return this.handle(
      this.http.post<CustomPlanEnquiry>(
        `${this.base}/v1/super-admin/custom-plan-enquiries`,
        request,
      ),
    );
  }

  updateCustomPlanEnquiryStatus(
    enquiryId: number,
    status: CustomEnquiryStatus,
  ): Observable<CustomPlanEnquiry> {
    return this.handle(
      this.http.patch<CustomPlanEnquiry>(
        `${this.base}/v1/super-admin/custom-plan-enquiries/${enquiryId}/status`,
        { status },
      ),
    );
  }

  updateSchoolStatus(schoolId: number, active: boolean): Observable<SchoolSummary> {
    return this.handle(
      this.http.put<SchoolSummary>(`${this.base}/v1/super-admin/schools/${schoolId}/status`, { active }),
    );
  }

  updateSchoolAdminPassword(schoolId: number, password: string): Observable<void> {
    return this.handle(
      this.http.put<void>(`${this.base}/v1/super-admin/schools/${schoolId}/admin-password`, { password }),
    );
  }

  publicSchoolBranding(subdomain: string): Observable<SchoolBranding> {
    return this.handle(
      this.http.get<SchoolBranding>(`${this.base}/v1/public/branding/${encodeURIComponent(subdomain)}`),
    );
  }

  schoolBranding(): Observable<SchoolBranding> {
    return this.handle(this.http.get<SchoolBranding>(`${this.base}/v1/admin/school-branding`));
  }

  updateSchoolBranding(form: FormData): Observable<SchoolBranding> {
    return this.handle(
      this.http.put<SchoolBranding>(`${this.base}/v1/admin/school-branding`, form),
    );
  }

  createSchool(
    request: CreateSchoolRequest,
    identityProof: File,
    logo?: File | null,
  ): Observable<CreatedSchool> {
    const form = new FormData();
    form.append('school', new Blob([JSON.stringify(request)], { type: 'application/json' }));
    form.append('identityProof', identityProof, identityProof.name);
    if (logo) form.append('logo', logo, logo.name);
    return this.handle(
      this.http.post<CreatedSchool>(`${this.base}/v1/super-admin/schools`, form),
    );
  }

  schoolMembers(): Observable<SchoolMember[]> {
    return this.handle(this.http.get<SchoolMember[]>(`${this.base}/v1/admin/members`));
  }

  createSchoolMember(request: CreateMemberRequest, identityProof: File): Observable<CreatedMember> {
    const form = new FormData();
    const payload = {
      ...request,
      dateOfBirth: request.dateOfBirth || null,
      joiningDate: request.joiningDate || null,
    };
    form.append('member', new Blob([JSON.stringify(payload)], { type: 'application/json' }));
    form.append('identityProof', identityProof, identityProof.name);
    return this.handle(
      this.http.post<CreatedMember>(`${this.base}/v1/admin/members`, form),
    );
  }

  downloadMemberIdentityProof(customId: string): Observable<Blob> {
    return this.handle(this.http.get(
      `${this.base}/v1/admin/members/${encodeURIComponent(customId)}/identity-proof`,
      { responseType: 'blob' },
    ));
  }
}
