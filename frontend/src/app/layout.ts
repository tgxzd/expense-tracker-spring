import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Auth } from './core/auth';

@Component({
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="min-h-screen bg-slate-50 text-slate-900">
      <div class="mx-auto flex min-h-screen max-w-7xl flex-col md:flex-row">
        <aside class="border-b border-slate-200 bg-white p-5 md:w-60 md:border-b-0 md:border-r">
          <a routerLink="/" class="text-xl font-bold tracking-tight text-emerald-700">Expense Tracker</a>
          <p class="mt-1 text-xs text-slate-500">Personal spending in MYR</p>
          <nav class="mt-8 grid grid-cols-2 gap-1 md:grid-cols-1">
            <a class="nav-link" routerLink="/" [routerLinkActiveOptions]="{exact:true}" routerLinkActive="active">Dashboard</a>
            <a class="nav-link" routerLink="/expenses" routerLinkActive="active">Expenses</a>
            <a class="nav-link" routerLink="/categories" routerLinkActive="active">Categories</a>
            <a class="nav-link" routerLink="/budgets" routerLinkActive="active">Budgets</a>
            <a class="nav-link" routerLink="/notifications" routerLinkActive="active">Notifications</a>
          </nav>
          <div class="mt-8 border-t border-slate-200 pt-5 text-sm">
            <p class="font-medium">{{ auth.user()?.name }}</p>
            <p class="truncate text-slate-500">{{ auth.user()?.email }}</p>
            <button class="mt-4 text-rose-700 hover:underline" (click)="logout()">Sign out</button>
          </div>
        </aside>
        <main class="min-w-0 flex-1 p-5 md:p-8"><router-outlet /></main>
      </div>
    </div>
  `,
})
export class Layout {
  auth = inject(Auth);
  private router = inject(Router);
  logout() { this.auth.logout(); this.router.navigateByUrl('/login'); }
}
