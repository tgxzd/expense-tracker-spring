import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Api } from './core/api';
import { Auth } from './core/auth';
import { errorMessage } from './core/errors';

@Component({
  imports: [FormsModule],
  template: `
    <div class="flex min-h-screen items-center justify-center bg-slate-50 px-4">
      <div class="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
        <p class="text-sm font-semibold uppercase tracking-wider text-emerald-700">Expense Tracker</p>
        <h1 class="mt-3 text-3xl font-bold">{{ registering() ? 'Create your account' : 'Welcome back' }}</h1>
        <p class="mt-2 text-slate-500">Track spending and stay on budget in MYR.</p>
        <form class="mt-7 space-y-4" (ngSubmit)="submit()">
          @if (registering()) {
            <label class="block text-sm font-medium">Name
              <input class="field mt-1" name="name" [(ngModel)]="name" required maxlength="120" autocomplete="name" />
            </label>
          }
          <label class="block text-sm font-medium">Email
            <input class="field mt-1" name="email" type="email" [(ngModel)]="email" required autocomplete="email" />
          </label>
          <label class="block text-sm font-medium">Password
            <input class="field mt-1" name="password" type="password" [(ngModel)]="password" required minlength="8" autocomplete="current-password" />
          </label>
          @if (error()) { <p class="text-sm text-rose-700" role="alert">{{ error() }}</p> }
          <button class="button w-full" type="submit" [disabled]="busy()">{{ busy() ? 'Please wait…' : registering() ? 'Create account' : 'Sign in' }}</button>
        </form>
        <button class="mt-5 text-sm text-emerald-700 hover:underline" (click)="toggle()">
          {{ registering() ? 'Already have an account? Sign in' : 'New here? Create an account' }}
        </button>
      </div>
    </div>
  `,
})
export class AuthPage {
  private api = inject(Api);
  private auth = inject(Auth);
  private router = inject(Router);
  registering = signal(false);
  busy = signal(false);
  error = signal('');
  name = '';
  email = '';
  password = '';

  toggle() { this.registering.update(value => !value); this.error.set(''); }
  submit() {
    this.busy.set(true);
    this.error.set('');
    const request = this.registering()
      ? this.api.register({ name: this.name, email: this.email, password: this.password })
      : this.api.login({ email: this.email, password: this.password });
    request.subscribe({
      next: response => { this.auth.accept(response); this.router.navigateByUrl('/'); },
      error: err => { this.busy.set(false); this.error.set(errorMessage(err, 'Could not sign in. Please try again.')); },
    });
  }
}
