import type { SaleOrderStatus } from "@/types/sale";

export type StatisticPeriod = "DAY" | "MONTH" | "YEAR";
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
  statuses: { status: SaleOrderStatus; order_count: number }[];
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
  has_stock: boolean;
  stock: number;
  min_stock: number | null;
  max_stock: number | null;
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
