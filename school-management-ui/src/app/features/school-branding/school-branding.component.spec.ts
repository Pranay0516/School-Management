import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { SchoolBrandingService } from '../../core/school-branding.service';
import { SchoolBrandingComponent } from './school-branding.component';

describe('SchoolBrandingComponent', () => {
  it('loads school name and submits branding to the API', async () => {
    const api = {
      schoolBranding: vi.fn().mockReturnValue(of({
        schoolName: 'Riverdale Academy',
        schoolCode: 'RIVERDALE',
        subdomain: 'riverdale',
        logoPath: null,
      })),
      updateSchoolBranding: vi.fn().mockReturnValue(of({
        schoolName: 'Riverdale International',
        schoolCode: 'RIVERDALE',
        subdomain: 'riverdale',
        logoPath: null,
      })),
    };
    const branding = { apply: vi.fn() };

    await TestBed.configureTestingModule({
      imports: [SchoolBrandingComponent],
      providers: [
        provideHttpClient(),
        { provide: ApiService, useValue: api },
        { provide: SchoolBrandingService, useValue: branding },
      ],
    }).compileComponents();

    const fixture = TestBed.createComponent(SchoolBrandingComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;

    expect(component.schoolName()).toBe('Riverdale Academy');
    component.schoolName.set('Riverdale International');
    component.save();

    expect(api.updateSchoolBranding).toHaveBeenCalledOnce();
    const form = api.updateSchoolBranding.mock.calls[0][0] as FormData;
    expect(form.get('schoolName')).toBe('Riverdale International');
    expect(form.get('removeLogo')).toBe('false');
    expect(branding.apply).toHaveBeenCalledWith({
      schoolName: 'Riverdale International',
      schoolCode: 'RIVERDALE',
      subdomain: 'riverdale',
      logoPath: null,
    });
  });

  it('does not submit an empty school name', async () => {
    const api = {
      schoolBranding: vi.fn().mockReturnValue(of({
        schoolName: 'Riverdale Academy',
        schoolCode: 'RIVERDALE',
        subdomain: 'riverdale',
        logoPath: null,
      })),
      updateSchoolBranding: vi.fn(),
    };

    await TestBed.configureTestingModule({
      imports: [SchoolBrandingComponent],
      providers: [
        provideHttpClient(),
        { provide: ApiService, useValue: api },
        { provide: SchoolBrandingService, useValue: { apply: vi.fn() } },
      ],
    }).compileComponents();

    const fixture = TestBed.createComponent(SchoolBrandingComponent);
    fixture.detectChanges();
    fixture.componentInstance.schoolName.set(' ');
    fixture.componentInstance.save();

    expect(api.updateSchoolBranding).not.toHaveBeenCalled();
    expect(fixture.componentInstance.error()).toContain('school name');
  });
});
