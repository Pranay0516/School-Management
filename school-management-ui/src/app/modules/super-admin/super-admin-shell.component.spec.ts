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

    http.expectOne('http://localhost:8080/api/v1/super-admin/schools').flush([]);
    expect(fixture.componentInstance).toBeTruthy();
    expect(fixture.nativeElement.querySelector('.workspace-topbar')).toBeTruthy();
    expect(fixture.nativeElement.querySelector('.workspace-content')).toBeTruthy();
  });

  it('opens the subscription workspace from super-admin navigation', () => {
    const fixture = TestBed.createComponent(SuperAdminShellComponent);
    fixture.detectChanges();
    http.expectOne('http://localhost:8080/api/v1/super-admin/schools').flush([]);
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
