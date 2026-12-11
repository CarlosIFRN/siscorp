import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap, catchError, throwError } from 'rxjs';
=======
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  if (!request.url.startsWith('/api/') || request.url.startsWith('/api/auth/')) {
    return next(request);
  }

  const token = auth.token;
  const authenticated = token
    ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : request;

  return next(authenticated).pipe(
    catchError(error => {
      if (!(error instanceof HttpErrorResponse) || error.status !== 401 || !token) {
        return throwError(() => error);
      }
      return from(auth.renew()).pipe(
        switchMap(renewed => renewed && auth.token
          ? next(request.clone({ setHeaders: { Authorization: `Bearer ${auth.token}` } }))
          : throwError(() => error))
      );
    })
  );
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
