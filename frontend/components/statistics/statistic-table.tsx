/** Bảng số liệu: cột đầu là chữ, các cột sau là số căn phải. */
import { CELL_CLASS } from "@/components/stock/stock-panel";
import { TABLE_CLASS } from "@/components/ui/table";
import { cn } from "@/lib/utils";

interface StatisticTableProps {
  columns: string[];
  rows: { key: string; cells: React.ReactNode[] }[];
  footer?: React.ReactNode[];
}

const HEAD_CLASS = "sticky top-0 whitespace-nowrap border-b border-zinc-200 bg-zinc-50 px-3 py-2.5 font-medium text-zinc-600";

export function StatisticTable({ columns, rows, footer }: StatisticTableProps) {
  function renderCell(cell: React.ReactNode, index: number) {
    return (
      <td key={columns[index]} className={cn(CELL_CLASS, index > 0 && "text-right tabular-nums")}>
        {cell}
      </td>
    );
  }

  return (
    <div className="max-h-112 overflow-auto">
      <table className={TABLE_CLASS}>
        <thead>
          <tr>
            {columns.map((column, index) => (
              <th key={column} scope="col" className={cn(HEAD_CLASS, index > 0 && "text-right")}>
                {column}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.key} className="hover:bg-yellow-50">
              {row.cells.map(renderCell)}
            </tr>
          ))}
        </tbody>
        {footer && (
          <tfoot className="bg-zinc-50 font-semibold">
            <tr>{footer.map(renderCell)}</tr>
          </tfoot>
        )}
      </table>
    </div>
  );
}
