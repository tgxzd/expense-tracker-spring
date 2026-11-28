import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api } from './core/api';
import { Category } from './core/models';
import { errorMessage } from './core/errors';

@Component({
  imports: [FormsModule],
  template: `
    <header class="page-header"><div><p class="eyebrow">Organize</p><h1 class="page-title">Categories</h1></div></header>
    <div class="mt-6 grid gap-6 lg:grid-cols-[minmax(0,1fr)_20rem]">
      <section class="card"><h2 class="section-title">Your categories</h2>
        @for (category of categories(); track category.id) {
          <div class="border-b border-slate-100 py-3">{{ category.name }}</div>
        } @empty { <p class="empty">No categories yet.</p> }
      </section>
      <form class="card h-fit" (ngSubmit)="create()">
        <h2 class="section-title">Add category</h2>
        <label class="mt-4 block text-sm font-medium">Name
          <input class="field mt-1" name="name" [(ngModel)]="name" maxlength="80" required placeholder="e.g. Groceries" />
        </label>
        @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
        <button class="button mt-4" type="submit" [disabled]="busy()">Add category</button>
      </form>
    </div>
  `,
})
export class CategoriesPage implements OnInit {
  private api = inject(Api);
  categories = signal<Category[]>([]);
  error = signal('');
  busy = signal(false);
  name = '';
  ngOnInit() { this.load(); }
  load() { this.api.categories().subscribe({ next: value => this.categories.set(value), error: () => this.error.set('Could not load categories.') }); }
  create() {
    this.busy.set(true);
    this.api.createCategory(this.name).subscribe({
      next: () => { this.name = ''; this.busy.set(false); this.error.set(''); this.load(); },
      error: err => { this.busy.set(false); this.error.set(errorMessage(err, 'Could not add category.')); },
    });
  }
}
