import { CurrencyPipe, DatePipe, TitleCasePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  ApiService,
  CustomEnquiryStatus,
  CustomPlanEnquiry,
  PlanFeatureCode,
  PlanFeatureOption,
  SchoolSummary,
  SchoolSubscription,
  SubscriptionPlan,
  SubscriptionPlanCode,
  SubscriptionStatus,
} from '../../../core/api.service';

type SubscriptionTab = 'plans' | 'enquiries';

@Component({
  selector: 'app-subscriptions',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, FormsModule, TitleCasePipe],
  templateUrl: './subscriptions.component.html',
  styleUrl: './subscriptions.component.scss',
})
export class SubscriptionsComponent implements OnInit {
  private readonly api = inject(ApiService);

  readonly tabs: { id: SubscriptionTab; label: string }[] = [
    { id: 'plans', label: 'Plans & schools' },
    { id: 'enquiries', label: 'Custom enquiries' },
  ];
  readonly plans = signal<SubscriptionPlan[]>([]);
  readonly schools = signal<SchoolSummary[]>([]);
  readonly subscriptions = signal<SchoolSubscription[]>([]);
  readonly enquiries = signal<CustomPlanEnquiry[]>([]);
  readonly activeTab = signal<SubscriptionTab>('plans');
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly loadError = signal('');
  readonly actionError = signal('');
  readonly actionSuccess = signal('');
  readonly assigningPlan = signal<SubscriptionPlan | null>(null);
  readonly editingEntitlements = signal<SchoolSubscription | null>(null);
  readonly showCustomForm = signal(false);
  readonly updatingSchoolId = signal<number | null>(null);
  readonly updatingEnquiryId = signal<number | null>(null);

  selectedSchoolId: number | null = null;
  studentCount = 100;
  entitlementStudentCount = 100;
  enabledFeatureCodes: PlanFeatureCode[] = [];
  enquiry = {
    contactName: '',
    email: '',
    institutionName: '',
    studentCount: 100,
    requirements: '',
  };

  ngOnInit(): void {
    this.loadData();
  }

  loadData(): void {
    this.loading.set(true);
    this.loadError.set('');
    this.api.loadSubscriptionWorkspace().subscribe({
      next: (data) => {
        this.plans.set(data.plans);
        this.schools.set(data.schools);
        this.subscriptions.set(data.subscriptions);
        this.enquiries.set(data.enquiries);
        this.loading.set(false);
      },
      error: (error: Error) => {
        this.loadError.set(error.message);
        this.loading.set(false);
      },
    });
  }

  openAssignment(plan: SubscriptionPlan): void {
    this.assigningPlan.set(plan);
    this.selectedSchoolId = null;
    this.studentCount = plan.minimumStudents;
    this.actionError.set('');
  }

  assignPlan(): void {
    const plan = this.assigningPlan();
    if (!plan || this.selectedSchoolId === null || this.studentCount < plan.minimumStudents || this.saving()) {
      return;
    }

    this.saving.set(true);
    this.actionError.set('');
    this.api.assignSchoolSubscription(
      this.selectedSchoolId,
      plan.code,
      this.studentCount,
    ).subscribe({
      next: (subscription) => {
        this.subscriptions.update((current) => [
          subscription,
          ...current.filter((item) => item.schoolId !== subscription.schoolId),
        ]);
        this.assigningPlan.set(null);
        this.saving.set(false);
        this.actionSuccess.set(`${plan.name} plan saved as pending for ${subscription.schoolName}.`);
      },
      error: (error: Error) => {
        this.actionError.set(error.message);
        this.saving.set(false);
      },
    });
  }

  updateSubscriptionStatus(
    subscription: SchoolSubscription,
    status: SubscriptionStatus,
  ): void {
    if (this.updatingSchoolId() !== null) return;
    this.updatingSchoolId.set(subscription.schoolId);
    this.actionError.set('');
    this.actionSuccess.set('');
    this.api.updateSchoolSubscriptionStatus(subscription.schoolId, status).subscribe({
      next: (updated) => {
        this.subscriptions.update((current) =>
          current.map((item) => item.schoolId === updated.schoolId ? updated : item),
        );
        this.updatingSchoolId.set(null);
        this.actionSuccess.set(`${updated.schoolName} subscription is now ${updated.status.toLowerCase()}.`);
      },
      error: (error: Error) => {
        this.actionError.set(error.message);
        this.updatingSchoolId.set(null);
      },
    });
  }

