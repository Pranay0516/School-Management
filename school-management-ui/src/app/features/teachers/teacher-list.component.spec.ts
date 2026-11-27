import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { TeacherListComponent } from './teacher-list.component';
import { API_BASE_URL } from '../../core/api-base';

describe('TeacherListComponent', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TeacherListComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('creates the component', async () => {
    const fixture = TestBed.createComponent(TeacherListComponent);
    fixture.detectChanges();

    expect(fixture.componentInstance).toBeTruthy();
    http.expectOne(`${API_BASE_URL}/teachers`).flush([]);
    http.expectOne(`${API_BASE_URL}/teachers/accounts`).flush([]);
    http.expectOne(`${API_BASE_URL}/v1/admin/departments`).flush([]);
  });

  it('creates a teacher and login account together using the supplied email and password', () => {
    const fixture = TestBed.createComponent(TeacherListComponent);
    fixture.detectChanges();
    http.expectOne(`${API_BASE_URL}/teachers`).flush([]);
    http.expectOne(`${API_BASE_URL}/teachers/accounts`).flush([]);
    http.expectOne(`${API_BASE_URL}/v1/admin/departments`).flush([]);

    const component = fixture.componentInstance;
    component.openAdd();
    component.draft = {
      employeeId: '',
      name: 'Jamie Teacher',
      email: 'jamie@example.test',
      subject: 'Science',
      className: 'Class VII',
      phone: '555-0101',
      status: 'ACTIVE',
    };
    component.newPassword = 'StrongPassword123';
    component.identityDraft = { governmentIdType: 'PAN', governmentIdNumber: 'ABC1234567' };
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
      customId: 'DEMO101-TCH-1001',
      username: 'jamie@example.test',
      role: 'TEACHER',
      name: 'Jamie Teacher',
      email: 'jamie@example.test',
    });
    http.expectOne(`${API_BASE_URL}/teachers`).flush([]);
    http.expectOne(`${API_BASE_URL}/teachers/accounts`).flush([]);
    http.expectOne(`${API_BASE_URL}/v1/admin/departments`).flush([]);

    expect(component.lastCreated()?.username).toBe('jamie@example.test');
  });

  it('requires a 12-character password before creating a teacher', () => {
    const fixture = TestBed.createComponent(TeacherListComponent);
    const component = fixture.componentInstance;
    component.openAdd();
    component.draft.name = 'Jamie Teacher';
    component.draft.email = 'jamie@example.test';
    component.newPassword = 'short';

    component.save();

    expect(component.formError()).toBe('Password must contain at least 12 characters.');
  });
});
