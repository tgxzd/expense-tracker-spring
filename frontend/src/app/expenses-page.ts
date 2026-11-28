import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api } from './core/api';
import { Category, Expense } from './core/models';
import { errorMessage } from './core/errors';

@Component({
  imports: [CurrencyPipe, DatePipe, FormsModule],
  template: `
    <header class="page-header"><div><p class="eyebrow">Your spending</p><h1 class="page-title">Expenses</h1></div></header>
    <div class="mt-6 grid gap-6 xl:grid-cols-[minmax(0,1fr)_21rem]">
      <section class="card overflow-x-auto">
        <div class="flex flex-wrap items-end gap-3">
          <label class="text-sm">Search
            <input class="field mt-1" type="search" [(ngModel)]="query" (change)="load()" placeholder="Description" />
          </label>
          <label class="text-sm">Category
            <select class="field mt-1" [(ngModel)]="filterCategory" (change)="load()">
              <option value="">All</option>
              @for (category of categories(); track category.id) { <option [value]="category.id">{{ category.name }}</option> }
            </select>
          </label>
          <label class="text-sm">From<input class="field mt-1" type="date" [(ngModel)]="from" (change)="load()" /></label>
          <label class="text-sm">To<input class="field mt-1" type="date" [(ngModel)]="to" (change)="load()" /></label>
        </div>
        @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
        <div class="mt-5 min-w-[32rem]">
          @for (expense of expenses(); track expense.id) {
            <div class="grid grid-cols-[1fr_auto_auto] items-center gap-4 border-b border-slate-100 py-3 text-sm">
              <div><p class="font-medium">{{ expense.description || expense.categoryName }}</p><p class="text-slate-500">{{ expense.categoryName }} · {{ expense.expenseDate | date:'mediumDate' }}</p></div>
              <strong>{{ expense.amount | currency:'MYR':'symbol':'1.2-2' }}</strong>
              <div class="flex gap-2"><button class="text-emerald-700" (click)="edit(expense)">Edit</button><button class="text-rose-700" (click)="remove(expense)">Delete</button></div>
            </div>
          } @empty { <p class="empty">No expenses match your filters.</p> }
        </div>
      </section>
      <form class="card h-fit space-y-4" (ngSubmit)="save()">
        <h2 class="section-title">{{ editingId === null ? 'Add expense' : 'Edit expense' }}</h2>
        <label class="block text-sm font-medium">Category
          <select class="field mt-1" name="categoryId" [(ngModel)]="categoryId" required>
            <option [ngValue]="null" disabled>Select category</option>
            @for (category of categories(); track category.id) { <option [ngValue]="category.id">{{ category.name }}</option> }
          </select>
        </label>
        <label class="block text-sm font-medium">Amount (MYR)
          <input class="field mt-1" name="amount" type="number" min="0.01" step="0.01" [(ngModel)]="amount" required />
        </label>
        <label class="block text-sm font-medium">Date
          <input class="field mt-1" name="expenseDate" type="date" [(ngModel)]="expenseDate" required />
        </label>
        <label class="block text-sm font-medium">Description
          <input class="field mt-1" name="description" [(ngModel)]="description" maxlength="500" placeholder="What was this for?" />
        </label>
        <div class="flex gap-2"><button class="button" type="submit" [disabled]="busy() || categoryId === null">{{ editingId === null ? 'Add expense' : 'Save changes' }}</button>
          @if (editingId !== null) { <button class="button-secondary" type="button" (click)="reset()">Cancel</button> }
        </div>
      </form>
    </div>
  `,
})
export class ExpensesPage implements OnInit {
  private api = inject(Api);
  expenses = signal<Expense[]>([]);
  categories = signal<Category[]>([]);
  error = signal('');
  busy = signal(false);
  editingId: number | null = null;
  categoryId: number | null = null;
  amount: number | null = null;
  description = '';
  expenseDate = this.today();
  filterCategory = '';
  query = '';
  from = '';
  to = '';

  ngOnInit() {
    this.api.categories().subscribe({ next: value => { this.categories.set(value); this.categoryId ||= value[0]?.id ?? null; }, error: () => this.error.set('Could not load categories.') });
    this.load();
  }
  load() {
    const params: Record<string, string> = {};
    if (this.filterCategory) params['categoryId'] = this.filterCategory;
    if (this.query.trim()) params['q'] = this.query.trim();
    if (this.from) params['from'] = this.from;
    if (this.to) params['to'] = this.to;
    this.api.expenses(params).subscribe({ next: value => { this.expenses.set(value); this.error.set(''); }, error: () => this.error.set('Could not load expenses.') });
  }
  save() {
    if (this.categoryId === null || this.amount === null || this.amount <= 0) return;
    this.busy.set(true);
    const body = { categoryId: this.categoryId, amount: this.amount, description: this.description, expenseDate: this.expenseDate };
    const request = this.editingId === null ? this.api.createExpense(body) : this.api.updateExpense(this.editingId, body);
    request.subscribe({
      next: () => { this.busy.set(false); this.error.set(''); this.reset(); this.load(); },
      error: err => { this.busy.set(false); this.error.set(errorMessage(err, 'Could not save expense.')); },
    });
  }
  edit(expense: Expense) {
    this.editingId = expense.id;
    this.categoryId = expense.categoryId;
    this.amount = expense.amount;
    this.description = expense.description;
    this.expenseDate = expense.expenseDate;
  }
  remove(expense: Expense) {
    if (!confirm(`Delete ${expense.description || expense.categoryName}?`)) return;
    this.api.deleteExpense(expense.id).subscribe({ next: () => this.load(), error: () => this.error.set('Could not delete expense.') });
  }
  reset() {
    this.editingId = null;
    this.categoryId = this.categories()[0]?.id ?? null;
    this.amount = null;
    this.description = '';
    this.expenseDate = this.today();
  }
  private today() {
    const now = new Date();
    return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
  }
}
