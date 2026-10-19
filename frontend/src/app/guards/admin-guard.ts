import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';
import { Auth } from '../services/auth';

export const adminGuard: CanActivateFn = () => {
  const auth = inject(Auth);
  const router = inject(Router);

  if (!auth.getToken()) {
    return router.createUrlTree(['/login']);
  }

  return auth.getCurrentUser().pipe(
    map(user =>
      user.role === 'ADMIN'
        ? true
        : router.createUrlTree(['/dashboard']),
    ),
    catchError(error =>
      of(
        router.createUrlTree([
          error.status === 401 ? '/login' : '/dashboard',
        ]),
      ),
    ),
  );
};
