import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

export const staffGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (!auth.user()) return router.createUrlTree(['/entrar'], { queryParams: { returnUrl: state.url } });
  return auth.isStaff() ? true : router.parseUrl('/agendar');
};

export const adminGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (!auth.user()) return router.createUrlTree(['/entrar'], { queryParams: { returnUrl: state.url } });
  return auth.user()?.tipoUsuario === 'Admin' ? true : router.parseUrl('/dashboard');
};
