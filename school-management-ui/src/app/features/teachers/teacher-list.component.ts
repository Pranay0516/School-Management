import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import {
  ApiService,
  CreatedMember,
  GOVERNMENT_ID_TYPES,
  GovernmentIdType,
  SchoolDepartment,
  Teacher,
  TeacherAccount,
} from '../../core/api.service';
import { BadgeComponent }      from '../../shared/badge.component';
import { DataTableComponent }  from '../../shared/data-table.component';
import { EmptyStateComponent } from '../../shared/empty-state.component';
import { FormFieldComponent }  from '../../shared/form-field.component';
import { ModalComponent }      from '../../shared/modal.component';
import { PageHeaderComponent } from '../../shared/page-header.component';
import { SearchBarComponent }  from '../../shared/search-bar.component';

const BLANK: Teacher = { employeeId: '', name: '', subject: '', department: '', className: '', phone: '', email: '', status: 'ACTIVE' };

@Component({
  selector: 'app-teacher-list',
  standalone: true,
  imports: [
    FormsModule,
    BadgeComponent, DataTableComponent, EmptyStateComponent,
    FormFieldComponent, ModalComponent, PageHeaderComponent, SearchBarComponent,
  ],
  templateUrl: './teacher-list.component.html',
  styleUrl: './teacher-list.component.scss',
})
export class TeacherListComponent implements OnInit {
  private api = inject(ApiService);

  cols = ['Teacher', 'Department / Subject', 'Class', 'Phone', 'Status', 'Login', ''];

  teachers  = signal<Teacher[]>([]);
  showModal = signal(false);
  editing   = signal<Teacher | null>(null);
  saving    = signal(false);
  error     = signal('');
  formError = signal('');
  accounts = signal<TeacherAccount[]>([]);
  departments = signal<SchoolDepartment[]>([]);
  lastCreated = signal<CreatedMember | null>(null);
  governmentIdTypes = GOVERNMENT_ID_TYPES;
  identityProof: File | null = null;
  identityDraft = { governmentIdType: 'AADHAAR' as GovernmentIdType, governmentIdNumber: '' };
  accountTeacher = signal<Teacher | null>(null);
  accountDraft = { username: '', password: '' };
  newPassword = '';
  accountError = signal('');
  accountSaving = signal(false);
  search    = '';
  draft: Teacher = { ...BLANK };

  ngOnInit() { this.load(); }

  load(q = '') {
    forkJoin({
      teachers: this.api.teachers(q),
      accounts: this.api.teacherAccounts(),
      departments: this.api.departments(),
    }).subscribe({
      next: ({ teachers, accounts, departments }) => {
        this.teachers.set(teachers);
        this.accounts.set(accounts);
        this.departments.set(departments);
      },
      error: e   => this.error.set(e.message),
    });
  }

  accountFor(teacher: Teacher): TeacherAccount | undefined {
    return this.accounts().find(account => account.teacherId === teacher.id);
  }

  openAccountSetup(teacher: Teacher) {
    this.accountTeacher.set(teacher);
    this.accountDraft = { username: teacher.email ?? '', password: '' };
    this.accountError.set('');
  }

  closeAccountSetup() {
    this.accountTeacher.set(null);
  }

  createAccount() {
    const teacher = this.accountTeacher();
    const username = this.accountDraft.username.trim();
    if (!teacher?.id || !username || !this.accountDraft.password) {
      this.accountError.set('An email username and password are required.');
      return;
    }
    if (this.accountDraft.password.length < 12) {
      this.accountError.set('Password must contain at least 12 characters.');
      return;
    }

    this.accountSaving.set(true);
    this.accountError.set('');
    this.api.createTeacherAccount(teacher.id, {
      username,
      password: this.accountDraft.password,
    }).subscribe({
      next: account => {
        this.accounts.update(accounts => [...accounts, account]);
        this.accountSaving.set(false);
        this.closeAccountSetup();
      },
      error: error => {
        this.accountSaving.set(false);
        this.accountError.set(error.message);
      },
    });
  }

  openAdd()  {
    this.draft = { ...BLANK };
    this.newPassword = '';
    this.lastCreated.set(null);
    this.editing.set(null);
    this.formError.set('');
    this.identityProof = null;
    this.identityDraft = { governmentIdType: 'AADHAAR', governmentIdNumber: '' };
    this.showModal.set(true);
  }
  openEdit(t: Teacher) { this.draft = { ...t }; this.editing.set(t); this.formError.set(''); this.showModal.set(true); }
  closeModal() { this.showModal.set(false); }

  save() {
    if (!this.draft.name.trim() || (!this.editing() && !this.draft.email?.trim())) {
      this.formError.set('Name and login username (email) are required.');
      return;
    }
    if (!this.editing() && this.newPassword.length < 12) {
      this.formError.set('Password must contain at least 12 characters.');
      return;
    }
    if (!this.editing() && (!this.draft.phone?.trim()
        || !this.identityDraft.governmentIdNumber.trim() || !this.identityProof
        || !this.draft.subject?.trim())) {
      this.formError.set('Subject, contact phone, government ID number, and ID proof are required.');
      return;
    }
    this.saving.set(true);
    this.formError.set('');
    if (this.editing()) {
      this.api.updateTeacher(this.draft).subscribe({
        next: () => {
          this.saving.set(false);
          this.closeModal();
          this.load();
        },
        error: e => { this.saving.set(false); this.formError.set(e.message); },
      });
      return;
    }

    this.api.createSchoolMember({
      name: this.draft.name.trim(),
      email: this.draft.email?.trim() ?? '',
      password: this.newPassword,
      role: 'TEACHER',
      phone: this.draft.phone ?? '',
      subject: this.draft.subject ?? '',
      department: this.draft.department ?? '',
      className: this.draft.className ?? '',
      section: '',
      parentName: '',
      parentPhone: '',
      dateOfBirth: this.draft.dateOfBirth ?? '',
      gender: '',
      parentRelationship: '',
      address: this.draft.address ?? '',
      qualification: this.draft.qualification ?? '',
      joiningDate: this.draft.joiningDate ?? '',
      governmentIdType: this.identityDraft.governmentIdType,
      governmentIdNumber: this.identityDraft.governmentIdNumber.trim(),
    }, this.identityProof!).subscribe({
      next: result => {
        this.saving.set(false);
        this.lastCreated.set(result);
        this.closeModal();
        this.load();
      },
      error: e  => { this.saving.set(false); this.formError.set(e.message); },
    });
  }

  selectIdentityProof(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;
    if (!file) {
      this.identityProof = null;
      return;
    }
    if (!['application/pdf', 'image/jpeg', 'image/png'].includes(file.type) || file.size > 5 * 1024 * 1024) {
      this.identityProof = null;
      this.formError.set('Choose a PDF, JPEG, or PNG proof document up to 5 MB.');
      input.value = '';
      return;
    }
    this.formError.set('');
    this.identityProof = file;
  }

  remove(t: Teacher) {
    if (!t.id || !confirm(`Delete ${t.name}?`)) return;
    this.api.deleteTeacher(t.id).subscribe({
      next: () => this.load(),
      error: e  => this.error.set(e.message),
    });
  }
}
