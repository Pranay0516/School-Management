import { TitleCasePipe } from '@angular/common';
import { Component, OnInit, inject, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, MenuConfiguration } from '../../core/api.service';
import { PageHeaderComponent } from '../../shared/page-header.component';

type MenuRole = 'ADMIN' | 'TEACHER' | 'STUDENT' | 'PARENT';

@Component({
  selector: 'app-menu-management',
  standalone: true,
  imports: [FormsModule, PageHeaderComponent, TitleCasePipe],
  templateUrl: './menu-management.component.html',
  styleUrl: './menu-management.component.scss',
})
export class MenuManagementComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly roles: MenuRole[] = ['ADMIN', 'TEACHER', 'STUDENT', 'PARENT'];
  readonly menus = signal<MenuConfiguration[]>([]);
  readonly selectedRole = signal<MenuRole>('ADMIN');
  readonly loading = signal(true);
  readonly savingMenuId = signal<number | null>(null);
  readonly error = signal('');
  readonly visibilityChanged = output<void>();

  ngOnInit(): void {
    this.load();
  }

  isVisible(menu: MenuConfiguration): boolean {
    return menu.roles.includes(this.selectedRole());
  }

  canToggle(menu: MenuConfiguration): boolean {
    const role = this.selectedRole();
    return menu.featureAvailable
      && menu.allowedRoles.includes(role)
      && !(menu.title === 'Menu Management' && role === 'ADMIN');
  }

  toggle(menu: MenuConfiguration): void {
    if (!this.canToggle(menu) || this.savingMenuId() !== null) return;
    const visible = !this.isVisible(menu);
    this.savingMenuId.set(menu.id);
    this.error.set('');
    this.api.setMenuVisibility(menu.id, this.selectedRole(), visible).subscribe({
      next: updated => {
        this.menus.update(items => items.map(item => item.id === updated.id ? updated : item));
        this.savingMenuId.set(null);
        this.visibilityChanged.emit();
      },
      error: error => {
        this.error.set(error.message);
        this.savingMenuId.set(null);
      },
    });
  }

  private load(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.menuConfigurations().subscribe({
      next: menus => {
        this.menus.set(menus);
        this.loading.set(false);
      },
      error: error => {
        this.error.set(error.message);
        this.loading.set(false);
      },
    });
  }
}
