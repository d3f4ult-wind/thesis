"use client";

/**
 * TRANG SẢN PHẨM. Nhân viên chỉ xem và tìm. Chủ thêm, sửa, nhập từ Excel hoặc ảnh, và ngừng kinh doanh.
 *
 * Không có nút xóa sản phẩm: đơn hàng cũ, sổ kho và báo cáo đều trỏ tới sản phẩm, xóa đi là hỏng lịch sử.
 */
import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import {
  CircleAlert,
  CirclePlay,
  CircleStop,
  FileSpreadsheet,
  Package,
  Plus,
  Search,
  SearchX,
  Sparkles,
  Tags,
} from "lucide-react";
import { ImportExcelDialog } from "@/components/excel/import-excel-dialog";
import { CategoryPanel } from "@/components/products/category-panel";
import { ProductsTable } from "@/components/products/products-table";
import { useProductSelection } from "@/components/products/use-product-selection";
import { UNCATEGORIZED, useProducts, type ProductStatus } from "@/components/products/use-products";
import { useShop } from "@/components/shops/shop-context";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { CONTROL_CLASS } from "@/components/ui/field";
import { NameDialog } from "@/components/ui/name-dialog";
import { Overlay } from "@/components/ui/overlay";
import { Pagination } from "@/components/ui/pagination";
import { StateMessage } from "@/components/ui/state-message";
import { useToast } from "@/components/ui/toast";
import { importProductRows } from "@/lib/excel";
import {
  createCategory,
  deleteCategory,
  getCategories,
  updateCategory,
  updateProductActive,
} from "@/lib/products";
import { useQuery } from "@/lib/use-query";
import { cn } from "@/lib/utils";
import type { Product, ProductCategory, ProductField } from "@/types/warehouse";

const SEARCH_DELAY = 300;

const STATUSES: { value: ProductStatus; label: string }[] = [
  { value: "active", label: "Đang bán" },
  { value: "inactive", label: "Đã ngừng" },
  { value: "all", label: "Tất cả" },
];

type OpenPanel =
  | { type: "active"; products: Product[]; isActive: boolean }
  | { type: "categories" }
  | { type: "import"; isImage: boolean }
  | { type: "create-category" }
  | { type: "edit-category"; category: ProductCategory }
  | { type: "delete-category"; category: ProductCategory };

function toLabel(products: Product[]): string {
  return products.length === 1 ? products[0].name : `${products.length} sản phẩm đã chọn`;
}

