import { DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { Api } from './core/api';
import { Notification } from './core/models';

@Component({
  imports: [DatePipe],
  template: `
    <header class="page-header"><div><p class="eyebrow">Stay informed</p><h1 class="page-title">Notifications</h1></div></header>
    @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
    <section class="card mt-6">
      @for (item of items(); track item.id) {
        <div class="flex items-start justify-between gap-4 border-b border-slate-100 py-4">
          <div><p [class.font-semibold]="!item.read">{{ item.message }}</p><p class="mt-1 text-xs text-slate-500">{{ item.createdAt | date:'medium' }}</p></div>
          @if (!item.read) { <button class="shrink-0 text-sm text-emerald-700 hover:underline" (click)="markRead(item)">Mark read</button> }
        </div>
      } @empty { <p class="empty">No alerts yet.</p> }
    </section>
  `,
})
export class NotificationsPage implements OnInit {
  private api = inject(Api);
  items = signal<Notification[]>([]);
  error = signal('');
  ngOnInit() { this.load(); }
  load() { this.api.notifications().subscribe({ next: value => this.items.set(value), error: () => this.error.set('Could not load notifications.') }); }
  markRead(item: Notification) {
    this.api.markRead(item.id).subscribe({ next: () => this.load(), error: () => this.error.set('Could not mark notification as read.') });
  }
}
