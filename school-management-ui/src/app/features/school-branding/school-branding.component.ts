import { CommonModule } from '@angular/common';
import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { API_BASE_URL } from '../../core/api-base';
import { ApiService } from '../../core/api.service';
import { SchoolBrandingService } from '../../core/school-branding.service';
import { PageHeaderComponent } from '../../shared/page-header.component';

const MAX_LOGO_BYTES = 1_048_576;

@Component({
  selector: 'app-school-branding',
  standalone: true,
  imports: [CommonModule, FormsModule, PageHeaderComponent],
  templateUrl: './school-branding.component.html',
  styleUrl: './school-branding.component.scss',
})
export class SchoolBrandingComponent implements OnInit, OnDestroy {
  private readonly api = inject(ApiService);
  readonly branding = inject(SchoolBrandingService);
  readonly schoolName = signal('');
  readonly logoUrl = signal<string | null>(null);
  readonly selectedLogo = signal<File | null>(null);
  readonly removeLogo = signal(false);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly error = signal('');
  readonly success = signal('');
  private previewUrl: string | null = null;

  ngOnInit(): void {
    this.api.schoolBranding().subscribe({
      next: data => {
        this.schoolName.set(data.schoolName);
        this.logoUrl.set(this.toLogoUrl(data.logoPath));
        this.loading.set(false);
      },
      error: error => {
        this.error.set(error.message);
        this.loading.set(false);
      },
    });
  }

  ngOnDestroy(): void {
    this.clearPreviewUrl();
  }

  onLogoSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    this.error.set('');
    this.success.set('');
    if (!file) return;
    if (!['image/png', 'image/jpeg'].includes(file.type)) {
      this.error.set('Choose a PNG or JPEG image.');
      this.clearPreviewUrl();
      this.selectedLogo.set(null);
      input.value = '';
      return;
    }
    if (file.size > MAX_LOGO_BYTES) {
      this.error.set('Logo must be 1 MB or smaller.');
      this.clearPreviewUrl();
      this.selectedLogo.set(null);
      input.value = '';
      return;
    }
    this.clearPreviewUrl();
    this.previewUrl = URL.createObjectURL(file);
    this.selectedLogo.set(file);
    this.removeLogo.set(false);
  }

  clearLogo(): void {
    this.clearPreviewUrl();
    this.selectedLogo.set(null);
    this.removeLogo.set(true);
    this.success.set('');
  }

  save(): void {
    const name = this.schoolName().trim();
    if (!name || name.length > 120) {
      this.error.set('Enter a school name up to 120 characters.');
      return;
    }
    const form = new FormData();
    form.append('schoolName', name);
    form.append('removeLogo', String(this.removeLogo()));
    const logo = this.selectedLogo();
    if (logo) form.append('logo', logo);

    this.saving.set(true);
    this.error.set('');
    this.success.set('');
    this.api.updateSchoolBranding(form).subscribe({
      next: response => {
        this.branding.apply(response);
        this.schoolName.set(response.schoolName);
        this.logoUrl.set(this.toLogoUrl(response.logoPath));
        this.selectedLogo.set(null);
        this.removeLogo.set(false);
        this.clearPreviewUrl();
        this.saving.set(false);
        this.success.set('School branding saved.');
      },
      error: error => {
        this.saving.set(false);
        this.error.set(error.message);
      },
    });
  }

  displayedLogo(): string {
    return this.previewUrl ?? (this.removeLogo() ? '/skoolversa-mark.svg' : this.logoUrl() ?? '/skoolversa-mark.svg');
  }

  private toLogoUrl(path: string | null): string | null {
    return path ? `${API_BASE_URL}${path}` : null;
  }

  private clearPreviewUrl(): void {
    if (this.previewUrl) URL.revokeObjectURL(this.previewUrl);
    this.previewUrl = null;
  }
}
