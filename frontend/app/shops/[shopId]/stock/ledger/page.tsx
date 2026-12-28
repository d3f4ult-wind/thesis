import type { Metadata } from "next";
import { StockLedgerView } from "@/components/stock/stock-ledger-view";

export const metadata: Metadata = { title: "Sổ kho" };

/** Sổ kho: mọi lần tồn thay đổi, do ai, vì sao. */
export default function StockLedgerPage() {
  return <StockLedgerView />;
}
