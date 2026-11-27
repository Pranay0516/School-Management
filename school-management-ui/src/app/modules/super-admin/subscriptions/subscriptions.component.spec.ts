import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { SchoolSubscription } from '../../../core/api.service';
import { SubscriptionsComponent } from './subscriptions.component';

describe('SubscriptionsComponent', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SubscriptionsComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('loads the plan catalogue, schools, assignments, and custom enquiries', () => {
    const fixture = TestBed.createComponent(SubscriptionsComponent);
    fixture.detectChanges();
    flushWorkspace();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Plans & subscriptions');
    expect(fixture.nativeElement.textContent).toContain('₹50');
    expect(fixture.nativeElement.textContent).toContain('₹100');
    expect(fixture.nativeElement.textContent).toContain('₹150');
    expect(fixture.nativeElement.textContent).toContain('Contact us');
    expect(fixture.nativeElement.textContent).toContain('Attendance Management');
  });

  it('assigns a selected plan to a school as a pending subscription', () => {
    const fixture = TestBed.createComponent(SubscriptionsComponent);
    fixture.detectChanges();
    flushWorkspace();

    const component = fixture.componentInstance;
    component.openAssignment(component.plans()[1]);
    component.selectedSchoolId = 3;
    component.studentCount = 140;
    component.assignPlan();

    const request = http.expectOne(
      'http://localhost:8080/api/v1/super-admin/schools/3/subscription',
    );
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ planCode: 'STANDARD', studentCount: 140 });
    request.flush(subscription());

    expect(component.subscriptions()[0].status).toBe('PENDING');
    expect(component.actionSuccess()).toContain('pending');
  });

  it('saves per-school student limits and feature overrides', () => {
    const fixture = TestBed.createComponent(SubscriptionsComponent);
    fixture.detectChanges();
    flushWorkspace();

    const component = fixture.componentInstance;
    const assigned = subscription();
    component.subscriptions.set([assigned]);
    component.openEntitlements(assigned);
    component.entitlementStudentCount = 180;
    component.enabledFeatureCodes = ['STUDENT_MANAGEMENT', 'ATTENDANCE'];
    component.saveEntitlements();

    const request = http.expectOne(
      'http://localhost:8080/api/v1/super-admin/schools/3/subscription/entitlements',
    );
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({
      studentCount: 180,
      featureCodes: ['STUDENT_MANAGEMENT', 'ATTENDANCE'],
    });
    request.flush({ ...assigned, studentCount: 180, enabledFeatures: ['STUDENT_MANAGEMENT', 'ATTENDANCE'] });

    expect(component.subscriptions()[0].studentCount).toBe(180);
    expect(component.editingEntitlements()).toBeNull();
  });

  it('submits a custom plan enquiry and displays it in the enquiries tab', () => {
    const fixture = TestBed.createComponent(SubscriptionsComponent);
    fixture.detectChanges();
    flushWorkspace();

    const component = fixture.componentInstance;
    component.enquiry = {
      contactName: 'Alex Admin',
      email: 'alex@north.example',
      institutionName: 'North School',
      studentCount: 220,
      requirements: 'Branch management',
    };
    component.submitCustomEnquiry();

    const request = http.expectOne(
      'http://localhost:8080/api/v1/super-admin/custom-plan-enquiries',
    );
    expect(request.request.method).toBe('POST');
    expect(request.request.body.institutionName).toBe('North School');
    request.flush({
      id: 8,
      ...component.enquiry,
      status: 'NEW',
      createdAt: '2026-11-27T00:00:00Z',
    });

    expect(component.activeTab()).toBe('enquiries');
    expect(component.enquiries()[0].status).toBe('NEW');
  });

  function flushWorkspace(): void {
    http.expectOne('http://localhost:8080/api/v1/super-admin/subscription-plans').flush([
      {
        code: 'BASIC',
        name: 'Basic',
        description: 'Core school tools.',
        monthlyPricePerStudent: 50,
        currency: 'INR',
        minimumStudents: 100,
        features: ['Attendance Management'],
        featureOptions: [],
      },
      {
        code: 'STANDARD',
        name: 'Standard',
        description: 'More features.',
        monthlyPricePerStudent: 100,
        currency: 'INR',
        minimumStudents: 100,
        features: ['Transport Management'],
        featureOptions: [
          {
            code: 'STUDENT_MANAGEMENT',
            label: 'Student management',
            description: 'Student accounts.',
            includedByDefault: true,
            availableInApp: true,
          },
          {
            code: 'ATTENDANCE',
            label: 'Attendance',
            description: 'Track attendance.',
            includedByDefault: true,
            availableInApp: true,
          },
        ],
      },
      {
        code: 'PREMIUM',
        name: 'Premium',
        description: 'Advanced features.',
        monthlyPricePerStudent: 150,
        currency: 'INR',
        minimumStudents: 100,
        features: ['AI Mock Test'],
        featureOptions: [],
      },
      {
        code: 'CUSTOM',
        name: 'Custom',
        description: 'Tailored features.',
        monthlyPricePerStudent: null,
        currency: 'INR',
        minimumStudents: 100,
        features: ['Custom integrations'],
        featureOptions: [],
      },
    ]);
    http.expectOne('http://localhost:8080/api/v1/super-admin/schools').flush([
      {
        schoolId: 3,
        schoolName: 'North School',
        schoolCode: 'NORTH',
        subdomain: 'north-school',
        city: 'Pune',
        active: true,
        adminCustomId: 'NORTH-ADM-0001',
      },
    ]);
    http.expectOne('http://localhost:8080/api/v1/super-admin/subscriptions').flush([]);
    http.expectOne('http://localhost:8080/api/v1/super-admin/custom-plan-enquiries').flush([]);
  }

  function subscription(): SchoolSubscription {
    return {
      id: 2,
      schoolId: 3,
      schoolName: 'North School',
      schoolCode: 'NORTH',
      planCode: 'STANDARD',
      studentCount: 140,
      monthlyPricePerStudent: 100,
      estimatedMonthlyTotal: 14000,
      currency: 'INR',
      status: 'PENDING',
      featureOverridesConfigured: false,
      enabledFeatures: ['STUDENT_MANAGEMENT', 'ATTENDANCE', 'SMS_NOTIFICATIONS'],
      createdAt: '2026-11-27T00:00:00Z',
      updatedAt: '2026-11-27T00:00:00Z',
    };
  }
});
