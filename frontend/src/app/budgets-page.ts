import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api } from './core/api';
import { Budget, Category } from './core/models';
import { errorMessage } from './core/errors';

@Component({
  imports: [CurrencyPipe, DatePipe, DecimalPipe, FormsModule],
  template: `
    <header class="page-header"><div><p class="eyebrow">Plan ahead</p><h1 class="page-title">Budgets</h1></div></header>
    <div class="mt-6 grid gap-6 xl:grid-cols-[minmax(0,1fr)_21rem]">
      <section class="space-y-4">
        @for (budget of budgets(); track budget.id) {
          <div class="card">
            <div class="flex flex-wrap items-start justify-between gap-3">
              <div><h2 class="section-title">{{ budget.categoryName || 'Overall' }}</h2><p class="text-sm text-slate-500">{{ budget.month | date:'MMMM yyyy' }}</p></div>
              <button class="text-sm text-emerald-700" (click)="edit(budget)">Edit</button>
            </div>
            <div class="mt-4 h-3 overflow-hidden rounded-full bg-slate-100"><div class="h-full rounded-full" [class.bg-rose-500]="budget.utilization >= 100" [class.bg-amber-500]="budget.utilization >= 80 && budget.utilization < 100" [class.bg-emerald-500]="budget.utilization < 80" [style.width.%]="Math.min(budget.utilization, 100)"></div></div>
            <div class="mt-3 flex flex-wrap justify-between gap-2 text-sm"><span>{{ budget.spent | currency:'MYR':'symbol':'1.2-2' }} of {{ budget.amount | currency:'MYR':'symbol':'1.2-2' }}</span><strong>{{ budget.utilization | number:'1.0-1' }}%</strong></div>
            <p class="mt-1 text-sm text-slate-500">Remaining: {{ budget.remaining | currency:'MYR':'symbol':'1.2-2' }}</p>
          </div>
        } @empty { <div class="card empty">No budgets yet. Set an overall or category budget.</div> }
      </section>
      <form class="card h-fit space-y-4" (ngSubmit)="save()">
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
  busy = signal(false);
  Math = Math;
  editingId: number | null = null;
  categoryId: number | null = null;
  amount: number | null = null;
  month = this.currentMonth();
  ngOnInit() { this.load(); this.api.categories().subscribe({ next: value => this.categories.set(value) }); }
  load() { this.api.budgets().subscribe({ next: value => this.budgets.set(value), error: () => this.error.set('Could not load budgets.') }); }
  save() {
    if (!this.month || this.amount === null || this.amount <= 0) return;
    this.busy.set(true);
    const body = { month: `${this.month}-01`, categoryId: this.categoryId, amount: this.amount };
    const request = this.editingId === null ? this.api.createBudget(body) : this.api.updateBudget(this.editingId, body);
    request.subscribe({
      next: () => { this.busy.set(false); this.error.set(''); this.reset(); this.load(); },
      error: err => { this.busy.set(false); this.error.set(errorMessage(err, 'Could not save budget.')); },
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
