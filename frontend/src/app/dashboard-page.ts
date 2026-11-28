import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Api } from './core/api';
import { Dashboard } from './core/models';

@Component({
  imports: [CurrencyPipe, DatePipe, FormsModule, RouterLink],
  template: `
    <header class="page-header">
      <div><p class="eyebrow">Overview</p><h1 class="page-title">Dashboard</h1></div>
      <label class="text-sm text-slate-600">Month
        <input class="field mt-1 w-auto" type="month" [(ngModel)]="month" (change)="load()" />
      </label>
    </header>
    @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
    @if (data(); as dashboard) {
      <section class="card mt-6 bg-emerald-700 text-white">
        <p class="text-sm text-emerald-100">Total spent in {{ dashboard.month | date:'MMMM yyyy' }}</p>
        <p class="mt-3 text-4xl font-bold">{{ dashboard.total | currency:'MYR':'symbol':'1.2-2' }}</p>
      </section>
      <div class="mt-6 grid gap-6 lg:grid-cols-2">
        <section class="card">
          <h2 class="section-title">By category</h2>
          @for (item of dashboard.categories; track item.categoryId) {
            <div class="flex justify-between border-b border-slate-100 py-3 text-sm">
              <span>{{ item.categoryName }}</span><strong>{{ item.amount | currency:'MYR':'symbol':'1.2-2' }}</strong>
            </div>
          } @empty { <p class="empty">No expenses for this month yet.</p> }
        </section>
        <section class="card">
          <div class="flex items-center justify-between"><h2 class="section-title">Recent expenses</h2><a routerLink="/expenses" class="text-sm text-emerald-700">View all</a></div>
          @for (expense of dashboard.recentExpenses; track expense.id) {
            <div class="flex justify-between gap-3 border-b border-slate-100 py-3 text-sm">
              <div><p class="font-medium">{{ expense.description || expense.categoryName }}</p><p class="text-slate-500">{{ expense.categoryName }} · {{ expense.expenseDate | date:'mediumDate' }}</p></div>
              <strong>{{ expense.amount | currency:'MYR':'symbol':'1.2-2' }}</strong>
            </div>
          } @empty { <p class="empty">Add your first expense to see it here.</p> }
        </section>
      </div>
    }
  `,
})
export class DashboardPage implements OnInit {
  private api = inject(Api);
  data = signal<Dashboard | null>(null);
  error = signal('');
  month = this.currentMonth();
  ngOnInit() { this.load(); }
  load() {
    this.api.dashboard(`${this.month}-01`).subscribe({
      next: value => { this.data.set(value); this.error.set(''); },
      error: () => this.error.set('Could not load the dashboard.'),
    });
  }
  private currentMonth() {
    const now = new Date();
    return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
  }
}
