import type { AttributeActions } from "@/components/products/attribute-section";
import {
  toInitialStock,
  toProductRequest,
  type AttributeRow,
  type ProductFormValues,
} from "@/components/products/product-form";
import type { UnitActions } from "@/components/products/unit-section";
import { ApiError } from "@/lib/api";
import type {
  Product,
  ProductAttribute,
  ProductAttributeSelection,
  ProductCreateRequest,
  ProductUnit,
} from "@/types/warehouse";

const MAX_VARIANTS = 100;

export interface ProductDraft {
  attributes: ProductAttribute[];
  units: ProductUnit[];
  variants: Product[];
}

export const EMPTY_DRAFT: ProductDraft = { attributes: [], units: [], variants: [] };

type UpdateDraft = (update: (draft: ProductDraft) => ProductDraft) => void;

let nextId = 0;

function createId() {
  return `draft-${++nextId}`;
}

function assertUnique(names: string[], name: string, message: string) {
  if (names.some((item) => item.toLowerCase() === name.toLowerCase())) throw new ApiError(400, message);
}

function mapAttribute(
  draft: ProductDraft,
  id: string,
  update: (attribute: ProductAttribute) => ProductAttribute,
): ProductDraft {
  return {
    ...draft,
    attributes: draft.attributes.map((attribute) => (attribute.id === id ? update(attribute) : attribute)),
  };
}

function removeValues(variants: Product[], valueIds: string[]): Product[] {
  return variants.map((variant) => ({
    ...variant,
    attribute_value_ids: variant.attribute_value_ids.filter((id) => !valueIds.includes(id)),
  }));
}

export function toDraftProduct(shopId: string, id: string, values: ProductFormValues): Product {
  return {
    ...toProductRequest(values),
    id,
    shop_id: shopId,
    parent_id: null,
    stock: toInitialStock(values),
    created_at: "",
    updated_at: "",
  };
}

export function addDraftVariant(draft: ProductDraft, shopId: string, values: ProductFormValues): ProductDraft {
  if (draft.variants.length >= MAX_VARIANTS) {
    throw new ApiError(400, `Chỉ được tạo tối đa ${MAX_VARIANTS} biến thể mỗi lần.`);
  }
  return { ...draft, variants: [...draft.variants, toDraftProduct(shopId, createId(), values)] };
}

export function createDraftAttributeActions(draft: ProductDraft, onUpdate: UpdateDraft): AttributeActions {
  const duplicatedName = "Tên thuộc tính đã có.";
  const duplicatedValue = "Giá trị này đã có.";

  function valuesOf(attributeId: string, exceptId?: string) {
    const attribute = draft.attributes.find((item) => item.id === attributeId);
    return (attribute?.values ?? []).filter((value) => value.id !== exceptId).map((value) => value.value);
  }

  function namesExcept(id?: string) {
    return draft.attributes.filter((attribute) => attribute.id !== id).map((attribute) => attribute.name);
  }

  return {
    async create(name, values) {
      assertUnique(namesExcept(), name, duplicatedName);
      const attribute = { id: createId(), name, values: values.map((value) => ({ id: createId(), value })) };
      onUpdate((current) => ({ ...current, attributes: [...current.attributes, attribute] }));
    },
    async rename(attribute, name) {
      assertUnique(namesExcept(attribute.id), name, duplicatedName);
      onUpdate((current) => mapAttribute(current, attribute.id, (item) => ({ ...item, name })));
    },
    async remove(attribute) {
      const valueIds = attribute.values.map((value) => value.id);
      onUpdate((current) => ({
        ...current,
        attributes: current.attributes.filter((item) => item.id !== attribute.id),
        variants: removeValues(current.variants, valueIds),
      }));
    },
    async addValue(attribute, value) {
      assertUnique(valuesOf(attribute.id), value, duplicatedValue);
      const next = { id: createId(), value };
      onUpdate((current) =>
        mapAttribute(current, attribute.id, (item) => ({ ...item, values: [...item.values, next] })),
      );
    },
    async renameValue(attribute, target, value) {
      assertUnique(valuesOf(attribute.id, target.id), value, duplicatedValue);
      onUpdate((current) =>
        mapAttribute(current, attribute.id, (item) => ({
          ...item,
          values: item.values.map((existing) => (existing.id === target.id ? { ...existing, value } : existing)),
        })),
      );
    },
    async removeValue(attribute, target) {
      onUpdate((current) => ({
        ...mapAttribute(current, attribute.id, (item) => ({
          ...item,
          values: item.values.filter((existing) => existing.id !== target.id),
        })),
        variants: removeValues(current.variants, [target.id]),
      }));
    },
  };
}

