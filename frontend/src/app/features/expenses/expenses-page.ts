import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api } from '../../core/api';
import { Category, Expense } from '../../core/models';
import { errorMessage } from '../../core/errors';

@Component({
  imports: [CurrencyPipe, DatePipe, FormsModule],
  template: `
    <header class="page-header"><div><p class="eyebrow">Your spending</p><h1 class="page-title">Expenses</h1></div></header>
    <div class="mt-6 grid gap-6 xl:grid-cols-[minmax(0,1fr)_21rem]">
      <section class="card order-2 min-w-0 xl:order-1">
        <div class="flex flex-wrap items-end gap-3">
          <label class="text-sm">Search
            <input class="field mt-1" type="search" [(ngModel)]="query" (change)="load(true)" placeholder="Description" />
          </label>
          <label class="text-sm">Category
            <select class="field mt-1" [(ngModel)]="filterCategory" (change)="load(true)">
              <option value="">All</option>
              @for (category of categories(); track category.id) { <option [value]="category.id">{{ category.name }}</option> }
            </select>
          </label>
          <label class="text-sm">From<input class="field mt-1" type="date" [(ngModel)]="from" (change)="load(true)" /></label>
          <label class="text-sm">To<input class="field mt-1" type="date" [(ngModel)]="to" (change)="load(true)" /></label>
          <label class="text-sm">Sort
            <select class="field mt-1" [(ngModel)]="sort" (change)="load(true)">
              <option value="date_desc">Newest date</option>
              <option value="date_asc">Oldest date</option>
              <option value="amount_desc">Highest amount</option>
              <option value="amount_asc">Lowest amount</option>
            </select>
          </label>
          <button class="button-secondary" type="button" (click)="clearFilters()">Clear filters</button>
        </div>
        @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
        @if (success()) { <p class="status-success" role="status">{{ success() }}</p> }
        @if (loading()) { <p class="mt-4 text-sm text-muted" role="status">Loading expenses…</p> }
        <div class="mt-5">
          @for (expense of expenses(); track expense.id) {
            <div class="grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-4 gap-y-2 border-b border-soft py-4 text-sm sm:grid-cols-[minmax(0,1fr)_auto_auto]">
              <div class="min-w-0"><p class="font-medium break-words">{{ expense.description || expense.categoryName }}</p><p class="text-muted">{{ expense.categoryName }} · {{ expense.expenseDate | date:'mediumDate' }}</p></div>
              <strong class="amount text-right">{{ expense.amount | currency:'MYR':'symbol':'1.2-2' }}</strong>
              <div class="col-span-2 flex gap-4 sm:col-span-1"><button class="link-action" [attr.aria-label]="'Edit ' + (expense.description || expense.categoryName)" (click)="edit(expense)">Edit</button><button class="link-danger" [attr.aria-label]="'Delete ' + (expense.description || expense.categoryName)" (click)="remove(expense)">Delete</button></div>
            </div>
          } @empty { <p class="empty">No expenses match your filters.</p> }
        </div>
        <div class="mt-4 flex flex-wrap items-center justify-between gap-3 text-sm">
          <span class="text-muted">{{ totalItems() }} expense(s) · Page {{ page + 1 }} of {{ Math.max(totalPages(), 1) }}</span>
          <div class="flex gap-2">
            <button class="button-secondary" type="button" [disabled]="page === 0" (click)="goPage(page - 1)">Previous</button>
            <button class="button-secondary" type="button" [disabled]="page + 1 >= totalPages()" (click)="goPage(page + 1)">Next</button>
          </div>
        </div>
      </section>
      <form class="card order-1 h-fit space-y-4 xl:order-2" (ngSubmit)="save()">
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
  success = signal('');
  busy = signal(false);
  loading = signal(false);
  totalItems = signal(0);
  totalPages = signal(0);
  Math = Math;
  page = 0;
  sort = 'date_desc';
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
  load(resetPage = false) {
    this.loading.set(true);
    if (resetPage) this.page = 0;
    const params: Record<string, string> = {};
    if (this.filterCategory) params['categoryId'] = this.filterCategory;
    if (this.query.trim()) params['q'] = this.query.trim();
    if (this.from) params['from'] = this.from;
    if (this.to) params['to'] = this.to;
    params['page'] = String(this.page);
    params['size'] = '20';
    params['sort'] = this.sort;
    this.api.expenses(params).subscribe({
      next: value => {
        this.expenses.set(value.items);
        this.totalItems.set(value.totalItems);
        this.totalPages.set(value.totalPages);
        this.error.set('');
        this.loading.set(false);
      },
      error: err => { this.error.set(errorMessage(err, 'Could not load expenses.')); this.loading.set(false); },
    });
  }
  goPage(page: number) { this.page = page; this.load(); }
  clearFilters() {
    this.query = '';
    this.filterCategory = '';
    this.from = '';
    this.to = '';
    this.sort = 'date_desc';
    this.load(true);
  }
  save() {
    if (this.categoryId === null || this.amount === null || this.amount <= 0) return;
    this.busy.set(true);
    const body = { categoryId: this.categoryId, amount: this.amount, description: this.description, expenseDate: this.expenseDate };
    const wasEditing = this.editingId !== null;
    const request = this.editingId === null ? this.api.createExpense(body) : this.api.updateExpense(this.editingId, body);
    request.subscribe({
      next: () => { this.busy.set(false); this.error.set(''); this.success.set(wasEditing ? 'Expense updated.' : 'Expense added.'); this.reset(); this.load(true); },
      error: err => { this.busy.set(false); this.success.set(''); this.error.set(errorMessage(err, 'Could not save expense.')); },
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
    this.api.deleteExpense(expense.id).subscribe({
      next: () => { this.success.set('Expense deleted.'); this.load(); },
      error: () => { this.success.set(''); this.error.set('Could not delete expense.'); },
    });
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
