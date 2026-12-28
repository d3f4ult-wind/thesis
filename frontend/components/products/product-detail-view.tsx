"use client";

/**
 * TRANG CHI TIẾT SẢN PHẨM, chỉ chủ vào được: sửa thông tin, quản lý biến thể và thuộc tính.
 * Không có nút xóa. Không bán nữa thì "ngừng kinh doanh", vì đơn hàng cũ và sổ kho vẫn phải tra được món này.
 */
import { useEffect, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { CircleAlert, CirclePlay, CircleStop } from "lucide-react";
import { AttributeSection, type AttributeActions } from "@/components/products/attribute-section";
import {
  toInitialStock,
  toProductForm,
  toProductRequest,
  toUpdateRequest,
  type ProductFormValues,
} from "@/components/products/product-form";
import { ProductInfoSection } from "@/components/products/product-info-section";
import { VariantSection } from "@/components/products/variant-section";
import { VariantSheet } from "@/components/products/variant-sheet";
import { useShop } from "@/components/shops/shop-context";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { Skeleton } from "@/components/ui/skeleton";
import { StateMessage } from "@/components/ui/state-message";
import { useToast } from "@/components/ui/toast";
import {
  createAttribute,
  createAttributeValue,
  createVariant,
  deleteAttribute,
  deleteAttributeValue,
  getCategories,
  getProduct,
  updateAttribute,
  updateAttributeValue,
  updateProduct,
  updateProductActive,
} from "@/lib/products";
import { getSuppliers } from "@/lib/suppliers";
import { useQuery } from "@/lib/use-query";
import type { Product } from "@/types/warehouse";

type OpenPanel = { type: "create" } | { type: "edit"; variant: Product } | { type: "active"; product: Product };

export function ProductDetailView({ productId }: { productId: string }) {
  const router = useRouter();
  const showToast = useToast();
  const { shop } = useShop();
  const [panel, setPanel] = useState<OpenPanel | null>(null);
  const { data, error, reload } = useQuery(`${shop.id}:${productId}`, async (signal) => {
    const [root, categories, suppliers] = await Promise.all([
      getProduct(shop.id, productId, signal),
      getCategories(shop.id, signal),
      getSuppliers(shop.id, signal),
    ]);
    return { root, categories, suppliers };
  });
  const listUrl = `/shops/${shop.id}/products`;
  const parentId = data?.root.product.parent_id;

  useEffect(() => {
    if (parentId) router.replace(`${listUrl}/${parentId}`);
  }, [parentId, listUrl, router]);

  if (error) {
    return (
      <StateMessage
        icon={CircleAlert}
        title="Không tải được sản phẩm"
        description={error}
        action={
          <span className="flex gap-2">
            <Button variant="outline" onClick={() => router.push(listUrl)}>
              Về danh sách
            </Button>
            <Button onClick={reload}>Thử lại</Button>
          </span>
        }
      />
    );
  }

  if (!data || parentId) {
    return (
      <div role="status" aria-label="Đang tải sản phẩm" className="space-y-4">
        <Skeleton className="h-12 w-72" />
        <div className="grid gap-4 xl:grid-cols-[7fr_3fr]">
          <Skeleton className="h-96" />
          <Skeleton className="h-64" />
        </div>
      </div>
    );
  }

  const { root, categories, suppliers } = data;
  const { product } = root;

  function finish(message: string) {
    setPanel(null);
    showToast(message);
    reload();
  }

  const attributeActions: AttributeActions = {
    async create(name, values) {
      await createAttribute(shop.id, product.id, name, values);
      finish(`Đã thêm thuộc tính ${name}.`);
    },
    async rename(attribute, name) {
      await updateAttribute(shop.id, product.id, attribute.id, name);
      finish("Đã đổi tên thuộc tính.");
    },
    async remove(attribute) {
      await deleteAttribute(shop.id, product.id, attribute.id);
      finish(`Đã xóa thuộc tính ${attribute.name}.`);
    },
    async addValue(attribute, value) {
      await createAttributeValue(shop.id, product.id, attribute.id, value);
      reload();
    },
    async renameValue(attribute, target, value) {
      await updateAttributeValue(shop.id, product.id, attribute.id, target.id, value);
      finish("Đã cập nhật giá trị.");
    },
    async removeValue(attribute, target) {
      await deleteAttributeValue(shop.id, product.id, attribute.id, target.id);
      finish(`Đã xóa giá trị ${target.value}.`);
    },
  };

  async function handleVariantSubmit(values: ProductFormValues) {
    if (panel?.type === "edit") {
      const saved = toProductForm(panel.variant, root.attributes);
      const variant = await updateProduct(shop.id, panel.variant.id, toUpdateRequest(values, saved));
      finish(`Đã lưu biến thể ${variant.name}.`);
    } else {
      const variant = await createVariant(shop.id, {
        ...toProductRequest(values),
        parent_id: product.id,
        stock: toInitialStock(values),
      });
      finish(`Đã thêm biến thể ${variant.name}.`);
    }
  }

  async function handleActive(target: Product) {
    await updateProductActive(shop.id, [target.id], !target.is_active);
    finish(target.is_active ? `Đã ngừng kinh doanh ${target.name}.` : `${target.name} đã bán lại được.`);
  }

  const activeVariantCount = root.variants.filter((variant) => variant.is_active).length;

  return (
    <div className="space-y-4">
      <div className="flex items-end justify-between gap-3">
        <div className="min-w-0">
          <nav aria-label="Đường dẫn" className="text-sm text-zinc-600">
            <Link
              href={listUrl}
              className="rounded hover:text-zinc-900 hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
            >
              Sản phẩm
            </Link>
          </nav>
          <h1 className="break-words text-xl font-semibold">
            {product.name} {!product.is_active && <Badge tone="neutral">Đã ngừng kinh doanh</Badge>}
          </h1>
        </div>
        <Button
          variant={product.is_active ? "danger" : "outline"}
          onClick={() => setPanel({ type: "active", product })}
        >
          {product.is_active ? (
            <CircleStop className="size-4" strokeWidth={1.75} aria-hidden />
          ) : (
            <CirclePlay className="size-4" strokeWidth={1.75} aria-hidden />
          )}
          {product.is_active ? "Ngừng kinh doanh" : "Kinh doanh lại"}
        </Button>
      </div>

      <div className="grid items-start gap-4 xl:grid-cols-[minmax(0,7fr)_minmax(0,3fr)]">
        <div className="min-w-0 space-y-4">
          <ProductInfoSection
            shopId={shop.id}
            root={root}
            categories={categories}
            suppliers={suppliers}
            onChanged={reload}
          />
          <VariantSection
            root={root}
            onStockChanged={reload}
            onCreate={() => setPanel({ type: "create" })}
            onEdit={(variant) => setPanel({ type: "edit", variant })}
            onActiveChange={(variant) => setPanel({ type: "active", product: variant })}
          />
        </div>
        <div className="min-w-0 space-y-4">
          <AttributeSection root={root} actions={attributeActions} />
        </div>
      </div>

      {(panel?.type === "create" || panel?.type === "edit") && (
        <VariantSheet
          shopId={shop.id}
          root={root}
          suppliers={suppliers}
          variant={panel.type === "edit" ? panel.variant : undefined}
          hasInitialStock={panel.type === "create"}
          isCostHidden
          onSubmit={handleVariantSubmit}
          onClose={() => setPanel(null)}
        />
      )}
      {panel?.type === "active" && (
        <ConfirmDialog
          title={panel.product.is_active ? "Ngừng kinh doanh" : "Kinh doanh lại"}
          description={
            panel.product.is_active
              ? `${panel.product.name} sẽ không bán và không nhập được nữa.${
                  !panel.product.parent_id && activeVariantCount > 0
                    ? ` ${activeVariantCount} biến thể cũng ngừng theo.`
                    : ""
                } Đơn hàng cũ, sổ kho và tồn hiện có vẫn giữ nguyên, sau này mở lại được.`
              : `${panel.product.name} sẽ bán và nhập lại được.${
                  !panel.product.parent_id && root.variants.length > 0
                    ? " Các biến thể vẫn đang ngừng, biến thể nào bán lại thì mở riêng."
                    : ""
                }`
          }
          confirmLabel={panel.product.is_active ? "Ngừng kinh doanh" : "Kinh doanh lại"}
          isDangerous={panel.product.is_active}
          onConfirm={() => handleActive(panel.product)}
          onClose={() => setPanel(null)}
        />
      )}
    </div>
  );
}
