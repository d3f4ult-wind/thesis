/** Khung của một mục thống kê, lo sẵn ba trạng thái: đang tải, lỗi, và có dữ liệu. */
import { CircleAlert } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { StateMessage } from "@/components/ui/state-message";
import { cn } from "@/lib/utils";

interface StatisticSectionProps<T> {
  title: string;
  action?: React.ReactNode;
  result: { data: T | null; error: string; isLoading: boolean; reload: () => void };
  children: (data: T) => React.ReactNode;
}

export function StatisticSection<T>({ title, action, result, children }: StatisticSectionProps<T>) {
  const { data, error, isLoading, reload } = result;
  return (
    <section
      aria-label={title}
      aria-busy={isLoading}
      className="min-w-0 overflow-hidden rounded-xl border border-zinc-200 bg-white shadow-xs"
    >
      <div className="flex min-h-12 flex-wrap items-center justify-between gap-2 border-b border-zinc-200 px-4 py-1.5">
        <h2 className="font-semibold">{title}</h2>
        {action}
      </div>
      {error ? (
        <StateMessage
          icon={CircleAlert}
          title="Không tải được thống kê"
          description={error}
          action={<Button onClick={reload}>Thử lại</Button>}
        />
      ) : data === null ? (
        <div role="status" aria-label="Đang tải" className="p-4">
          <Skeleton className="h-56 w-full" />
        </div>
      ) : (
        <div className={cn(isLoading && "opacity-50")}>{children(data)}</div>
      )}
    </section>
  );
}
