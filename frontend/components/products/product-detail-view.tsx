"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { CircleAlert, Trash2 } from "lucide-react";
import { AttributeSection, type AttributeActions } from "@/components/products/attribute-section";
import { toInitialStock, toProductRequest, type ProductFormValues } from "@/components/products/product-form";
import { ProductInfoSection } from "@/components/products/product-info-section";
import { UnitSection, type UnitActions } from "@/components/products/unit-section";
import { VariantSection } from "@/components/products/variant-section";
import { VariantSheet } from "@/components/products/variant-sheet";
import { useShop } from "@/components/shops/shop-context";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { Skeleton } from "@/components/ui/skeleton";
import { StateMessage } from "@/components/ui/state-message";
import { useToast } from "@/components/ui/toast";
import {
  createAttribute,
  createAttributeValue,
  createUnit,
  createVariant,
  deleteAttribute,
  deleteAttributeValue,
  deleteProduct,
  deleteUnit,
  getCategories,
  getProduct,
  updateAttribute,
  updateAttributeValue,
  updateProduct,
  updateUnit,
} from "@/lib/products";
import { useQuery } from "@/lib/use-query";
import type { Product } from "@/types/warehouse";

type OpenPanel = { type: "create" } | { type: "edit"; variant: Product } | { type: "delete"; product: Product };

export function ProductDetailView({ productId }: { productId: string }) {
  const router = useRouter();
  const showToast = useToast();
  const { shop } = useShop();
  const [panel, setPanel] = useState<OpenPanel | null>(null);
  const { data, error, reload } = useQuery(`${shop.id}:${productId}`, async (signal) => {
    const [root, categories] = await Promise.all([
      getProduct(shop.id, productId, signal),
      getCategories(shop.id, signal),
    ]);
    return { root, categories };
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

  const { root, categories } = data;
  const { product } = root;
  const hasVariants = root.variants.length > 0;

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

  const unitActions: UnitActions = {
    async create(baseUnit, name, conversionRate) {
      await createUnit(shop.id, product.id, {
        parent_id: baseUnit?.id ?? null,
        name,
        conversion_rate: conversionRate,
      });
      finish(`Đã thêm đơn vị ${name}.`);
    },
    async update(unit, name, conversionRate) {
      await updateUnit(shop.id, product.id, unit.id, { name, conversion_rate: conversionRate });
      finish(`Đã cập nhật đơn vị ${name}.`);
    },
    async remove(unit) {
      await deleteUnit(shop.id, product.id, unit.id);
      finish(`Đã xóa đơn vị ${unit.name}.`);
    },
  };

  async function handleVariantSubmit(values: ProductFormValues) {
    const body = toProductRequest(values);
    if (panel?.type === "edit") {
      await updateProduct(shop.id, panel.variant.id, body);
      finish(`Đã lưu biến thể ${body.name}.`);
    } else {
      await createVariant(shop.id, { ...body, parent_id: product.id, stock: toInitialStock(values) });
      finish(`Đã thêm biến thể ${body.name}.`);
    }
  }

  async function handleDelete(target: Product) {
    await deleteProduct(shop.id, target.id);
    if (target.id === product.id) {
      showToast(`Đã xóa ${target.name}.`);
      router.replace(listUrl);
      return;
    }
    finish(`Đã xóa ${target.name}.`);
  }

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
          <h1 className="break-words text-xl font-semibold">{product.name}</h1>
        </div>
        <Button
          variant="danger"
          disabled={hasVariants}
          title={hasVariants ? "Cần xóa hết biến thể trước" : undefined}
          onClick={() => setPanel({ type: "delete", product })}
        >
          <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
          Xóa
        </Button>
      </div>

      <div className="grid items-start gap-4 xl:grid-cols-[minmax(0,7fr)_minmax(0,3fr)]">
        <div className="min-w-0 space-y-4">
          <ProductInfoSection shopId={shop.id} root={root} categories={categories} onChanged={reload} />
          <VariantSection
            root={root}
            onStockChanged={reload}
            onCreate={() => setPanel({ type: "create" })}
            onEdit={(variant) => setPanel({ type: "edit", variant })}
            onDelete={(variant) => setPanel({ type: "delete", product: variant })}
          />
        </div>
        <div className="min-w-0 space-y-4">
          <AttributeSection root={root} actions={attributeActions} />
          <UnitSection root={root} actions={unitActions} />
        </div>
      </div>

      {(panel?.type === "create" || panel?.type === "edit") && (
        <VariantSheet
          shopId={shop.id}
          root={root}
          variant={panel.type === "edit" ? panel.variant : undefined}
          hasInitialStock={panel.type === "create"}
          onSubmit={handleVariantSubmit}
          onClose={() => setPanel(null)}
        />
      )}
      {panel?.type === "delete" && (
        <ConfirmDialog
          title={panel.product.parent_id ? "Xóa biến thể" : "Xóa sản phẩm"}
          description={`Xóa vĩnh viễn ${panel.product.name}? Thao tác này không thể hoàn tác.`}
          confirmLabel={panel.product.parent_id ? "Xóa biến thể" : "Xóa sản phẩm"}
          isDangerous
          onConfirm={() => handleDelete(panel.product)}
          onClose={() => setPanel(null)}
        />
      )}
    </div>
  );
}
