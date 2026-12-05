import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/**
 * Añade el token y, si el backend responde 401 con sesión abierta (token caducado, contraseña cambiada o usuario
 * desactivado), cierra la sesión y lleva al login con un aviso.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const token = auth.token;
  const esLogin = req.url.includes('/auth/login');

  if (token && !esLogin) {
    req = req.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
  }

  return next(req).pipe(
    catchError((err: unknown) => {
      if (token && !esLogin && err instanceof HttpErrorResponse && err.status === 401) {
        auth.logout();
        router.navigate(['/login'], { queryParams: { caducada: 1 } });
      }
      return throwError(() => err);
    })
  );
};
