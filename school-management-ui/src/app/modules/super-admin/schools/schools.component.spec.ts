import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { SchoolsComponent } from './schools.component';

function fillValidSchoolForm(
  component: SchoolsComponent,
  subdomain = 'north-school',
  adminPassword = 'School8!',
): void {
  component.form.setValue({
    schoolName: 'North School',
    schoolCode: 'NS01',
    subdomain,
    city: 'Pune',
    adminName: 'Alex Admin',
    adminEmail: 'admin@north.example',
    adminPassword,
    adminPhone: '555-0101',
    adminGovernmentIdType: 'AADHAAR',
    adminGovernmentIdNumber: '123456789012',
  });
  component.selectedIdentityProof.set(
    new File(['%PDF-1.4 test'], 'admin-proof.pdf', { type: 'application/pdf' }),
  );
}

describe('SchoolsComponent', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SchoolsComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('loads registered schools from the API', () => {
    const fixture = TestBed.createComponent(SchoolsComponent);
    fixture.detectChanges();
    http.expectOne('http://localhost:8080/api/v1/super-admin/schools').flush([]);
    expect(fixture.componentInstance.schools()).toEqual([]);
  });

  it('shows each school custom ID and allows holding, disabling, or activating it', () => {
    const fixture = TestBed.createComponent(SchoolsComponent);
    fixture.detectChanges();
    http.expectOne('http://localhost:8080/api/v1/super-admin/schools').flush([{
      schoolId: 1,
      schoolName: 'North School',
      schoolCode: 'NS01',
      subdomain: 'north-school',
      city: 'Pune',
      active: true,
      adminCustomId: 'NS01-ADM-0001',
    }]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Custom ID');
    expect(fixture.nativeElement.textContent).toContain('NS01-ADM-0001');
    expect(fixture.nativeElement.textContent).toContain('north-school.skoolversa.in');
    expect(fixture.nativeElement.textContent).toContain('Hold');
    expect(fixture.nativeElement.textContent).toContain('Disable');

    fixture.componentInstance.setSchoolActive(fixture.componentInstance.schools()[0], false);
    const request = http.expectOne('http://localhost:8080/api/v1/super-admin/schools/1/status');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ active: false });
    request.flush({
      schoolId: 1,
      schoolName: 'North School',
      schoolCode: 'NS01',
      subdomain: 'north-school',
      city: 'Pune',
      active: false,
      adminCustomId: 'NS01-ADM-0001',
    });
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Inactive');
    expect(fixture.nativeElement.textContent).toContain('Activate');
  });

  it('loads school details with student, account, and pending-plan totals', () => {
    const fixture = TestBed.createComponent(SchoolsComponent);
    fixture.detectChanges();
    http.expectOne('http://localhost:8080/api/v1/super-admin/schools').flush([{
      schoolId: 1,
      schoolName: 'North School',
      schoolCode: 'NS01',
      subdomain: 'north-school',
      city: 'Pune',
      active: true,
      adminCustomId: 'NS01-ADM-0001',
    }]);
    fixture.detectChanges();

    const detailsButton = fixture.nativeElement.querySelector(
      'button[aria-label="View details for North School"]',
    ) as HTMLButtonElement;
    detailsButton.click();
    const request = http.expectOne('http://localhost:8080/api/v1/super-admin/schools/1/details');
    expect(request.request.method).toBe('GET');
    request.flush({
      schoolId: 1,
      schoolName: 'North School',
      schoolCode: 'NS01',
      subdomain: 'north-school',
      city: 'Pune',
      active: true,
      adminCustomId: 'NS01-ADM-0001',
      studentCount: 34,
      userCount: 42,
      adminAccountCount: 2,
      teacherAccountCount: 6,
      studentAccountCount: 34,
      planCode: 'STANDARD',
      subscriptionStatus: 'PENDING',
      subscriptionStudentCount: 100,
      monthlyTotal: 10000,
      amountDue: 10000,
      currency: 'INR',
    });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Students enrolled');
    expect(fixture.nativeElement.textContent).toContain('34');
    expect(fixture.nativeElement.textContent).toContain('User accounts created');
    expect(fixture.nativeElement.textContent).toContain('Admin accounts');
    expect(fixture.nativeElement.textContent).toContain('42');
    expect(fixture.nativeElement.textContent).toContain('PENDING');
    expect(fixture.nativeElement.textContent).toContain('Amount due');
    expect(fixture.nativeElement.textContent).toContain('Actual invoices and payments are not tracked here yet.');
  });

  it('creates a school with its primary admin and shows the generated ID', () => {
    const fixture = TestBed.createComponent(SchoolsComponent);
    fixture.detectChanges();
    http.expectOne('http://localhost:8080/api/v1/super-admin/schools').flush([]);

    const component = fixture.componentInstance;
    component.openCreate();
    fillValidSchoolForm(component);
    component.createSchool();

    const request = http.expectOne('http://localhost:8080/api/v1/super-admin/schools');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toBeInstanceOf(FormData);
    const formData = request.request.body as FormData;
    expect(formData.get('identityProof')).toBeInstanceOf(File);
    expect(formData.get('school')).toBeInstanceOf(Blob);
    request.flush({
      schoolId: 1,
      schoolName: 'North School',
      schoolCode: 'NS01',
      subdomain: 'north-school',
      city: 'Pune',
      active: true,
      adminCustomId: 'NS01-ADM-0001',
      adminEmail: 'admin@north.example',
    });

    http.expectOne('http://localhost:8080/api/v1/super-admin/schools').flush([]);
    fixture.detectChanges();

    expect(component.lastCreated()?.adminCustomId).toBe('NS01-ADM-0001');
    expect(fixture.nativeElement.textContent).toContain('north-school.skoolversa.in');
  });

  it('uploads the logo and required admin proof as part of school creation', async () => {
    const fixture = TestBed.createComponent(SchoolsComponent);
    fixture.detectChanges();
    http.expectOne('http://localhost:8080/api/v1/super-admin/schools').flush([]);

    const component = fixture.componentInstance;
    component.openCreate();
    fillValidSchoolForm(component);
    const logo = new File(['png-data'], 'school-logo.png', { type: 'image/png' });
    component.selectedLogo.set(logo);
    component.createSchool();

    const request = http.expectOne('http://localhost:8080/api/v1/super-admin/schools');
    expect(request.request.body).toBeInstanceOf(FormData);
    const formData = request.request.body as FormData;
    expect(formData.get('logo')).toBeInstanceOf(File);
    expect((formData.get('logo') as File).name).toBe('school-logo.png');
    expect(formData.get('identityProof')).toBeInstanceOf(File);
    expect((formData.get('school') as Blob).type).toBe('application/json');
    expect((formData.get('school') as Blob).size).toBeGreaterThan(0);
    request.flush({
      schoolId: 1,
      schoolName: 'North School',
      schoolCode: 'NS01',
      subdomain: 'north-school',
      city: 'Pune',
      active: true,
      adminCustomId: 'NS01-ADM-0001',
      adminEmail: 'admin@north.example',
    });
    http.expectOne('http://localhost:8080/api/v1/super-admin/schools').flush([]);
  });

  it('allows a school row to open the primary admin password editor and update the password', () => {
    const fixture = TestBed.createComponent(SchoolsComponent);
    fixture.detectChanges();
    http.expectOne('http://localhost:8080/api/v1/super-admin/schools').flush([{
      schoolId: 1,
      schoolName: 'North School',
      schoolCode: 'NS01',
      subdomain: 'north-school',
      city: 'Pune',
      active: true,
      adminCustomId: 'NS01-ADM-0001',
    }]);
    fixture.detectChanges();

    const editButton = fixture.nativeElement.querySelector(
      'button[aria-label="Edit primary admin password for North School"]',
    ) as HTMLButtonElement;
    editButton.click();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Edit primary admin password');

    const component = fixture.componentInstance;
    component.passwordForm.setValue({ password: 'NewSchool8!' });
    component.changeAdminPassword();

    const request = http.expectOne(
      'http://localhost:8080/api/v1/super-admin/schools/1/admin-password',
    );
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ password: 'NewSchool8!' });
    request.flush(null);
    expect(component.passwordSuccess()).toContain('North School');
    expect(component.passwordSchool()).toBeNull();
  });

  it('offers password editing from the newly registered school banner', () => {
    const fixture = TestBed.createComponent(SchoolsComponent);
    fixture.detectChanges();
    http.expectOne('http://localhost:8080/api/v1/super-admin/schools').flush([]);

    const component = fixture.componentInstance;
    component.lastCreated.set({
      schoolId: 2,
      schoolName: 'North School',
      schoolCode: 'NS01',
      subdomain: 'north-school',
      city: 'Pune',
      active: true,
      adminCustomId: 'NS01-ADM-0001',
      adminEmail: 'admin@north.example',
    });
    fixture.detectChanges();

    const editButton = fixture.nativeElement.querySelector('.created-banner .edit-password-btn') as HTMLButtonElement;
    editButton.click();
    fixture.detectChanges();

    expect(component.passwordAdminId()).toBe('NS01-ADM-0001');
    expect(fixture.nativeElement.textContent).toContain('NS01-ADM-0001');
    expect(fixture.nativeElement.textContent).toContain('Edit primary admin password');
  });

  it('rejects invalid school subdomains before sending the request', () => {
    const fixture = TestBed.createComponent(SchoolsComponent);
    fixture.detectChanges();
    http.expectOne('http://localhost:8080/api/v1/super-admin/schools').flush([]);

    const component = fixture.componentInstance;
    component.openCreate();
    fillValidSchoolForm(component, 'north-');
    component.createSchool();

    expect(component.form.controls.subdomain.invalid).toBe(true);
    http.expectNone('http://localhost:8080/api/v1/super-admin/schools', 'invalid subdomain');
  });

  it('shows the password requirement and does not submit an invalid password', () => {
    const fixture = TestBed.createComponent(SchoolsComponent);
    fixture.detectChanges();
    http.expectOne('http://localhost:8080/api/v1/super-admin/schools').flush([]);

    const component = fixture.componentInstance;
    component.openCreate();
    fillValidSchoolForm(component, 'north-school', 'short7!');
    component.createSchool();
    fixture.detectChanges();

    expect(component.form.controls.adminPassword.touched).toBe(true);
    expect(fixture.nativeElement.textContent).toContain('Password must be at least 8 characters.');
    http.expectNone('http://localhost:8080/api/v1/super-admin/schools', 'invalid form');
  });
});