  openEntitlements(subscription: SchoolSubscription): void {
    this.editingEntitlements.set(subscription);
    this.entitlementStudentCount = subscription.studentCount;
    this.enabledFeatureCodes = [...subscription.enabledFeatures];
    this.actionError.set('');
    this.actionSuccess.set('');
  }

  featureOptions(subscription: SchoolSubscription): PlanFeatureOption[] {
    return this.plans().find(plan => plan.code === subscription.planCode)?.featureOptions ?? [];
  }

  handleFeatureChange(code: PlanFeatureCode, event: Event): void {
    if (!(event.target instanceof HTMLInputElement)) return;
    const enabled = event.target.checked;
    this.enabledFeatureCodes = enabled
      ? [...new Set([...this.enabledFeatureCodes, code])]
      : this.enabledFeatureCodes.filter(feature => feature !== code);
  }

  saveEntitlements(): void {
    const subscription = this.editingEntitlements();
    if (!subscription || this.saving()
        || this.entitlementStudentCount < 100 || this.entitlementStudentCount > 1_000_000) {
      return;
    }

    this.saving.set(true);
    this.actionError.set('');
    this.api.updateSchoolSubscriptionEntitlements(
      subscription.schoolId,
      this.entitlementStudentCount,
      this.enabledFeatureCodes,
    ).subscribe({
      next: updated => {
        this.subscriptions.update(current =>
          current.map(item => item.schoolId === updated.schoolId ? updated : item),
        );
        this.editingEntitlements.set(null);
        this.saving.set(false);
        this.actionSuccess.set(`${updated.schoolName} restrictions and feature access were saved.`);
      },
      error: (error: Error) => {
        this.actionError.set(error.message);
        this.saving.set(false);
      },
    });
  }

  openCustomForm(): void {
    this.enquiry = {
      contactName: '',
      email: '',
      institutionName: '',
      studentCount: 100,
      requirements: '',
    };
    this.actionError.set('');
    this.showCustomForm.set(true);
  }

  submitCustomEnquiry(): void {
    if (this.saving() || this.enquiry.studentCount < 100) return;
    this.saving.set(true);
    this.actionError.set('');
    this.api.createCustomPlanEnquiry(this.enquiry).subscribe({
      next: (created) => {
        this.enquiries.update((current) => [created, ...current]);
        this.showCustomForm.set(false);
        this.activeTab.set('enquiries');
        this.saving.set(false);
        this.actionSuccess.set('Custom plan enquiry received.');
      },
      error: (error: Error) => {
        this.actionError.set(error.message);
        this.saving.set(false);
      },
    });
  }

  advanceEnquiry(enquiry: CustomPlanEnquiry): void {
    const status: CustomEnquiryStatus = enquiry.status === 'NEW' ? 'CONTACTED' : 'CLOSED';
    this.updatingEnquiryId.set(enquiry.id);
    this.actionError.set('');
    this.api.updateCustomPlanEnquiryStatus(enquiry.id, status).subscribe({
      next: (updated) => {
        this.enquiries.update((current) =>
          current.map((item) => item.id === updated.id ? updated : item),
        );
        this.updatingEnquiryId.set(null);
      },
      error: (error: Error) => {
        this.actionError.set(error.message);
        this.updatingEnquiryId.set(null);
      },
    });
  }

  closeCustomForm(): void {
    if (!this.saving()) this.showCustomForm.set(false);
  }

  priceLabel(plan: SubscriptionPlan): string {
    return plan.monthlyPricePerStudent === null
      ? 'Contact us'
      : `₹${plan.monthlyPricePerStudent}`;
  }

  planName(code: SubscriptionPlanCode): string {
    return this.plans().find((plan) => plan.code === code)?.name ?? code;
  }
}
