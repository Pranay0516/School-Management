import { Injectable, inject, signal } from '@angular/core';
import { API_BASE_URL } from './api-base';
import { ApiService, SchoolBranding } from './api.service';

export interface SchoolBrandView {
  schoolName: string;
  schoolCode: string | null;
  logoUrl: string;
}

const DEFAULT_BRAND: SchoolBrandView = {
  schoolName: 'Skoolversa',
  schoolCode: null,
  logoUrl: '/skoolversa-mark.svg',
};

@Injectable({ providedIn: 'root' })
export class SchoolBrandingService {
  private readonly api = inject(ApiService);
  readonly current = signal<SchoolBrandView>(DEFAULT_BRAND);
  readonly error = signal('');
  readonly tenantSlug = this.resolveTenantSlug();

  loadForCurrentLocation(): void {
    if (!this.tenantSlug) return;
    this.error.set('');
    this.api.publicSchoolBranding(this.tenantSlug).subscribe({
      next: branding => this.apply(branding),
      error: () => {
        this.current.set(DEFAULT_BRAND);
        this.error.set('School branding could not be loaded. Showing Skoolversa by default.');
      },
    });
  }

  apply(branding: SchoolBranding): void {
    this.current.set({
      schoolName: branding.schoolName,
      schoolCode: branding.schoolCode,
      logoUrl: branding.logoPath ? `${API_BASE_URL}${branding.logoPath}` : DEFAULT_BRAND.logoUrl,
    });
    this.error.set('');
    if (typeof document !== 'undefined') {
      document.title = `${branding.schoolName} | School Management Software`;
    }
  }

  private resolveTenantSlug(): string | null {
    if (typeof window === 'undefined') return null;
    const hostname = window.location.hostname.toLowerCase();
    if (hostname.endsWith('.localhost')) {
      return this.validSlug(hostname.slice(0, -'.localhost'.length).split('.')[0]);
    }
    const labels = hostname.split('.');
    if (labels.length < 3 || ['www', 'app', 'api'].includes(labels[0])) return null;
    return this.validSlug(labels[0]);
  }

  private validSlug(value: string | undefined): string | null {
    return value && /^[a-z0-9](?:[a-z0-9-]{0,30}[a-z0-9])$/.test(value) ? value : null;
  }
}
