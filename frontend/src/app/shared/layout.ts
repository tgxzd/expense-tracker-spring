import { Component, inject, OnDestroy, OnInit } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Auth } from '../core/auth';
import { NotificationState } from '../core/notification-state';

@Component({
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="app-shell">
      <div class="mx-auto flex min-h-screen max-w-[1440px] flex-col md:flex-row">
        <aside class="app-rail flex flex-col border-b p-5 md:w-64 md:shrink-0 md:border-b-0 md:border-r md:p-7">
          <a routerLink="/" class="flex items-center gap-3" aria-label="Expense Tracker home"><span class="brand-mark" aria-hidden="true">E</span><span class="brand-name">Expense Tracker</span></a>
          <p class="mt-3 hidden pl-12 text-xs text-muted md:block">A clearer view of your money.</p>
          <p class="eyebrow mt-12 mb-3 hidden pl-3 md:block">Workspace</p>
          <nav class="mt-5 grid grid-cols-3 gap-1 md:mt-0 md:grid-cols-1" aria-label="Main navigation">
            <a class="nav-link" routerLink="/" [routerLinkActiveOptions]="{exact:true}" routerLinkActive="active">Dashboard</a>
            <a class="nav-link" routerLink="/expenses" routerLinkActive="active">Expenses</a>
            <a class="nav-link" routerLink="/categories" routerLinkActive="active">Categories</a>
            <a class="nav-link" routerLink="/budgets" routerLinkActive="active">Budgets</a>
            <a class="nav-link flex items-center justify-between" routerLink="/notifications" routerLinkActive="active">
              Notifications
              @if (alerts.unread() > 0) { <span class="rounded-full badge-unread px-2 py-0.5 text-xs font-semibold" aria-label="Unread notifications">{{ alerts.unread() }}</span> }
            </a>
          </nav>
          <div class="mt-4 flex flex-wrap items-center justify-between gap-2 border-t border-soft pt-3 text-sm md:mt-auto md:block md:pt-5">
            <p class="font-medium">{{ auth.user()?.name }}</p>
            <p class="hidden truncate text-muted md:block">{{ auth.user()?.email }}</p>
            <button class="link-action md:mt-4" (click)="logout()">Sign out</button>
          </div>
        </aside>
        <main class="min-w-0 flex-1 p-5 sm:p-7 lg:p-10"><div class="mx-auto max-w-[1120px]"><router-outlet /></div></main>
      </div>
    </div>
  `,
})
export class Layout implements OnInit, OnDestroy {
  auth = inject(Auth);
  alerts = inject(NotificationState);
  private router = inject(Router);
  private timer?: ReturnType<typeof setInterval>;
  ngOnInit() {
    this.alerts.refresh();
    this.timer = setInterval(() => this.alerts.refresh(), 15000);
  }
  ngOnDestroy() { if (this.timer) clearInterval(this.timer); }
  logout() { this.auth.logout(); this.router.navigateByUrl('/login'); }
}
