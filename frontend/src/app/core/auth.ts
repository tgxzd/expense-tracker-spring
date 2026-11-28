import { inject, Injectable, signal } from '@angular/core';
import { HttpInterceptorFn } from '@angular/common/http';
import { CanActivateFn, Router } from '@angular/router';
import { AuthResponse, User } from './models';

@Injectable({ providedIn: 'root' })
export class Auth {
  token = signal<string | null>(sessionStorage.getItem('expense-token'));
  user = signal<User | null>(this.readUser());

  accept(response: AuthResponse) {
    sessionStorage.setItem('expense-token', response.token);
    sessionStorage.setItem('expense-user', JSON.stringify(response.user));
    this.token.set(response.token);
    this.user.set(response.user);
  }
  logout() {
    sessionStorage.removeItem('expense-token');
    sessionStorage.removeItem('expense-user');
    this.token.set(null);
    this.user.set(null);
  }
  private readUser(): User | null {
    try { return JSON.parse(sessionStorage.getItem('expense-user') || 'null') as User | null; }
    catch { return null; }
  }
}

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const token = inject(Auth).token();
  return next(token ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : request);
};

export const authGuard: CanActivateFn = () => {
  const auth = inject(Auth);
  const router = inject(Router);
  return auth.token() ? true : router.createUrlTree(['/login']);
};
