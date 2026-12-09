import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const basic = auth.authorization();
  const attach = !!basic && request.url.startsWith('/api/') && !request.headers.has('Authorization');
  const authenticatedRequest = attach ? request.clone({ setHeaders: { Authorization: basic } }) : request;

  return next(authenticatedRequest).pipe(catchError(error => {
    if (attach && error instanceof HttpErrorResponse && error.status === 401) {
      auth.logout();
      void router.navigate(['/entrar'], { queryParams: { returnUrl: router.url } });
    }
    return throwError(() => error);
  }));
};
