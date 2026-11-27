import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { ApiService, MenuConfiguration } from '../../core/api.service';
import { MenuManagementComponent } from './menu-management.component';

describe('MenuManagementComponent', () => {
  const menus: MenuConfiguration[] = [
    {
      id: 1,
      title: 'Students',
      active: true,
      roles: ['ADMIN', 'TEACHER'],
      allowedRoles: ['ADMIN', 'TEACHER'],
      feature: 'STUDENT_MANAGEMENT',
      featureAvailable: true,
    },
    {
      id: 2,
      title: 'Menu Management',
      active: true,
      roles: ['ADMIN'],
      allowedRoles: ['ADMIN'],
      feature: null,
      featureAvailable: true,
    },
  ];

  it('loads persisted role menu settings and keeps admin settings visible', async () => {
    const api = { menuConfigurations: vi.fn().mockReturnValue(of(menus)) };
    await TestBed.configureTestingModule({
      imports: [MenuManagementComponent],
      providers: [{ provide: ApiService, useValue: api }],
    }).compileComponents();

    const fixture = TestBed.createComponent(MenuManagementComponent);
    fixture.detectChanges();

    expect(fixture.componentInstance.menus()).toEqual(menus);
    expect(fixture.componentInstance.canToggle(menus[1])).toBe(false);
    expect(fixture.componentInstance.canToggle({
      ...menus[0],
      featureAvailable: false,
    })).toBe(false);
    expect(fixture.nativeElement.textContent).toContain('Choose menus for each role');
  });

  it('saves menu visibility for the selected role only', async () => {
    const api = {
      menuConfigurations: vi.fn().mockReturnValue(of(menus)),
      setMenuVisibility: vi.fn().mockReturnValue(of({
        ...menus[0],
        roles: ['ADMIN'],
      })),
    };
    await TestBed.configureTestingModule({
      imports: [MenuManagementComponent],
      providers: [{ provide: ApiService, useValue: api }],
    }).compileComponents();

    const fixture = TestBed.createComponent(MenuManagementComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.selectedRole.set('TEACHER');
    component.toggle(menus[0]);

    expect(api.setMenuVisibility).toHaveBeenCalledWith(1, 'TEACHER', false);
    expect(component.menus()[0].roles).toEqual(['ADMIN']);
  });
});
