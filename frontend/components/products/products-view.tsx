"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { CircleAlert, Download, FileSpreadsheet, Package, Plus, Search, SearchX, Sparkles, Tags, Trash2 } from "lucide-react";
import { ImportExcelDialog } from "@/components/excel/import-excel-dialog";
import { CategoryPanel } from "@/components/products/category-panel";
import { ExportProductsDialog } from "@/components/products/export-products-dialog";
import { ProductsTable } from "@/components/products/products-table";
import { useProductSelection } from "@/components/products/use-product-selection";
import { UNCATEGORIZED, useProducts } from "@/components/products/use-products";
import { useShop } from "@/components/shops/shop-context";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { CONTROL_CLASS } from "@/components/ui/field";
import { NameDialog } from "@/components/ui/name-dialog";
import { Overlay } from "@/components/ui/overlay";
import { Pagination } from "@/components/ui/pagination";
import { StateMessage } from "@/components/ui/state-message";
import { useToast } from "@/components/ui/toast";
import {
  createCategory,
  deleteCategory,
  deleteProduct,
  deleteProducts,
  getCategories,
  updateCategory,
} from "@/lib/products";
import { useQuery } from "@/lib/use-query";
import { cn } from "@/lib/utils";
import type { Product, ProductCategory, ProductField } from "@/types/warehouse";

const SEARCH_DELAY = 300;

type OpenPanel =
  | { type: "delete"; product: Product }
  | { type: "delete-selected" }
  | { type: "categories" }
  | { type: "import"; isImage: boolean }
  | { type: "export" }
  | { type: "create-category" }
  | { type: "edit-category"; category: ProductCategory }
  | { type: "delete-category"; category: ProductCategory };

export function ProductsView() {
  const router = useRouter();
  const showToast = useToast();
  const { shop, productQuery: query, setProductQuery: setQuery } = useShop();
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

  const selectedRootCount = selection.products.filter((product) => !product.parent_id).length;
  const selectedVariantCount = selection.products.length - selectedRootCount;
  const selectionLabel = [
    selectedRootCount > 0 && `${selectedRootCount} sản phẩm`,
    selectedVariantCount > 0 && `${selectedVariantCount} biến thể`,
  ]
    .filter(Boolean)
    .join(" và ");
  const hasFilters = Boolean(keyword.trim() || query.keyword || query.categoryId);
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
    setQuery((current) => ({ ...current, keyword: "", categoryId: "", pageIndex: 1 }));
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

  function finishDelete(deletedIds: string[], message: string) {
    closePanel();
    showToast(message);
    const isPageEmpty = data?.rows.every((row) => deletedIds.includes(row.product.id));
    if (isPageEmpty && query.pageIndex > 1) {
      setQuery((current) => ({ ...current, pageIndex: current.pageIndex - 1 }));
    }
    reload();
  }

  async function handleDelete(product: Product) {
    await deleteProduct(shop.id, product.id);
    finishDelete([product.id], `Đã xóa ${product.name}.`);
  }

  async function handleDeleteSelected() {
    const ids = selection.products.map((product) => product.id);
    await deleteProducts(shop.id, ids);
    selection.clear();
    finishDelete(ids, `Đã xóa ${selectionLabel}.`);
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

  const createButton = (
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
      onSelect={handleSelectCategory}
      onCreate={() => setPanel({ type: "create-category" })}
      onEdit={(category) => setPanel({ type: "edit-category", category })}
      onDelete={(category) => setPanel({ type: "delete-category", category })}
      onReload={categoryQuery.reload}
    />
  );

  return (
    <div className="flex min-h-full flex-col gap-4 lg:h-full">
      <div className="flex shrink-0 items-center justify-between gap-3">
        <h1 className="text-xl font-semibold">Sản phẩm</h1>
        <div className="flex flex-wrap justify-end gap-2">
          <Button variant="outline" onClick={() => setPanel({ type: "import", isImage: true })}>
            <Sparkles className="size-4" strokeWidth={1.75} aria-hidden />
            Nhập bằng AI
          </Button>
          <Button variant="outline" onClick={() => setPanel({ type: "import", isImage: false })}>
            <FileSpreadsheet className="size-4" strokeWidth={1.75} aria-hidden />
            Nhập Excel
          </Button>
          <Button variant="outline" onClick={() => setPanel({ type: "export" })}>
            <Download className="size-4" strokeWidth={1.75} aria-hidden />
            Xuất Excel
          </Button>
          {createButton}
        </div>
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
          <div className="flex shrink-0 gap-2 border-b border-zinc-200 p-3">
            <div className="relative min-w-0 flex-1 lg:max-w-80">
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
            {!error && selection.products.length > 0 && (
              <Button
                variant="danger"
                className="ml-auto shrink-0"
                disabled={isLoading}
                onClick={() => setPanel({ type: "delete-selected" })}
              >
                <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
                Xóa đã chọn ({selection.products.length})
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
                description="Thêm sản phẩm đầu tiên cho cửa hàng."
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
                  selection={selection}
                  sort={query.sort}
                  onSort={handleSort}
                  onStockChanged={reload}
                  onDelete={(product) => setPanel({ type: "delete", product })}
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

      {panel?.type === "delete" && (
        <ConfirmDialog
          title="Xóa sản phẩm"
          description={`Xóa vĩnh viễn ${panel.product.name}? Thao tác này không thể hoàn tác.`}
          confirmLabel="Xóa sản phẩm"
          isDangerous
          onConfirm={() => handleDelete(panel.product)}
          onClose={closePanel}
        />
      )}
      {panel?.type === "delete-selected" && (
        <ConfirmDialog
          title="Xóa hàng loạt"
          description={`Xóa vĩnh viễn ${selectionLabel} đã chọn? Thao tác này không thể hoàn tác.`}
          confirmLabel="Xóa đã chọn"
          isDangerous
          onConfirm={handleDeleteSelected}
          onClose={closePanel}
        />
      )}
      {panel?.type === "import" && (
        <ImportExcelDialog
          shopId={shop.id}
          type="PRODUCT"
          title={panel.isImage ? "Nhập sản phẩm bằng AI" : "Nhập sản phẩm từ Excel"}
          isImage={panel.isImage}
          onImported={(count) => {
            finishCategory(`Đã nhập ${count} sản phẩm.`);
            reload();
          }}
          onClose={closePanel}
        />
      )}
      {panel?.type === "export" && (
        <ExportProductsDialog
          shopId={shop.id}
          categories={categories}
          onExported={() => {
            closePanel();
            showToast("Đã xuất file Excel sản phẩm.");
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
