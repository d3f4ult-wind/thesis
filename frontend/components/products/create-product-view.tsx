"use client";

import { useRef, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { AttributeSection } from "@/components/products/attribute-section";
import { DetailCard } from "@/components/products/detail-card";
import {
  addDraftVariant,
  createDraftAttributeActions,
  createDraftUnitActions,
  EMPTY_DRAFT,
  keepExistingRows,
  toCreateRequest,
  toDraftProduct,
} from "@/components/products/product-draft";
import { ProductFields } from "@/components/products/product-fields";
import {
  EMPTY_PRODUCT_FORM,
  hasErrors,
  validateProductForm,
  type ProductFormErrors,
  type ProductFormValues,
} from "@/components/products/product-form";
import { UnitSection } from "@/components/products/unit-section";
import { UNCATEGORIZED } from "@/components/products/use-products";
import { VariantSection } from "@/components/products/variant-section";
import { VariantSheet } from "@/components/products/variant-sheet";
import { useShop } from "@/components/shops/shop-context";
import { Button } from "@/components/ui/button";
import { FormError } from "@/components/ui/field";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { createProduct, getCategories } from "@/lib/products";
import { useQuery } from "@/lib/use-query";
import type { Product, ProductDetail } from "@/types/warehouse";

type OpenPanel = { type: "create" } | { type: "edit"; variant: Product };

export function CreateProductView() {
  const router = useRouter();
  const showToast = useToast();
  const { shop, productQuery } = useShop();
  const headerRef = useRef<HTMLDivElement>(null);
  const [form, setForm] = useState<ProductFormValues>(() => ({
    ...EMPTY_PRODUCT_FORM,
    categoryId: productQuery.categoryId === UNCATEGORIZED ? "" : productQuery.categoryId,
  }));
  const [draft, setDraft] = useState(EMPTY_DRAFT);
  const [panel, setPanel] = useState<OpenPanel | null>(null);
  const [errors, setErrors] = useState<ProductFormErrors>({});
  const [error, setError] = useState("");
  const [isUploading, setIsUploading] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const categoryQuery = useQuery(`categories:${shop.id}`, (signal) => getCategories(shop.id, signal));

  const listUrl = `/shops/${shop.id}/products`;
  const values: ProductFormValues = {
    ...form,
    attributeRows: keepExistingRows(form.attributeRows, draft.attributes),
    unitId: draft.units.find((unit) => !unit.parent_id)?.id ?? "",
  };
  const root: ProductDetail = { ...draft, product: toDraftProduct(shop.id, "draft", values) };
  const hasValueFields = draft.variants.length === 0 || values.attributeRows.length > 0;

  async function handleSubmit() {
    const nextErrors = validateProductForm(values);
    setErrors(nextErrors);
    setError("");
    if (hasErrors(nextErrors)) {
      headerRef.current?.scrollIntoView({ block: "end" });
      return;
    }
    setIsSubmitting(true);
    try {
      const product = await createProduct(shop.id, toCreateRequest(values, draft));
      showToast(`Đã thêm ${product.name}.`);
      router.replace(`${listUrl}/${product.id}`);
    } catch (cause) {
      setError(errorMessage(cause));
      setIsSubmitting(false);
      headerRef.current?.scrollIntoView({ block: "end" });
    }
  }

  async function handleVariantSubmit(variantValues: ProductFormValues) {
    if (panel?.type === "edit") {
      const next = toDraftProduct(shop.id, panel.variant.id, variantValues);
      setDraft((current) => ({
        ...current,
        variants: current.variants.map((variant) => (variant.id === next.id ? next : variant)),
      }));
    } else {
      setDraft(addDraftVariant(draft, shop.id, variantValues));
    }
    setPanel(null);
  }

  return (
    <div className="space-y-4">
      <div ref={headerRef} className="space-y-4">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <div>
            <nav aria-label="Đường dẫn" className="text-sm text-zinc-600">
              <Link
                href={listUrl}
                className="rounded hover:text-zinc-900 hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
              >
                Sản phẩm
              </Link>
            </nav>
            <h1 className="text-xl font-semibold">Thêm sản phẩm</h1>
          </div>
          <div className="flex gap-2">
            <Button variant="outline" disabled={isSubmitting} onClick={() => router.push(listUrl)}>
              Hủy
            </Button>
            <Button loading={isSubmitting} disabled={isUploading} onClick={handleSubmit}>
              Lưu sản phẩm
            </Button>
          </div>
        </div>
        <FormError message={error} />
        {categoryQuery.error && <FormError message={`Không tải được danh mục: ${categoryQuery.error}`} />}
      </div>

      <fieldset
        disabled={isSubmitting}
        className="grid min-w-0 items-start gap-4 xl:grid-cols-[minmax(0,3fr)_minmax(0,2fr)]"
      >
        <div className="min-w-0 space-y-4">
          <DetailCard title="Thông tin chung">
            <div className="space-y-5 p-4">
              <ProductFields
                shopId={shop.id}
                values={values}
                errors={errors}
                categories={categoryQuery.data ?? []}
                attributes={hasValueFields ? draft.attributes : []}
                isUploading={isUploading}
                onUploadingChange={setIsUploading}
                onChange={(changes) => setForm((current) => ({ ...current, ...changes }))}
              />
            </div>
          </DetailCard>
          <VariantSection
            root={root}
            onCreate={() => setPanel({ type: "create" })}
            onEdit={(variant) => setPanel({ type: "edit", variant })}
            onDelete={(target) =>
              setDraft((current) => ({
                ...current,
                variants: current.variants.filter((variant) => variant.id !== target.id),
              }))
            }
          />
        </div>
        <div className="min-w-0 space-y-4">
          <AttributeSection root={root} actions={createDraftAttributeActions(draft, setDraft)} />
          <UnitSection root={root} actions={createDraftUnitActions(draft, setDraft)} />
        </div>
      </fieldset>

      {panel && (
        <VariantSheet
          shopId={shop.id}
          root={root}
          variant={panel.type === "edit" ? panel.variant : undefined}
          onSubmit={handleVariantSubmit}
          onClose={() => setPanel(null)}
        />
      )}
    </div>
  );
}
