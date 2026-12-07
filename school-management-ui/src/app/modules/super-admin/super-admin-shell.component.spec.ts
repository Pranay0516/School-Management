import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { SuperAdminShellComponent } from './super-admin-shell.component';

describe('SuperAdminShellComponent', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SuperAdminShellComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('creates the component', async () => {
    const fixture = TestBed.createComponent(SuperAdminShellComponent);
    fixture.detectChanges();

    http.expectOne('http://localhost:8080/api/v1/super-admin/dashboard').flush({
      totalSchools: 0,
      activeSchools: 0,
      inactiveSchools: 0,
      totalStudents: 0,
      totalUsers: 0,
      adminAccountCount: 0,
      teacherAccountCount: 0,
      studentAccountCount: 0,
      activeSubscriptionCount: 0,
      pendingSubscriptionCount: 0,
      cancelledSubscriptionCount: 0,
      activeMonthlyEstimate: 0,
      pendingDueEstimate: 0,
      currency: 'INR',
      planDistribution: [],
      pendingSubscriptions: [],
      schools: [],
    });
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
    expect(fixture.componentInstance.page()).toBe('Dashboard');
    expect(fixture.nativeElement.textContent).toContain('Super Admin dashboard');
    expect(fixture.nativeElement.querySelector('.workspace-topbar')).toBeTruthy();
    expect(fixture.nativeElement.querySelector('.workspace-content')).toBeTruthy();
  });

  it('opens the subscription workspace from super-admin navigation', () => {
    const fixture = TestBed.createComponent(SuperAdminShellComponent);
    fixture.detectChanges();
    http.expectOne('http://localhost:8080/api/v1/super-admin/dashboard').flush({
      totalSchools: 0,
      activeSchools: 0,
      inactiveSchools: 0,
      totalStudents: 0,
      totalUsers: 0,
      adminAccountCount: 0,
      teacherAccountCount: 0,
      studentAccountCount: 0,
      activeSubscriptionCount: 0,
      pendingSubscriptionCount: 0,
      cancelledSubscriptionCount: 0,
      activeMonthlyEstimate: 0,
      pendingDueEstimate: 0,
      currency: 'INR',
      planDistribution: [],
      pendingSubscriptions: [],
      schools: [],
    });
    fixture.detectChanges();

    const subscriptionsButton = Array.from(
      fixture.nativeElement.querySelectorAll('.sa-nav-item') as NodeListOf<HTMLButtonElement>,
    ).find((button) => button.textContent?.includes('Subscriptions'));
    expect(subscriptionsButton).toBeTruthy();
    subscriptionsButton?.click();
    fixture.detectChanges();

    http.expectOne('http://localhost:8080/api/v1/super-admin/subscription-plans').flush([]);
    http.expectOne('http://localhost:8080/api/v1/super-admin/schools').flush([]);
    http.expectOne('http://localhost:8080/api/v1/super-admin/subscriptions').flush([]);
    http.expectOne('http://localhost:8080/api/v1/super-admin/custom-plan-enquiries').flush([]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Plans & subscriptions');
  });
});
