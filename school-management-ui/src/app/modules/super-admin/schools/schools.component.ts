import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  ApiService,
  CreatedSchool,
  GOVERNMENT_ID_TYPES,
  GovernmentIdType,
  SchoolDetails,
  SchoolSummary,
} from '../../../core/api.service';
import { PageHeaderComponent } from '../../../shared/page-header.component';

@Component({
  selector: 'app-schools',
  standalone: true,
  imports: [CurrencyPipe, ReactiveFormsModule, PageHeaderComponent],
  templateUrl: './schools.component.html',
  styleUrl: './schools.component.scss',
})
export class SchoolsComponent implements OnInit, OnDestroy {
  private readonly api = inject(ApiService);
  private readonly formBuilder = inject(FormBuilder);

  readonly schools = signal<SchoolSummary[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly updatingSchoolId = signal<number | null>(null);
  readonly showForm = signal(false);
  readonly formError = signal('');
  readonly lastCreated = signal<CreatedSchool | null>(null);
  readonly passwordSchool = signal<SchoolSummary | null>(null);
  readonly passwordAdminId = signal<string | null>(null);
  readonly passwordSaving = signal(false);
  readonly passwordError = signal('');
  readonly passwordSuccess = signal('');
  readonly detailSchool = signal<SchoolSummary | null>(null);
  readonly schoolDetails = signal<SchoolDetails | null>(null);
  readonly detailsLoading = signal(false);
  readonly detailsError = signal('');
  readonly selectedLogo = signal<File | null>(null);
  readonly logoPreview = signal<string | null>(null);
  readonly logoError = signal('');
  readonly selectedIdentityProof = signal<File | null>(null);
  readonly identityProofError = signal('');
  readonly governmentIdTypes = GOVERNMENT_ID_TYPES;

  schoolUrl(subdomain: string): string {
    return `https://${subdomain}.skoolversa.in`;
  }

  readonly form = this.formBuilder.nonNullable.group({
    schoolName: ['', [Validators.required, Validators.maxLength(120)]],
    schoolCode: ['', [Validators.required, Validators.pattern(/^[A-Za-z0-9]{2,12}$/)]],
    subdomain: ['', [Validators.required, Validators.pattern(/^[A-Za-z0-9](?:[A-Za-z0-9-]{0,30}[A-Za-z0-9])$/)]],
    city: ['', [Validators.required, Validators.maxLength(120)]],
    adminName: ['', [Validators.required, Validators.maxLength(120)]],
    adminEmail: ['', [Validators.required, Validators.email, Validators.maxLength(191)]],
    adminPassword: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
    adminPhone: ['', [Validators.required, Validators.maxLength(32)]],
    adminGovernmentIdType: ['' as GovernmentIdType, Validators.required],
    adminGovernmentIdNumber: ['', [Validators.required, Validators.minLength(4), Validators.maxLength(32)]],
  });

  readonly passwordForm = this.formBuilder.nonNullable.group({
    password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
  });

  ngOnInit(): void {
    this.loadSchools();
  }

  ngOnDestroy(): void {
    this.clearLogo();
    this.clearIdentityProof();
  }

  openCreate(): void {
    this.clearLogo();
    this.clearIdentityProof();
    this.form.reset();
    this.formError.set('');
    this.logoError.set('');
    this.identityProofError.set('');
    this.showForm.set(true);
  }

  selectIdentityProof(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;
    this.identityProofError.set('');
    if (!file) {
      this.clearIdentityProof();
      return;
    }
    if (!['application/pdf', 'image/jpeg', 'image/png'].includes(file.type)) {
      this.clearIdentityProof();
      this.identityProofError.set('Choose a PDF, JPEG, or PNG proof document.');
      input.value = '';
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      this.clearIdentityProof();
      this.identityProofError.set('Government ID proof must be 5 MB or smaller.');
      input.value = '';
      return;
    }
    this.selectedIdentityProof.set(file);
  }

  clearIdentityProof(): void {
    this.selectedIdentityProof.set(null);
  }

  selectLogo(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;
    this.logoError.set('');
    if (!file) {
      this.clearLogo();
      return;
    }
    if (!['image/png', 'image/jpeg'].includes(file.type)) {
      this.clearLogo();
      this.logoError.set('Choose a PNG or JPEG image.');
      input.value = '';
      return;
    }
    if (file.size > 1_048_576) {
      this.clearLogo();
      this.logoError.set('Logo must be 1 MB or smaller.');
      input.value = '';
      return;
    }
    this.clearLogo();
    this.selectedLogo.set(file);
    this.logoPreview.set(URL.createObjectURL(file));
  }

  clearLogo(): void {
    const preview = this.logoPreview();
    if (preview) URL.revokeObjectURL(preview);
    this.logoPreview.set(null);
    this.selectedLogo.set(null);
  }

  closeCreate(): void {
    if (this.saving()) return;
    this.showForm.set(false);
    this.clearLogo();
    this.clearIdentityProof();
  }

  createSchool(): void {
    if (this.form.invalid || this.saving() || this.logoError()
        || this.identityProofError() || !this.selectedIdentityProof()) {
      this.form.markAllAsTouched();
      if (!this.selectedIdentityProof() && !this.identityProofError()) {
        this.identityProofError.set('Government ID proof is required.');
      }
      return;
    }
    this.saving.set(true);
    this.formError.set('');
    this.api.createSchool(
      this.form.getRawValue(), this.selectedIdentityProof()!, this.selectedLogo(),
    ).subscribe({
      next: school => {
        this.lastCreated.set(school);
        this.showForm.set(false);
        this.saving.set(false);
        this.clearLogo();
        this.clearIdentityProof();
        this.loadSchools();
      },
      error: error => {
        this.formError.set(error.message);
        this.saving.set(false);
      },
    });
  }

  setSchoolActive(school: SchoolSummary, active: boolean): void {
    if (this.updatingSchoolId() !== null) return;

    this.updatingSchoolId.set(school.schoolId);
    this.formError.set('');
    this.api.updateSchoolStatus(school.schoolId, active).subscribe({
      next: updatedSchool => {
        this.schools.update(schools =>
          schools.map(current => current.schoolId === updatedSchool.schoolId ? updatedSchool : current),
        );
        this.updatingSchoolId.set(null);
      },
      error: error => {
        this.formError.set(error.message);
        this.updatingSchoolId.set(null);
      },
    });
  }

  openAdminPasswordEditor(school: SchoolSummary, adminCustomId?: string): void {
    this.passwordForm.reset();
    this.passwordSchool.set(school);
    this.passwordAdminId.set(adminCustomId ?? null);
    this.passwordError.set('');
    this.passwordSuccess.set('');
  }

  openSchoolDetails(school: SchoolSummary): void {
    this.detailSchool.set(school);
    this.schoolDetails.set(null);
    this.detailsLoading.set(true);
    this.detailsError.set('');
    this.api.schoolDetails(school.schoolId).subscribe({
      next: details => {
        if (this.detailSchool()?.schoolId !== school.schoolId) return;
        this.schoolDetails.set(details);
        this.detailsLoading.set(false);
      },
      error: error => {
        if (this.detailSchool()?.schoolId !== school.schoolId) return;
        this.detailsError.set(error.message);
        this.detailsLoading.set(false);
      },
    });
  }

  closeSchoolDetails(): void {
    this.detailSchool.set(null);
    this.schoolDetails.set(null);
    this.detailsLoading.set(false);
    this.detailsError.set('');
  }

  closeAdminPasswordEditor(): void {
    if (this.passwordSaving()) return;
    this.passwordSchool.set(null);
    this.passwordForm.reset();
  }

  changeAdminPassword(): void {
    const school = this.passwordSchool();
    if (!school || this.passwordForm.invalid || this.passwordSaving()) {
      this.passwordForm.markAllAsTouched();
      return;
    }

    this.passwordSaving.set(true);
    this.passwordError.set('');
    this.api.updateSchoolAdminPassword(school.schoolId, this.passwordForm.controls.password.value).subscribe({
      next: () => {
        this.passwordSuccess.set(`Primary admin password updated for ${school.schoolName}.`);
        this.passwordSchool.set(null);
        this.passwordForm.reset();
        this.passwordSaving.set(false);
      },
      error: error => {
        this.passwordError.set(error.message);
        this.passwordSaving.set(false);
      },
    });
  }

  private loadSchools(): void {
    this.loading.set(true);
    this.api.schools().subscribe({
      next: schools => {
        this.schools.set(schools);
        this.loading.set(false);
      },
      error: error => {
        this.formError.set(error.message);
        this.loading.set(false);
      },
    });
  }
}