export function ProductsView() {
  const router = useRouter();
  const showToast = useToast();
  const { shop, isManager, productQuery: query, setProductQuery: setQuery } = useShop();
  const [keyword, setKeyword] = useState(query.keyword);
  const [panel, setPanel] = useState<OpenPanel | null>(null);
  const { data, error, isLoading, reload } = useProducts(shop.id, query);
  const selection = useProductSelection(data?.rows ?? [], JSON.stringify(query));
  const categoryQuery = useQuery(`categories:${shop.id}`, (signal) => getCategories(shop.id, signal));
  const categories = categoryQuery.data ?? [];

  useEffect(() => {
    const timer = window.setTimeout(() => {
      const next = keyword.trim();
      setQuery((current) => (current.keyword === next ? current : { ...current, keyword: next, pageIndex: 1 }));
    }, SEARCH_DELAY);
    return () => window.clearTimeout(timer);
  }, [keyword, setQuery]);

  const activeSelection = selection.products.filter((product) => product.is_active);
  const inactiveSelection = selection.products.filter((product) => !product.is_active);
  const hasFilters = Boolean(keyword.trim() || query.keyword || query.categoryId || query.status !== "active");
  const isPastEnd = data !== null && data.rows.length === 0 && data.totalItems > 0;
  const selectedName =
    query.categoryId === UNCATEGORIZED
      ? "Chưa phân loại"
      : (categories.find((category) => category.id === query.categoryId)?.name ?? "Danh mục");

  function closePanel() {
    setPanel(null);
  }

  function handleReset() {
    setKeyword("");
    setQuery((current) => ({ ...current, keyword: "", categoryId: "", status: "active", pageIndex: 1 }));
  }

  function handleSelectCategory(categoryId: string) {
    setQuery((current) => ({ ...current, categoryId, pageIndex: 1 }));
    closePanel();
  }

  function handleSort(field: ProductField) {
    setQuery((current) => ({
      ...current,
      pageIndex: 1,
      sort: {
        name: field,
        direction: current.sort.name === field && current.sort.direction === "ASC" ? "DESC" : "ASC",
      },
    }));
  }

  async function handleActive(products: Product[], isActive: boolean) {
    await updateProductActive(shop.id, products.map((product) => product.id), isActive);
    closePanel();
    selection.clear();
    const label = products.length === 1 ? products[0].name : `${products.length} sản phẩm`;
    showToast(isActive ? `${label} đã bán lại được.` : `Đã ngừng kinh doanh ${label}.`);
    // Các món vừa đổi biến mất khỏi danh sách đang lọc. Trang trống thì lùi về trang trước
    const ids = products.map((product) => product.id);
    const isPageEmpty = query.status !== "all" && data?.rows.every((row) => ids.includes(row.product.id));
    if (isPageEmpty && query.pageIndex > 1) {
      setQuery((current) => ({ ...current, pageIndex: current.pageIndex - 1 }));
    }
    reload();
  }

  function finishCategory(message: string) {
    closePanel();
    showToast(message);
    categoryQuery.reload();
  }

  async function handleDeleteCategory(category: ProductCategory) {
    await deleteCategory(shop.id, category.id);
    if (query.categoryId === category.id) setQuery((current) => ({ ...current, categoryId: "", pageIndex: 1 }));
    finishCategory(`Đã xóa danh mục ${category.name}.`);
  }

  const createButton = isManager && (
    <Button onClick={() => router.push(`/shops/${shop.id}/products/new`)}>
      <Plus className="size-4" strokeWidth={1.75} aria-hidden />
      Thêm sản phẩm
    </Button>
  );

  const categoryPanel = (
    <CategoryPanel
      categories={categoryQuery.data}
      error={categoryQuery.error}
      selectedId={query.categoryId}
      isReadOnly={!isManager}
      onSelect={handleSelectCategory}
      onCreate={() => setPanel({ type: "create-category" })}
      onEdit={(category) => setPanel({ type: "edit-category", category })}
      onDelete={(category) => setPanel({ type: "delete-category", category })}
      onReload={categoryQuery.reload}
    />
  );

  return (
    <div className="flex min-h-full flex-col gap-4 lg:h-full">
      <div className="flex shrink-0 flex-wrap items-center justify-between gap-3">
        <h1 className="text-xl font-semibold">Sản phẩm</h1>
        {isManager && (
          <div className="flex flex-wrap justify-end gap-2">
            <Button variant="outline" onClick={() => setPanel({ type: "import", isImage: true })}>
              <Sparkles className="size-4" strokeWidth={1.75} aria-hidden />
              Nhập từ ảnh (AI)
            </Button>
            <Button variant="outline" onClick={() => setPanel({ type: "import", isImage: false })}>
              <FileSpreadsheet className="size-4" strokeWidth={1.75} aria-hidden />
              Nhập Excel
            </Button>
            {createButton}
          </div>
        )}
      </div>

      <div className="flex min-h-0 flex-1 items-start gap-4">
        <section
          aria-labelledby="category-heading"
          className="hidden max-h-full w-60 shrink-0 flex-col overflow-hidden rounded-xl border border-zinc-200 bg-white shadow-xs lg:flex"
        >
          <h2 id="category-heading" className="border-b border-zinc-200 px-4 py-3 text-sm font-semibold">
            Danh mục
          </h2>
          {categoryPanel}
        </section>

        <section
          aria-label="Danh sách sản phẩm"
          className="flex max-h-full min-w-0 flex-1 flex-col overflow-hidden rounded-xl border border-zinc-200 bg-white shadow-xs"
        >
          <div className="flex shrink-0 flex-wrap gap-2 border-b border-zinc-200 p-3">
            <div className="relative min-w-40 flex-1 lg:max-w-80">
              <Search
                className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-zinc-400"
                strokeWidth={1.75}
                aria-hidden
              />
              <input
                type="search"
                aria-label="Tìm theo tên hoặc mã sản phẩm"
                placeholder="Tìm tên hoặc mã"
                value={keyword}
                onChange={(event) => setKeyword(event.target.value)}
                className={cn(CONTROL_CLASS, "w-full pl-9")}
              />
            </div>
            <Button variant="outline" className="max-w-40 lg:hidden" onClick={() => setPanel({ type: "categories" })}>
              <Tags className="size-4 shrink-0" strokeWidth={1.75} aria-hidden />
              <span className="truncate">{selectedName}</span>
            </Button>
            <select
              aria-label="Tình trạng kinh doanh"
              value={query.status}
              onChange={(event) =>
                setQuery((current) => ({ ...current, status: event.target.value as ProductStatus, pageIndex: 1 }))
              }
              className={CONTROL_CLASS}
            >
              {STATUSES.map(({ value, label }) => (
                <option key={value} value={value}>
                  {label}
                </option>
              ))}
            </select>
            {!error && activeSelection.length > 0 && (
              <Button
                variant="danger"
                className="ml-auto shrink-0"
                disabled={isLoading}
                onClick={() => setPanel({ type: "active", products: activeSelection, isActive: false })}
              >
                <CircleStop className="size-4" strokeWidth={1.75} aria-hidden />
                Ngừng kinh doanh ({activeSelection.length})
              </Button>
            )}
            {!error && inactiveSelection.length > 0 && (
              <Button
                variant="outline"
                className="shrink-0"
                disabled={isLoading}
                onClick={() => setPanel({ type: "active", products: inactiveSelection, isActive: true })}
              >
                <CirclePlay className="size-4" strokeWidth={1.75} aria-hidden />
                Kinh doanh lại ({inactiveSelection.length})
              </Button>
            )}
          </div>
          {error ? (
            <StateMessage
              icon={CircleAlert}
              title="Không tải được danh sách"
              description={error}
              action={<Button onClick={reload}>Thử lại</Button>}
            />
          ) : data?.rows.length === 0 && !isLoading ? (
            isPastEnd ? (
              <StateMessage
                icon={SearchX}
                title="Trang này không còn dữ liệu"
                description="Danh sách đã thay đổi từ lần tải trước."
                action={
                  <Button onClick={() => setQuery((current) => ({ ...current, pageIndex: 1 }))}>Về trang đầu</Button>
                }
              />
            ) : hasFilters ? (
              <StateMessage
                icon={SearchX}
                title="Không có sản phẩm phù hợp"
                description="Thử đổi từ khóa hoặc chọn danh mục khác."
                action={<Button onClick={handleReset}>Xóa bộ lọc</Button>}
              />
            ) : (
              <StateMessage
                icon={Package}
                title="Chưa có sản phẩm nào"
                description={isManager ? "Thêm sản phẩm đầu tiên cho cửa hàng." : "Chủ cửa hàng chưa thêm sản phẩm nào."}
                action={createButton}
              />
            )
          ) : (
            <>
              <div className="min-h-0 flex-1 overflow-auto">
                <ProductsTable
                  key={query.keyword ? "search" : "browse"}
                  shopId={shop.id}
                  rows={data?.rows ?? null}
                  categories={categories}
                  isLoading={isLoading}
                  isSearching={Boolean(query.keyword)}
                  isManager={isManager}
                  selection={selection}
                  sort={query.sort}
                  onSort={handleSort}
                  onStockChanged={reload}
                  onActiveChange={(product) =>
                    setPanel({ type: "active", products: [product], isActive: !product.is_active })
                  }
                />
              </div>
              {data && (
                <Pagination
                  pageIndex={query.pageIndex}
                  pageSize={query.pageSize}
                  totalItems={data.totalItems}
                  onPageChange={(pageIndex) => setQuery((current) => ({ ...current, pageIndex }))}
                  onPageSizeChange={(pageSize) => setQuery((current) => ({ ...current, pageSize, pageIndex: 1 }))}
                />
              )}
            </>
          )}
        </section>
      </div>

      {panel?.type === "active" && (
        <ConfirmDialog
          title={panel.isActive ? "Kinh doanh lại" : "Ngừng kinh doanh"}
          description={
            panel.isActive
              ? `${toLabel(panel.products)} sẽ bán và nhập lại được.`
              : `${toLabel(panel.products)} sẽ không bán và không nhập được nữa, biến thể cũng ngừng theo. Đơn hàng cũ, sổ kho và tồn hiện có vẫn giữ nguyên, sau này mở lại được.`
          }
          confirmLabel={panel.isActive ? "Kinh doanh lại" : "Ngừng kinh doanh"}
          isDangerous={!panel.isActive}
          onConfirm={() => handleActive(panel.products, panel.isActive)}
          onClose={closePanel}
        />
      )}
      {panel?.type === "import" && (
        <ImportExcelDialog
          shopId={shop.id}
          type="PRODUCT"
          title={panel.isImage ? "Nhập sản phẩm từ ảnh (AI)" : "Nhập sản phẩm từ Excel"}
          isImage={panel.isImage}
          submitLabel="Thêm sản phẩm"
          onSubmit={async (rows, requestId) => {
            const result = await importProductRows(shop.id, rows, requestId);
            // Lúc bấm Lưu máy chủ kiểm tra lại lần nữa, còn dòng lỗi thì trả về để sửa tiếp
            if (result.imported_count === 0) return result;
            finishCategory(`Đã thêm ${result.imported_count} sản phẩm.`);
            reload();
            return null;
          }}
          onClose={closePanel}
        />
      )}
      {panel?.type === "categories" && (
        <Overlay title="Danh mục" placement="left" onClose={closePanel}>
          {categoryPanel}
        </Overlay>
      )}
      {panel?.type === "create-category" && (
        <NameDialog
          title="Thêm danh mục"
          label="Tên danh mục"
          submitLabel="Thêm danh mục"
          onSubmit={async (name) => {
            await createCategory(shop.id, name);
            finishCategory(`Đã thêm danh mục ${name}.`);
          }}
          onClose={closePanel}
        />
      )}
      {panel?.type === "edit-category" && (
        <NameDialog
          title="Sửa danh mục"
          label="Tên danh mục"
          initialValue={panel.category.name}
          onSubmit={async (name) => {
            await updateCategory(shop.id, panel.category.id, name);
            finishCategory(`Đã cập nhật danh mục ${name}.`);
          }}
          onClose={closePanel}
        />
      )}
      {panel?.type === "delete-category" && (
        <ConfirmDialog
          title="Xóa danh mục"
          description={`Xóa danh mục ${panel.category.name}? Chỉ xóa được khi không còn sản phẩm nào thuộc danh mục này.`}
          confirmLabel="Xóa danh mục"
          isDangerous
          onConfirm={() => handleDeleteCategory(panel.category)}
          onClose={closePanel}
        />
      )}
    </div>
  );
}
