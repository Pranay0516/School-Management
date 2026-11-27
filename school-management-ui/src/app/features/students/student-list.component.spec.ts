import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { StudentListComponent } from './student-list.component';
import { API_BASE_URL } from '../../core/api-base';

describe('StudentListComponent', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [StudentListComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('creates the component', async () => {
    const fixture = TestBed.createComponent(StudentListComponent);
    fixture.detectChanges();

    expect(fixture.componentInstance).toBeTruthy();
    http.expectOne(`${API_BASE_URL}/students`).flush([]);
  });

  it('creates a student and login account together using the supplied email and password', () => {
    const fixture = TestBed.createComponent(StudentListComponent);
    fixture.detectChanges();
    http.expectOne(`${API_BASE_URL}/students`).flush([]);

    const component = fixture.componentInstance;
    component.openAdd();
    component.draft = {
      admissionNo: '',
      name: 'Taylor Student',
      email: 'taylor@example.test',
      className: 'Class VII',
      section: 'A',
      parentName: 'Morgan Student',
      parentPhone: '555-0102',
      parentRelationship: 'Parent',
      dateOfBirth: '2012-04-03',
      address: 'School address',
      gender: 'FEMALE',
      status: 'ACTIVE',
    };
    component.newPassword = 'StrongPassword123';
    component.identityDraft = {
      phone: '555-0103',
      governmentIdType: 'AADHAAR',
      governmentIdNumber: '123456789012',
    };
    component.identityProof = new File(['%PDF-1.4 test'], 'proof.pdf', { type: 'application/pdf' });
    component.save();

    const request = http.expectOne(`${API_BASE_URL}/v1/admin/members`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toBeInstanceOf(FormData);
    const formData = request.request.body as FormData;
    expect(formData.get('identityProof')).toBeInstanceOf(File);
    expect(formData.get('member')).toBeInstanceOf(Blob);
    expect((formData.get('member') as Blob).type).toBe('application/json');
    request.flush({
      customId: 'DEMO101-STD-2001',
      username: 'taylor@example.test',
      role: 'STUDENT',
      name: 'Taylor Student',
      email: 'taylor@example.test',
    });
    http.expectOne(`${API_BASE_URL}/students`).flush([]);

    expect(component.lastCreated()?.username).toBe('taylor@example.test');
  });

  it('requires a 12-character password before creating a student', () => {
    const fixture = TestBed.createComponent(StudentListComponent);
    const component = fixture.componentInstance;
    component.openAdd();
    component.draft.name = 'Taylor Student';
    component.draft.email = 'taylor@example.test';
    component.draft.className = 'Class VII';
    component.newPassword = 'short';

    component.save();

    expect(component.formError()).toBe('Password must contain at least 12 characters.');
  });
});
