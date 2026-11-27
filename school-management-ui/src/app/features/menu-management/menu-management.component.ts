import { TitleCasePipe } from '@angular/common';
import { Component, signal } from '@angular/core';
import { PageHeaderComponent } from '../../shared/page-header.component';

type MenuRole = 'ADMIN' | 'TEACHER' | 'STUDENT' | 'PARENT';

interface Menu {
  title: string;
  access: MenuRole[];
}

@Component({
  selector: 'app-menu-management',
  standalone: true,
  imports: [PageHeaderComponent, TitleCasePipe],
  templateUrl: './menu-management.component.html',
  styleUrl: './menu-management.component.scss',
})
export class MenuManagementComponent {
  readonly roles: MenuRole[] = ['ADMIN', 'TEACHER', 'STUDENT', 'PARENT'];
  readonly menus = signal<Menu[]>([
    { title: 'Dashboard', access: ['ADMIN', 'TEACHER', 'STUDENT', 'PARENT'] },
    { title: 'Students', access: ['ADMIN', 'TEACHER'] },
    { title: 'Attendance', access: ['ADMIN', 'TEACHER', 'STUDENT', 'PARENT'] },
    { title: 'Examinations', access: ['ADMIN', 'TEACHER', 'STUDENT', 'PARENT'] },
    { title: 'Question Papers', access: ['ADMIN', 'TEACHER'] },
    { title: 'Fees', access: ['ADMIN', 'STUDENT', 'PARENT'] },
  ]);

  toggle(menu: Menu, role: MenuRole): void {
    this.menus.update((menus) =>
      menus.map((item) =>
        item !== menu
          ? item
          : {
              ...item,
              access: item.access.includes(role)
                ? item.access.filter((currentRole) => currentRole !== role)
                : [...item.access, role],
            },
      ),
    );
  }
}
