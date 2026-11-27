import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  ApiService,
  CreatedMember,
  GOVERNMENT_ID_TYPES,
  GovernmentIdType,
  Student,
} from '../../core/api.service';
import { BadgeComponent }      from '../../shared/badge.component';
import { DataTableComponent }  from '../../shared/data-table.component';
import { EmptyStateComponent } from '../../shared/empty-state.component';
import { FormFieldComponent }  from '../../shared/form-field.component';
import { ModalComponent }      from '../../shared/modal.component';
import { PageHeaderComponent } from '../../shared/page-header.component';
import { SearchBarComponent }  from '../../shared/search-bar.component';

const BLANK: Student = {
  admissionNo: '', name: '', className: '', section: '',
  parentName: '', parentPhone: '', status: 'ACTIVE',
};

@Component({
  selector: 'app-student-list',
  standalone: true,
  imports: [
    FormsModule,
    BadgeComponent, DataTableComponent, EmptyStateComponent,
    FormFieldComponent, ModalComponent, PageHeaderComponent, SearchBarComponent,
  ],
  templateUrl: './student-list.component.html',
  styleUrl: './student-list.component.scss',
})
export class StudentListComponent implements OnInit {
  private api = inject(ApiService);

  cols = ['Student', 'Class', 'Parent', 'Phone', 'Status', ''];

  students  = signal<Student[]>([]);
  showModal = signal(false);
  editing   = signal<Student | null>(null);
  saving    = signal(false);
  error     = signal('');
  formError = signal('');
  lastCreated = signal<CreatedMember | null>(null);
  governmentIdTypes = GOVERNMENT_ID_TYPES;
  identityProof: File | null = null;
  identityDraft = { phone: '', governmentIdType: 'AADHAAR' as GovernmentIdType, governmentIdNumber: '' };
  newPassword = '';
  search    = '';
  draft: Student = { ...BLANK };

  ngOnInit() { this.load(); }

  load(q = '') {
    this.error.set('');
    this.api.students(q).subscribe({
      next: data => this.students.set(data),
      error: e  => this.error.set(e.message),
    });
  }

  openAdd() {
    this.draft = { ...BLANK };
    this.newPassword = '';
    this.lastCreated.set(null);
    this.editing.set(null);
    this.formError.set('');
    this.identityProof = null;
    this.identityDraft = { phone: '', governmentIdType: 'AADHAAR', governmentIdNumber: '' };
    this.showModal.set(true);
  }

  openEdit(s: Student) {
    this.draft = { ...s };
    this.editing.set(s);
    this.formError.set('');
    this.showModal.set(true);
  }

  closeModal() { this.showModal.set(false); }

  save() {
    if (!this.draft.name.trim()
        || (!this.editing() && (!this.draft.email?.trim() || !this.draft.className.trim()))) {
      this.formError.set('Name, class, and login username (email) are required.');
      return;
    }
    if (!this.editing() && this.newPassword.length < 12) {
      this.formError.set('Password must contain at least 12 characters.');
      return;
    }
    if (!this.editing() && (!this.identityDraft.phone.trim()
        || !this.identityDraft.governmentIdNumber.trim() || !this.identityProof
        || !this.draft.dateOfBirth?.trim() || !this.draft.parentName?.trim()
        || !this.draft.parentPhone?.trim() || !this.draft.address?.trim())) {
      this.formError.set('Date of birth, guardian details, address, contact phone, government ID, and ID proof are required.');
      return;
    }
    this.saving.set(true);
    this.formError.set('');
    if (this.editing()) {
      this.api.updateStudent(this.draft).subscribe({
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
      role: 'STUDENT',
      phone: this.identityDraft.phone.trim(),
      subject: '',
      department: '',
      className: this.draft.className.trim(),
      section: this.draft.section ?? '',
      parentName: this.draft.parentName ?? '',
      parentPhone: this.draft.parentPhone ?? '',
      dateOfBirth: this.draft.dateOfBirth ?? '',
      gender: this.draft.gender ?? '',
      parentRelationship: this.draft.parentRelationship ?? '',
      address: this.draft.address ?? '',
      qualification: '',
      joiningDate: '',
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

  remove(s: Student) {
    if (!s.id || !confirm(`Delete ${s.name}?`)) return;
    this.api.deleteStudent(s.id).subscribe({
      next: () => this.load(),
      error: e  => this.error.set(e.message),
    });
  }
}