export function createDraftUnitActions(draft: ProductDraft, onUpdate: UpdateDraft): UnitActions {
  const duplicated = "Tên đơn vị đã có.";

  return {
    async create(baseUnit, name, conversionRate) {
      assertUnique(
        draft.units.map((unit) => unit.name),
        name,
        duplicated,
      );
      const unit = { id: createId(), parent_id: baseUnit?.id ?? null, name, conversion_rate: conversionRate };
      onUpdate((current) => ({ ...current, units: [...current.units, unit] }));
    },
    async update(target, name, conversionRate) {
      assertUnique(
        draft.units.filter((unit) => unit.id !== target.id).map((unit) => unit.name),
        name,
        duplicated,
      );
      onUpdate((current) => ({
        ...current,
        units: current.units.map((unit) =>
          unit.id === target.id ? { ...unit, name, conversion_rate: conversionRate } : unit,
        ),
      }));
    },
    async remove(target) {
      onUpdate((current) => {
        const units = current.units.filter((unit) => unit.id !== target.id && unit.parent_id !== target.id);
        const variants = current.variants.map((variant) =>
          units.some((unit) => unit.id === variant.unit_id) ? variant : { ...variant, unit_id: null },
        );
        return { ...current, units, variants };
      });
    },
  };
}

function toSelections(attributes: ProductAttribute[], valueIds: string[]): ProductAttributeSelection[] {
  return attributes.flatMap((attribute) =>
    attribute.values
      .filter((value) => valueIds.includes(value.id))
      .map((value) => ({ name: attribute.name, value: value.value })),
  );
}

export function toCreateRequest(values: ProductFormValues, draft: ProductDraft): ProductCreateRequest {
  const { attributes, units, variants } = draft;
  const baseUnit = units.find((unit) => !unit.parent_id);
  const product = toProductRequest(values);
  return {
    product_category_id: product.product_category_id,
    code: product.code,
    name: product.name,
    description: product.description,
    sale_price: product.sale_price,
    cost_price: product.cost_price,
    image_url: product.image_url,
    has_stock: product.has_stock,
    validate_stock: product.validate_stock,
    min_stock: product.min_stock,
    max_stock: product.max_stock,
    stock: toInitialStock(values),
    attributes: attributes.map((attribute) => ({
      name: attribute.name,
      values: attribute.values.map((value) => value.value),
    })),
    attribute_values: toSelections(attributes, product.attribute_value_ids),
    unit: baseUnit
      ? {
          name: baseUnit.name,
          sub_units: units
            .filter((unit) => unit.parent_id)
            .map((unit) => ({ name: unit.name, conversion_rate: unit.conversion_rate ?? 1 })),
        }
      : null,
    unit_name: units.find((unit) => unit.id === product.unit_id)?.name ?? null,
    variants: variants.map((variant) => ({
      code: variant.code,
      name: variant.name,
      sale_price: variant.sale_price,
      cost_price: variant.cost_price,
      image_url: variant.image_url,
      has_stock: variant.has_stock,
      validate_stock: variant.validate_stock,
      min_stock: variant.min_stock,
      max_stock: variant.max_stock,
      stock: variant.stock,
      unit_name: units.find((unit) => unit.id === variant.unit_id)?.name ?? null,
      attribute_values: toSelections(attributes, variant.attribute_value_ids),
    })),
  };
}

export function keepExistingRows(rows: AttributeRow[], attributes: ProductAttribute[]): AttributeRow[] {
  return rows.filter((row) => {
    if (!row.attributeId) return true;
    const attribute = attributes.find((item) => item.id === row.attributeId);
    return attribute && (!row.valueId || attribute.values.some((value) => value.id === row.valueId));
  });
}
