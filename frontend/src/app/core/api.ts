import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { AuthResponse, Budget, Category, Dashboard, Expense, Notification, PageView } from './models';

const base = '/api/v1';

@Injectable({ providedIn: 'root' })
export class Api {
  private http = inject(HttpClient);
  register(body: { name: string; email: string; password: string }) {
    return this.http.post<AuthResponse>(`${base}/auth/register`, body);
  }
  login(body: { email: string; password: string }) {
    return this.http.post<AuthResponse>(`${base}/auth/login`, body);
  }
  categories() { return this.http.get<Category[]>(`${base}/categories`); }
  createCategory(name: string) { return this.http.post<Category>(`${base}/categories`, { name }); }
  expenses(params?: Record<string, string>) { return this.http.get<PageView<Expense>>(`${base}/expenses`, { params }); }
  createExpense(body: { categoryId: number; amount: number; description: string; expenseDate: string }) {
    return this.http.post<Expense>(`${base}/expenses`, body);
  }
  updateExpense(id: number, body: { categoryId: number; amount: number; description: string; expenseDate: string }) {
    return this.http.put<Expense>(`${base}/expenses/${id}`, body);
  }
  deleteExpense(id: number) { return this.http.delete<void>(`${base}/expenses/${id}`); }
  budgets() { return this.http.get<Budget[]>(`${base}/budgets`); }
  createBudget(body: { categoryId: number | null; month: string; amount: number }) {
    return this.http.post<Budget>(`${base}/budgets`, body);
  }
  updateBudget(id: number, body: { categoryId: number | null; month: string; amount: number }) {
    return this.http.put<Budget>(`${base}/budgets/${id}`, body);
  }
  dashboard(month?: string) { return this.http.get<Dashboard>(`${base}/dashboard`, { params: month ? { month } : {} }); }
  notifications(page = 0) { return this.http.get<PageView<Notification>>(`${base}/notifications`, { params: { page, size: 20 } }); }
  unreadNotifications() { return this.http.get<{ count: number }>(`${base}/notifications/unread-count`); }
  markRead(id: number) { return this.http.patch<Notification>(`${base}/notifications/${id}/read`, {}); }
}
