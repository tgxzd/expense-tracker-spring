import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api } from '../../core/api';
import { Budget, Category } from '../../core/models';
import { errorMessage } from '../../core/errors';

@Component({
  imports: [CurrencyPipe, DatePipe, DecimalPipe, FormsModule],
  template: `
    <header class="page-header"><div><p class="eyebrow">Plan ahead</p><h1 class="page-title">Budgets</h1></div></header>
    @if (success()) { <p class="status-success" role="status">{{ success() }}</p> }
    @if (loading()) { <p class="mt-4 text-sm text-muted" role="status">Loading budgets…</p> }
    <div class="mt-6 grid gap-6 xl:grid-cols-[minmax(0,1fr)_21rem]">
      <section class="order-2 space-y-4 xl:order-1">
        @for (budget of budgets(); track budget.id) {
          <div class="card">
            <div class="flex flex-wrap items-start justify-between gap-3">
              <div><h2 class="section-title">{{ budget.categoryName || 'Overall' }}</h2><p class="text-sm text-muted">{{ budget.month | date:'MMMM yyyy' }}</p></div>
              <button class="text-sm link-action" [attr.aria-label]="'Edit ' + (budget.categoryName || 'overall') + ' budget'" (click)="edit(budget)">Edit</button>
            </div>
            <div class="progress-track mt-4 h-2 overflow-hidden rounded-full"><div class="h-full rounded-full" [class.progress-danger]="budget.utilization >= 100" [class.progress-warning]="budget.utilization >= 80 && budget.utilization < 100" [class.progress-fill]="budget.utilization < 80" [style.width.%]="Math.min(budget.utilization, 100)"></div></div>
            <div class="mt-3 flex flex-wrap justify-between gap-2 text-sm"><span>{{ budget.spent | currency:'MYR':'symbol':'1.2-2' }} of {{ budget.amount | currency:'MYR':'symbol':'1.2-2' }}</span><strong>{{ budget.utilization | number:'1.0-1' }}%</strong></div>
            <p class="mt-1 text-sm text-muted">Remaining: {{ budget.remaining | currency:'MYR':'symbol':'1.2-2' }}</p>
          </div>
        } @empty { <div class="card empty">No budgets yet. Set an overall or category budget.</div> }
      </section>
      <form class="card order-1 h-fit space-y-4 xl:order-2" (ngSubmit)="save()">
        <h2 class="section-title">{{ editingId === null ? 'Add budget' : 'Edit budget' }}</h2>
        <label class="block text-sm font-medium">Month
          <input class="field mt-1" type="month" name="month" [(ngModel)]="month" required />
        </label>
        <label class="block text-sm font-medium">Scope
          <select class="field mt-1" name="categoryId" [(ngModel)]="categoryId">
            <option [ngValue]="null">Overall</option>
            @for (category of categories(); track category.id) { <option [ngValue]="category.id">{{ category.name }}</option> }
          </select>
        </label>
        <label class="block text-sm font-medium">Limit (MYR)
          <input class="field mt-1" type="number" min="0.01" step="0.01" name="amount" [(ngModel)]="amount" required />
        </label>
        @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
        <div class="flex gap-2"><button class="button" type="submit" [disabled]="busy()">{{ editingId === null ? 'Add budget' : 'Save changes' }}</button>
          @if (editingId !== null) { <button class="button-secondary" type="button" (click)="reset()">Cancel</button> }
        </div>
      </form>
    </div>
  `,
})
export class BudgetsPage implements OnInit {
  private api = inject(Api);
  budgets = signal<Budget[]>([]);
  categories = signal<Category[]>([]);
  error = signal('');
  success = signal('');
  loading = signal(false);
  busy = signal(false);
  Math = Math;
  editingId: number | null = null;
  categoryId: number | null = null;
  amount: number | null = null;
  month = this.currentMonth();
  ngOnInit() { this.load(); this.api.categories().subscribe({ next: value => this.categories.set(value) }); }
  load() {
    this.loading.set(true);
    this.api.budgets().subscribe({
      next: value => { this.budgets.set(value); this.error.set(''); this.loading.set(false); },
      error: () => { this.error.set('Could not load budgets.'); this.loading.set(false); },
    });
  }
  save() {
    if (!this.month || this.amount === null || this.amount <= 0) return;
    this.busy.set(true);
    const body = { month: `${this.month}-01`, categoryId: this.categoryId, amount: this.amount };
    const wasEditing = this.editingId !== null;
    const request = this.editingId === null ? this.api.createBudget(body) : this.api.updateBudget(this.editingId, body);
    request.subscribe({
      next: value => {
        this.budgets.update(items => wasEditing
          ? items.map(item => item.id === value.id ? value : item)
          : [...items, value]);
        this.busy.set(false);
        this.error.set('');
        this.success.set(wasEditing ? 'Budget updated.' : 'Budget added.');
        this.reset();
        this.load();
      },
      error: err => { this.busy.set(false); this.success.set(''); this.error.set(errorMessage(err, 'Could not save budget.')); },
    });
  }
  edit(budget: Budget) {
    this.editingId = budget.id;
    this.categoryId = budget.categoryId;
    this.month = budget.month.slice(0, 7);
    this.amount = budget.amount;
  }
  reset() { this.editingId = null; this.categoryId = null; this.amount = null; this.month = this.currentMonth(); }
  private currentMonth() {
    const now = new Date();
    return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
  }
}
