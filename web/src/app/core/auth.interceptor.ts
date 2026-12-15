import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

import { AuthService } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const token = auth.token();
  const conToken = token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;
  return next(conToken).pipe(
    catchError((e: HttpErrorResponse) => {
      if (e.status === 401 && token) {
        auth.salir();
        router.navigate(['/login']);
      }
      return throwError(() => e);
    }),
  );
};

/** Mensaje legible de un error del API (RFC 9457). */
export function mensajeError(e: unknown): string {
  if (e instanceof HttpErrorResponse) {
    if (e.status === 0) return 'No hay conexión con el servidor';
    const campos = e.error?.campos as Record<string, string> | undefined;
    if (campos) return Object.entries(campos).map(([k, v]) => `${k}: ${v}`).join(' · ');
    return e.error?.detail ?? `Error ${e.status}`;
  }
  return e instanceof Error ? e.message : 'Error inesperado';
}
