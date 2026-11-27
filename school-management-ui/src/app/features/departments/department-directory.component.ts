import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { ApiService, SchoolDepartment, Teacher } from '../../core/api.service';

interface DepartmentDirectoryEntry extends SchoolDepartment {
  teachers: Teacher[];
}

@Component({
  selector: 'app-department-directory',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './department-directory.component.html',
  styleUrl: './department-directory.component.scss',
})
export class DepartmentDirectoryComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly departments = signal<DepartmentDirectoryEntry[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly error = signal('');
  readonly formError = signal('');
  readonly showForm = signal(false);
  readonly editing = signal<SchoolDepartment | null>(null);
  draft = { name: '', description: '' };

  ngOnInit(): void {
    this.load();
  }

  openCreate(): void {
    this.editing.set(null);
    this.draft = { name: '', description: '' };
    this.formError.set('');
    this.showForm.set(true);
  }

  openEdit(department: SchoolDepartment): void {
    this.editing.set(department);
    this.draft = {
      name: department.name,
      description: department.description ?? '',
    };
    this.formError.set('');
    this.showForm.set(true);
  }

  closeForm(): void {
    this.showForm.set(false);
  }

  save(): void {
    const name = this.draft.name.trim();
    if (!name) {
      this.formError.set('Department name is required.');
      return;
    }

    this.saving.set(true);
    this.formError.set('');
    const department = { name, description: this.draft.description.trim() };
    const current = this.editing();
    const request = current
      ? this.api.updateDepartment(current.id, department)
      : this.api.createDepartment(department);
    request.subscribe({
      next: () => {
        this.saving.set(false);
        this.closeForm();
        this.load();
      },
      error: error => {
        this.formError.set(error.message);
        this.saving.set(false);
      },
    });
  }

  remove(department: SchoolDepartment): void {
    if (department.teacherCount > 0) return;
    if (!confirm(`Delete the ${department.name} department?`)) return;
    this.error.set('');
    this.api.deleteDepartment(department.id).subscribe({
      next: () => this.load(),
      error: error => this.error.set(error.message),
    });
  }

  private load(): void {
    this.loading.set(true);
    this.error.set('');
    forkJoin({
      departments: this.api.departments(),
      teachers: this.api.teachers(),
    }).subscribe({
      next: ({ departments, teachers }) => {
        const byDepartment = new Map<string, Teacher[]>();
        teachers.forEach(teacher => {
          const department = teacher.department?.trim();
          if (!department) return;
          const current = byDepartment.get(department.toLocaleLowerCase()) ?? [];
          current.push(teacher);
          byDepartment.set(department.toLocaleLowerCase(), current);
        });
        this.departments.set(
          departments.map(department => ({
            ...department,
            teachers: (byDepartment.get(department.name.toLocaleLowerCase()) ?? [])
              .sort((a, b) => a.name.localeCompare(b.name)),
          })),
        );
        this.loading.set(false);
      },
      error: error => {
        this.error.set(error.message);
        this.loading.set(false);
      },
    });
  }
}
