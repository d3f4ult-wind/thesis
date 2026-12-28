/** Số liệu của trang Thống kê. */
import type { SaleOrderStatus } from "@/types/sale";

export type StatisticPeriod = "DAY" | "WEEK" | "MONTH" | "YEAR";
export type StatisticProductField = "revenue" | "profit" | "quantity" | "order_count";

export interface StatisticMetrics {
  order_count: number;
  quantity: number;
  revenue: number;
  cost: number;
  profit: number;
}

export interface StatisticSummary extends StatisticMetrics {
  discount: number;
}

export interface StatisticDetail extends StatisticSummary {
  from_date: string;
  to_date: string;
}

export interface StatisticRevenue {
  period: StatisticPeriod;
  previous_from_date: string;
  previous_to_date: string;
  summary: StatisticSummary;
  previous_summary: StatisticSummary;
  details: StatisticDetail[];
  statuses: { status: SaleOrderStatus; order_count: number; total_amount: number }[];
  /** Trong doanh thu của kỳ, khách đã trả bao nhiêu và còn nợ bao nhiêu. */
  paid_amount: number;
  debt_amount: number;
}

export interface StatisticProduct extends StatisticMetrics {
  product_id: string | null;
  product_code: string;
  product_name: string;
  unit_name: string | null;
}

export interface StatisticCategory extends StatisticMetrics {
  category_id: string | null;
  category_name: string | null;
  deleted: boolean;
}

export interface StatisticStockAlert {
  product_id: string;
  product_code: string;
  product_name: string;
  unit_name: string | null;
  stock: number;
  min_stock: number;
}

/** Một món bán chậm. last_sold_date = null là chưa bán lần nào. */
export interface StatisticSlowProduct {
  product_id: string;
  product_code: string;
  product_name: string;
  unit_name: string | null;
  stock: number;
  stock_value: number;
  last_sold_date: string | null;
  days_without_sale: number | null;
}

export interface StatisticAccount extends StatisticMetrics {
  account_name: string;
  account_phone: string;
}

export interface StatisticTimeSlot {
  value: number;
  order_count: number;
  revenue: number;
}

export interface StatisticTime {
  hours: StatisticTimeSlot[];
  weekdays: StatisticTimeSlot[];
}
