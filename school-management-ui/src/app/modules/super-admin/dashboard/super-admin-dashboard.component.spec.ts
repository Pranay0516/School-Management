import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { SuperAdminDashboardComponent } from './super-admin-dashboard.component';

describe('SuperAdminDashboardComponent', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SuperAdminDashboardComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('creates the component', async () => {
    const fixture = TestBed.createComponent(SuperAdminDashboardComponent);
    fixture.detectChanges();

    http.expectOne('http://localhost:8080/api/v1/super-admin/dashboard').flush({
      totalSchools: 12,
      activeSchools: 10,
      inactiveSchools: 2,
      totalStudents: 350,
      totalUsers: 390,
      adminAccountCount: 12,
      teacherAccountCount: 28,
      studentAccountCount: 350,
      activeSubscriptionCount: 8,
      pendingSubscriptionCount: 2,
      cancelledSubscriptionCount: 1,
      activeMonthlyEstimate: 120000,
      pendingDueEstimate: 20000,
      currency: 'INR',
      planDistribution: [
        { planCode: 'STANDARD', subscriptionCount: 5 },
        { planCode: 'BASIC', subscriptionCount: 3 },
      ],
      pendingSubscriptions: [{
        schoolName: 'North School',
        schoolCode: 'NS01',
        planCode: 'STANDARD',
        studentCount: 100,
        estimatedMonthlyTotal: 10000,
      }],
      schools: [{
        schoolId: 1,
        schoolName: 'North School',
        schoolCode: 'NS01',
        city: 'Pune',
        active: true,
        studentCount: 34,
        userCount: 42,
        adminAccountCount: 2,
        teacherAccountCount: 6,
        studentAccountCount: 34,
        planCode: 'STANDARD',
        subscriptionStatus: 'PENDING',
        planStudentLimit: 100,
        monthlyTotal: 10000,
        amountDueEstimate: 10000,
      }],
    });
    fixture.detectChanges();

    expect(fixture.componentInstance).toBeTruthy();
    expect(fixture.nativeElement.textContent).toContain('Super Admin dashboard');
    expect(fixture.nativeElement.textContent).toContain('North School');
    expect(fixture.nativeElement.textContent).toContain('Subscriptions by plan');
    expect(fixture.nativeElement.textContent).toContain('Schools and plan details');
    expect(fixture.nativeElement.textContent).toContain('PENDING AMOUNT ESTIMATE');
    expect(fixture.nativeElement.textContent).toContain('34');
  });
});
