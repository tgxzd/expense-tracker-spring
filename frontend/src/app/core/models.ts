export interface User { id: number; name: string; email: string }
export interface PageView<T> { items: T[]; page: number; size: number; totalItems: number; totalPages: number }
export interface AuthResponse { token: string; user: User }
export interface Category { id: number; name: string }
export interface Expense {
  id: number; categoryId: number; categoryName: string; amount: number;
  description: string; expenseDate: string; createdAt: string; updatedAt: string;
}
export interface Budget {
  id: number; categoryId: number | null; categoryName: string | null; month: string;
  amount: number; spent: number; remaining: number; utilization: number;
}
export interface CategoryTotal { categoryId: number; categoryName: string; amount: number }
export interface MonthlyTotal { month: string; amount: number }
export interface BudgetProgress { budgetId: number; name: string; limit: number; spent: number; utilization: number }
export interface Dashboard {
  month: string; total: number; categories: CategoryTotal[]; recentExpenses: Expense[];
  trend: MonthlyTotal[]; budgets: BudgetProgress[];
}
export interface Notification {
  id: number; budgetId: number; threshold: number; message: string;
  read: boolean; createdAt: string;
}
