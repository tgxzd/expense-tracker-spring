import { Routes } from '@angular/router';
import { authGuard } from './core/auth';
import { AuthPage } from './features/auth/auth-page';
import { Layout } from './shared/layout';
import { DashboardPage } from './features/dashboard/dashboard-page';
import { ExpensesPage } from './features/expenses/expenses-page';
import { CategoriesPage } from './features/categories/categories-page';
import { BudgetsPage } from './features/budgets/budgets-page';
import { NotificationsPage } from './features/notifications/notifications-page';

export const routes: Routes = [
  { path: 'login', component: AuthPage },
  { path: '', component: Layout, canActivate: [authGuard], children: [
    { path: '', component: DashboardPage },
    { path: 'expenses', component: ExpensesPage },
    { path: 'categories', component: CategoriesPage },
    { path: 'budgets', component: BudgetsPage },
    { path: 'notifications', component: NotificationsPage },
  ] },
  { path: '**', redirectTo: '' },
];
