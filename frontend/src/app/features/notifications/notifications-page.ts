import { DatePipe } from '@angular/common';
import { Component, inject, OnDestroy, OnInit, signal } from '@angular/core';
import { Api } from '../../core/api';
import { Notification } from '../../core/models';
import { NotificationState } from '../../core/notification-state';

@Component({
  imports: [DatePipe],
  template: `
    <header class="page-header">
      <div><p class="eyebrow">Stay informed</p><h1 class="page-title">Notifications</h1></div>
      <button class="button-secondary" type="button" (click)="load()">Refresh</button>
    </header>
    @if (loading()) { <p class="mt-4 text-sm text-muted" role="status">Loading notifications…</p> }
    @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
    <section class="card mt-6">
      @for (item of items(); track item.id) {
        <div class="flex items-start justify-between gap-4 border-b border-soft py-4">
          <div><p [class.font-semibold]="!item.read">{{ item.message }}</p><p class="mt-1 text-xs text-muted">{{ item.createdAt | date:'medium' }}</p></div>
          @if (!item.read) { <button class="shrink-0 text-sm link-action hover:underline" (click)="markRead(item)">Mark read</button> }
        </div>
      } @empty { <p class="empty">No alerts yet.</p> }
      <div class="mt-4 flex items-center justify-between gap-3 text-sm">
        <span class="text-muted">Page {{ page + 1 }} of {{ Math.max(totalPages(), 1) }}</span>
        <div class="flex gap-2">
          <button class="button-secondary" type="button" [disabled]="page === 0" (click)="goPage(page - 1)">Previous</button>
          <button class="button-secondary" type="button" [disabled]="page + 1 >= totalPages()" (click)="goPage(page + 1)">Next</button>
        </div>
      </div>
    </section>
  `,
})
export class NotificationsPage implements OnInit, OnDestroy {
  private api = inject(Api);
  private alerts = inject(NotificationState);
  items = signal<Notification[]>([]);
  error = signal('');
  loading = signal(false);
  totalPages = signal(0);
  page = 0;
  Math = Math;
  private timer?: ReturnType<typeof setInterval>;
  ngOnInit() {
    this.load();
    this.timer = setInterval(() => this.load(), 15000);
  }
  ngOnDestroy() { if (this.timer) clearInterval(this.timer); }
  load() {
    this.loading.set(true);
    this.api.notifications(this.page).subscribe({
      next: value => { this.items.set(value.items); this.totalPages.set(value.totalPages); this.error.set(''); this.loading.set(false); },
      error: () => { this.error.set('Could not load notifications.'); this.loading.set(false); },
    });
  }
  goPage(page: number) { this.page = page; this.load(); }
  markRead(item: Notification) {
    this.api.markRead(item.id).subscribe({
      next: () => { this.load(); this.alerts.refresh(); },
      error: () => this.error.set('Could not mark notification as read.'),
    });
  }
}
