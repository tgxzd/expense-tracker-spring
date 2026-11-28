import { inject, Injectable, signal } from '@angular/core';
import { Api } from './api';

@Injectable({ providedIn: 'root' })
export class NotificationState {
  private api = inject(Api);
  unread = signal(0);
  refresh() {
    this.api.unreadNotifications().subscribe({
      next: value => this.unread.set(value.count),
    });
  }
}
