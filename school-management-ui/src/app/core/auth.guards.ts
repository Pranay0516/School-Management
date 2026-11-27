import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { map } from 'rxjs';
import { AccountRole, AuthService } from './auth.service';
import { ApiService } from './api.service';

export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.currentUser()) return true;
  return auth.restoreSession().pipe(map(user => user ? true : router.createUrlTree(['/'])));
};

export const roleGuard: CanActivateFn = route => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const allowedRoles = route.data['roles'] as AccountRole[] | undefined;
  if (auth.currentUser()) {
    return allowedRoles?.includes(auth.currentUser()!.role) ?? true
      ? true
      : router.createUrlTree(['/']);
  }
  return auth.restoreSession().pipe(map(user =>
    user && (!allowedRoles || allowedRoles.includes(user.role))
      ? true
      : router.createUrlTree(['/']),
  ));
};

export const planMenuGuard: CanActivateFn = route => {
  const menuTitle = route.data['planMenu'] as string | undefined;
  if (!menuTitle) return true;

  const api = inject(ApiService);
  const router = inject(Router);
  return api.myMenuAccess().pipe(map(menus =>
    menus.includes(menuTitle) ? true : router.createUrlTree(['/']),
  ));
};
