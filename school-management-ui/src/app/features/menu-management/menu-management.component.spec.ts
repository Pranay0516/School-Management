import { TestBed } from '@angular/core/testing';
import { MenuManagementComponent } from './menu-management.component';

describe('MenuManagementComponent', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MenuManagementComponent],
    }).compileComponents();
  });

  it('creates the component', () => {
    const fixture = TestBed.createComponent(MenuManagementComponent);
    fixture.detectChanges();

    expect(fixture.componentInstance).toBeTruthy();
  });

  it('uses the shared page header and does not render menu creation controls', () => {
    const fixture = TestBed.createComponent(MenuManagementComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('ef-page-header')).toBeTruthy();
    expect(fixture.nativeElement.textContent).toContain('Role permissions');
    expect(fixture.nativeElement.textContent).not.toContain('Add a menu');
    expect(fixture.nativeElement.querySelector('form')).toBeNull();
  });

  it('updates role access for a menu', () => {
    const component = TestBed.createComponent(MenuManagementComponent).componentInstance;
    const studentsMenu = component.menus().find((menu) => menu.title === 'Students')!;

    component.toggle(studentsMenu, 'TEACHER');

    expect(component.menus().find((menu) => menu.title === 'Students')?.access).toEqual(['ADMIN']);
  });
});
