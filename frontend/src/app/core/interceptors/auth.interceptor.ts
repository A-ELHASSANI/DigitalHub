import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';

import { AuthStore } from '../services/auth-store.service';
import { ToastService } from '../services/toast.service';
import { ApiError } from '../models';

/** Attaches the Bearer token when a session exists. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthStore);
  const token = auth.token();
  if (token) {
    req = req.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
  }
  return next(req);
};

/** Surfaces API errors as toasts; force-logout on 401. */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthStore);
  const toast = inject(ToastService);

  return next(req).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse) {
        const apiError = error.error as ApiError | null;
        const message = apiError?.message
          ?? (error.status === 0 ? 'Network error — is the backend running?' : `Request failed (${error.status})`);

        if (error.status === 401 && !req.url.includes('/auth/login')) {
          auth.forceLogout();
        } else {
          toast.show(message, 'error');
        }
      }
      return throwError(() => error);
    }),
  );
};
