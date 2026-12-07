import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, output, signal } from '@angular/core';
import { ApiService, SuperAdminDashboard } from '../../../core/api.service';
import { StatCardComponent } from '../../../shared/stat-card.component';

@Component({
  selector: 'app-super-admin-dashboard',
  standalone: true,
  imports: [CurrencyPipe, StatCardComponent],
  templateUrl: './super-admin-dashboard.component.html',
  styleUrl: './super-admin-dashboard.component.scss',
})
export class SuperAdminDashboardComponent implements OnInit {
  private readonly api = inject(ApiService);

  readonly navigate = output<'Schools' | 'Subscriptions'>();
  readonly dashboard = signal<SuperAdminDashboard | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly planDistribution = computed(
    () => this.dashboard()?.planDistribution.filter(plan => plan.subscriptionCount > 0) ?? [],
  );
  readonly largestPlanCount = computed(
    () => Math.max(1, ...this.planDistribution().map(plan => plan.subscriptionCount)),
  );

  ngOnInit(): void {
    this.api.superAdminDashboard().subscribe({
      next: dashboard => {
        this.dashboard.set(dashboard);
        this.loading.set(false);
      },
      error: error => {
        this.error.set(error.message);
        this.loading.set(false);
      },
    });
  }

  planWidth(subscriptionCount: number): string {
    return `${(subscriptionCount / this.largestPlanCount()) * 100}%`;
  }

  schoolStatusWidth(count: number): string {
    const total = this.dashboard()?.totalSchools ?? 0;
    return total === 0 ? '0%' : `${(count / total) * 100}%`;
  }

  formatCurrency(amount: number | null, currency: string): string {
    return amount === null
      ? 'Unavailable'
      : new Intl.NumberFormat('en-IN', { style: 'currency', currency }).format(amount);
  }

  planColor(planCode: string): string {
    switch (planCode) {
      case 'PREMIUM': return '#5c35c9';
      case 'STANDARD': return '#3868f4';
      case 'BASIC': return '#94a3b8';
      default: return '#0f9f8f';
    }
  }
}
