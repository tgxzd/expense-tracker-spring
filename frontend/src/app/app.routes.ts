import { Routes } from '@angular/router';
import { authGuard } from './core/auth';
import { AuthPage } from './auth-page';
import { Layout } from './layout';
import { DashboardPage } from './dashboard-page';
import { ExpensesPage } from './expenses-page';
import { CategoriesPage } from './categories-page';
import { BudgetsPage } from './budgets-page';
import { NotificationsPage } from './notifications-page';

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
