export interface User { id: number; name: string; email: string }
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
export interface Dashboard {
  month: string; total: number; categories: CategoryTotal[]; recentExpenses: Expense[];
}
export interface Notification {
  id: number; budgetId: number; threshold: number; message: string;
  read: boolean; createdAt: string;
}
