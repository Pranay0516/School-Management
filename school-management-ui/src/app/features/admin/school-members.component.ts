import { Component, OnInit, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  ApiService,
  CreatedMember,
  GOVERNMENT_ID_TYPES,
  GovernmentIdType,
  SchoolDepartment,
  SchoolMember,
} from '../../core/api.service';

@Component({
  selector: 'app-school-members',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './school-members.component.html',
  styleUrl: './school-members.component.scss',
})
export class SchoolMembersComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly formBuilder = inject(FormBuilder);

  readonly members = signal<SchoolMember[]>([]);
  readonly departments = signal<SchoolDepartment[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly formError = signal('');
  readonly lastCreated = signal<CreatedMember | null>(null);
  readonly governmentIdTypes = GOVERNMENT_ID_TYPES;
  readonly identityProof = signal<File | null>(null);

  readonly form = this.formBuilder.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(120)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(191)]],
    password: ['', [Validators.required, Validators.minLength(12), Validators.maxLength(72)]],
    role: ['TEACHER' as 'TEACHER' | 'STUDENT', Validators.required],
    phone: ['', Validators.required],
    subject: ['', Validators.required],
    department: [''],
    className: ['', Validators.required],
    section: [''],
    parentName: ['', Validators.required],
    parentPhone: ['', Validators.required],
    dateOfBirth: ['', Validators.required],
    gender: [''],
    parentRelationship: [''],
    address: ['', Validators.required],
    qualification: [''],
    joiningDate: [''],
    governmentIdType: ['' as GovernmentIdType, Validators.required],
    governmentIdNumber: ['', [Validators.required, Validators.minLength(4), Validators.maxLength(32)]],
  });

  ngOnInit(): void {
    this.updateRoleValidators();
    this.loadMembers();
    this.api.departments().subscribe({
      next: departments => this.departments.set(departments),
      error: error => this.formError.set(error.message),
    });
  }

  updateRoleValidators(): void {
    const student = this.form.controls.role.value === 'STUDENT';
    const setRequired = (control: AbstractControl, required: boolean) => {
      control.setValidators(required ? Validators.required : null);
      control.updateValueAndValidity({ emitEvent: false });
    };
    setRequired(this.form.controls.subject, !student);
    setRequired(this.form.controls.className, student);
    setRequired(this.form.controls.parentName, student);
    setRequired(this.form.controls.parentPhone, student);
    setRequired(this.form.controls.dateOfBirth, student);
    setRequired(this.form.controls.address, student);
  }

  createMember(): void {
    if (this.form.invalid || this.saving() || !this.identityProof()) {
      this.form.markAllAsTouched();
      if (!this.identityProof()) this.formError.set('Government ID proof is required.');
      return;
    }
    const proof = this.identityProof();
    if (!proof) return;
    this.saving.set(true);
    this.formError.set('');
    this.api.createSchoolMember(this.form.getRawValue(), proof).subscribe({
      next: member => {
        this.lastCreated.set(member);
        this.form.reset({ role: 'TEACHER' });
        this.updateRoleValidators();
        this.identityProof.set(null);
        this.saving.set(false);
        this.loadMembers();
      },
      error: error => {
        this.formError.set(error.message);
        this.saving.set(false);
      },
    });
  }

  selectIdentityProof(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;
    if (!file) {
      this.identityProof.set(null);
      return;
    }
    if (!['application/pdf', 'image/jpeg', 'image/png'].includes(file.type) || file.size > 5 * 1024 * 1024) {
      this.identityProof.set(null);
      this.formError.set('Choose a PDF, JPEG, or PNG proof document up to 5 MB.');
      input.value = '';
      return;
    }
    this.formError.set('');
    this.identityProof.set(file);
  }

  downloadProof(member: SchoolMember): void {
    this.api.downloadMemberIdentityProof(member.customId).subscribe({
      next: blob => {
        const url = URL.createObjectURL(blob);
        const anchor = document.createElement('a');
        anchor.href = url;
        anchor.download = `${member.customId}-identity-proof`;
        anchor.click();
        URL.revokeObjectURL(url);
      },
      error: error => this.formError.set(error.message),
    });
  }

  private loadMembers(): void {
    this.loading.set(true);
    this.api.schoolMembers().subscribe({
      next: members => {
        this.members.set(members);
        this.loading.set(false);
      },
      error: error => {
        this.formError.set(error.message);
        this.loading.set(false);
      },
    });
  }
}
