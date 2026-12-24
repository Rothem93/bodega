import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (auth.isLoggedIn()) return true;
  router.navigate(['/login']);
  return false;
};

/** Pantallas solo de administración (usuarios, embotellar, imprimir códigos): un operario vuelve al inicio. El backend da 403 igualmente. */
export const adminGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  if (auth.esAdmin()) return true;
  inject(Router).navigate(['/panel']);
  return false;
};
