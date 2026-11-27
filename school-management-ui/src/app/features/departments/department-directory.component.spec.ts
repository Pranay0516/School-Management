import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { DepartmentDirectoryComponent } from './department-directory.component';

describe('DepartmentDirectoryComponent', () => {
  const department = {
    id: 1,
    name: 'English',
    description: 'Language arts',
    teacherCount: 2,
  };
  const teachers = [
    { id: 1, employeeId: 'DEMO-TCH-1001', name: 'Asha Menon', department: 'English', subject: 'English' },
    { id: 2, employeeId: 'DEMO-TCH-1002', name: 'Kiran Rao', department: 'English', subject: 'Literature' },
    { id: 3, employeeId: 'DEMO-TCH-1003', name: 'Nisha Patel', department: 'Science', subject: 'Science' },
    { id: 4, employeeId: 'DEMO-TCH-1004', name: 'Unassigned Teacher', subject: 'General' },
  ];

  it('lists created departments and groups their assigned teachers', async () => {
    const api = {
      departments: vi.fn().mockReturnValue(of([
        department,
        { id: 2, name: 'Science', description: null, teacherCount: 1 },
      ])),
      teachers: vi.fn().mockReturnValue(of(teachers)),
    };

    await TestBed.configureTestingModule({
      imports: [DepartmentDirectoryComponent],
      providers: [{ provide: ApiService, useValue: api }],
    }).compileComponents();

    const fixture = TestBed.createComponent(DepartmentDirectoryComponent);
    fixture.detectChanges();

    const entries = fixture.componentInstance.departments();
    expect(entries).toHaveLength(2);
    expect(entries[0].teachers.map(teacher => teacher.name)).toEqual(['Asha Menon', 'Kiran Rao']);
    expect(fixture.nativeElement.textContent).toContain('2 departments');
    expect(fixture.nativeElement.textContent).toContain('Science');
  });

  it('creates a department through the admin API', async () => {
    const api = {
      departments: vi.fn().mockReturnValue(of([])),
      teachers: vi.fn().mockReturnValue(of([])),
      createDepartment: vi.fn().mockReturnValue(of({
        id: 8,
        name: 'Science',
        description: '',
        teacherCount: 0,
      })),
    };

    await TestBed.configureTestingModule({
      imports: [DepartmentDirectoryComponent],
      providers: [{ provide: ApiService, useValue: api }],
    }).compileComponents();

    const fixture = TestBed.createComponent(DepartmentDirectoryComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.openCreate();
    component.draft = { name: 'Science', description: 'Lab subjects' };
    component.save();

    expect(api.createDepartment).toHaveBeenCalledWith({
      name: 'Science',
      description: 'Lab subjects',
    });
  });
});
