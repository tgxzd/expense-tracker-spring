import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Api } from '../../core/api';
import { Dashboard, MonthlyTotal } from '../../core/models';

@Component({
  imports: [CurrencyPipe, DatePipe, DecimalPipe, FormsModule, RouterLink],
  template: `
    <header class="page-header">
      <div><p class="eyebrow">Overview</p><h1 class="page-title">Dashboard</h1></div>
      <label class="text-sm text-muted">Month
        <input class="field mt-1 w-auto" type="month" [(ngModel)]="month" (change)="load()" />
      </label>
    </header>
    @if (loading()) { <p class="mt-6 text-sm text-muted" role="status">Loading dashboard…</p> }
    @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
    @if (data(); as dashboard) {
      <section class="summary-card mt-7">
        <p class="eyebrow">Your monthly overview</p>
        <p class="mt-4 text-sm text-muted">Total spent in {{ dashboard.month | date:'MMMM yyyy' }}</p>
        <p class="summary-value amount">{{ dashboard.total | currency:'MYR':'symbol':'1.2-2' }}</p>
      </section>
      <section class="card mt-6">
        <h2 class="section-title">Six-month spending trend</h2>
        <div class="mt-5 grid grid-cols-6 items-end gap-2 sm:gap-4" role="img" aria-label="Monthly spending chart">
          @for (item of dashboard.trend; track item.month) {
            <div class="min-w-0 text-center">
              <p class="mb-2 truncate text-xs font-medium amount">{{ item.amount | currency:'MYR':'symbol':'1.0-0' }}</p>
              <div class="trend-track flex h-32 items-end rounded-md">
                <div class="trend-bar w-full rounded-t-md" [style.height.%]="item.amount === 0 ? 0 : Math.max(4, item.amount / maxTrend(dashboard.trend) * 100)"></div>
              </div>
              <p class="mt-2 text-xs text-muted">{{ item.month | date:'MMM' }}</p>
            </div>
          }
        </div>
      </section>
      @if (dashboard.budgets.length) {
        <section class="card mt-6">
          <h2 class="section-title">Budget progress</h2>
          <div class="mt-4 grid gap-4 md:grid-cols-2">
            @for (budget of dashboard.budgets; track budget.budgetId) {
              <div>
                <div class="flex justify-between gap-3 text-sm"><span>{{ budget.name }}</span><strong>{{ budget.utilization | number:'1.0-1' }}%</strong></div>
                <div class="progress-track mt-2 h-2 overflow-hidden rounded-full">
                  <div class="h-full rounded-full" [class.progress-danger]="budget.utilization >= 100" [class.progress-warning]="budget.utilization >= 80 && budget.utilization < 100" [class.progress-fill]="budget.utilization < 80" [style.width.%]="Math.min(budget.utilization, 100)"></div>
                </div>
                <p class="mt-1 text-xs text-muted">{{ budget.spent | currency:'MYR':'symbol':'1.2-2' }} of {{ budget.limit | currency:'MYR':'symbol':'1.2-2' }}</p>
              </div>
            }
          </div>
        </section>
      }
      <div class="mt-6 grid gap-6 lg:grid-cols-2">
        <section class="card">
          <h2 class="section-title">By category</h2>
          @for (item of dashboard.categories; track item.categoryId) {
            <div class="border-b border-soft py-3 text-sm">
              <div class="flex justify-between"><span>{{ item.categoryName }}</span><strong>{{ item.amount | currency:'MYR':'symbol':'1.2-2' }}</strong></div>
              <div class="progress-track mt-2 h-1.5 rounded-full"><div class="h-full rounded-full progress-fill" [style.width.%]="dashboard.total ? item.amount / dashboard.total * 100 : 0"></div></div>
            </div>
          } @empty { <p class="empty">No expenses for this month yet.</p> }
        </section>
        <section class="card">
          <div class="flex items-center justify-between"><h2 class="section-title">Recent expenses</h2><a routerLink="/expenses" class="text-sm link-action">View all</a></div>
          @for (expense of dashboard.recentExpenses; track expense.id) {
            <div class="flex justify-between gap-3 border-b border-soft py-3 text-sm">
              <div><p class="font-medium">{{ expense.description || expense.categoryName }}</p><p class="text-muted">{{ expense.categoryName }} · {{ expense.expenseDate | date:'mediumDate' }}</p></div>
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
  loading = signal(false);
  Math = Math;
  month = this.currentMonth();
  ngOnInit() { this.load(); }
  load() {
    this.loading.set(true);
    this.api.dashboard(`${this.month}-01`).subscribe({
      next: value => { this.data.set(value); this.error.set(''); this.loading.set(false); },
      error: () => { this.error.set('Could not load the dashboard.'); this.loading.set(false); },
    });
  }
  maxTrend(items: MonthlyTotal[]) { return Math.max(1, ...items.map(item => item.amount)); }
  private currentMonth() {
    const now = new Date();
    return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
  }
}
