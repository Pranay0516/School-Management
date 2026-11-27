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
      status: 'ACTIVE',
    };
    component.newPassword = 'StrongPassword123';
    component.save();

    const request = http.expectOne(`${API_BASE_URL}/v1/admin/members`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toMatchObject({
      name: 'Taylor Student',
      email: 'taylor@example.test',
      password: 'StrongPassword123',
      role: 'STUDENT',
      className: 'Class VII',
      section: 'A',
    });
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
