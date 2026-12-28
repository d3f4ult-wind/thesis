"use client";

/**
 * Thẻ Thuộc tính: khai báo các điểm khác nhau giữa các biến thể, ví dụ "Chiều dài" gồm 40 cm, 60 cm, 80 cm.
 *
 * Trang thêm mới và trang chi tiết dùng chung thẻ này nhưng lưu khác nhau (một bên lưu tạm trong máy, một bên gọi máy chủ),
 * nên các hàm lưu được truyền vào qua "actions".
 */
import { useState } from "react";
import { Pencil, Plus, Trash2, X } from "lucide-react";
import { CreateAttributeDialog } from "@/components/products/create-attribute-dialog";
import { DetailCard } from "@/components/products/detail-card";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { CONTROL_CLASS } from "@/components/ui/field";
import { NameDialog } from "@/components/ui/name-dialog";
import { errorMessage } from "@/lib/api";
import { cn } from "@/lib/utils";
import { validateName } from "@/lib/validation";
import type { ProductAttribute, ProductAttributeValue, ProductDetail } from "@/types/warehouse";

interface AddValueFormProps {
  attribute: ProductAttribute;
  onAdd: (value: string) => Promise<void>;
}

function AddValueForm({ attribute, onAdd }: AddValueFormProps) {
  const [value, setValue] = useState("");
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (isSubmitting) return;
    const next = value.trim();
    const isDuplicated = attribute.values.some((item) => item.value.toLowerCase() === next.toLowerCase());
    const nextError = validateName(next, "Giá trị") ?? (isDuplicated ? "Giá trị này đã có." : "");
    setError(nextError);
    if (nextError) return;
    setIsSubmitting(true);
    try {
      await onAdd(next);
      setValue("");
    } catch (cause) {
      setError(errorMessage(cause));
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <form noValidate onSubmit={handleSubmit} className="space-y-1.5">
      <div className="flex gap-2">
        <input
          aria-label={`Giá trị mới của ${attribute.name}`}
          aria-invalid={Boolean(error)}
          placeholder="Thêm giá trị"
          value={value}
          onChange={(event) => setValue(event.target.value)}
          className={cn(CONTROL_CLASS, "h-9 min-w-0 flex-1")}
        />
        <Button type="submit" variant="outline" className="h-9 px-3" loading={isSubmitting}>
          Thêm
        </Button>
      </div>
      {error && (
        <p role="alert" className="text-sm text-rose-700">
          {error}
        </p>
      )}
    </form>
  );
}

type OpenPanel =
  | { type: "create" }
  | { type: "edit" | "delete"; attribute: ProductAttribute }
  | { type: "edit-value" | "delete-value"; attribute: ProductAttribute; value: ProductAttributeValue };

export interface AttributeActions {
  create: (name: string, values: string[]) => Promise<void>;
  rename: (attribute: ProductAttribute, name: string) => Promise<void>;
  remove: (attribute: ProductAttribute) => Promise<void>;
  addValue: (attribute: ProductAttribute, value: string) => Promise<void>;
  renameValue: (attribute: ProductAttribute, target: ProductAttributeValue, value: string) => Promise<void>;
  removeValue: (attribute: ProductAttribute, target: ProductAttributeValue) => Promise<void>;
}

interface AttributeSectionProps {
  root: ProductDetail;
  actions: AttributeActions;
}

export function AttributeSection({ root, actions }: AttributeSectionProps) {
  const [panel, setPanel] = useState<OpenPanel | null>(null);

  function closePanel() {
    setPanel(null);
  }

  function usageWarning(values: ProductAttributeValue[]) {
    const count = [root.product, ...root.variants].filter((product) =>
      values.some((value) => product.attribute_value_ids.includes(value.id)),
    ).length;
    return count > 0 ? ` ${count} sản phẩm đang dùng sẽ bị gỡ giá trị này.` : "";
  }

  return (
    <DetailCard
      title="Thuộc tính"
      action={
        <Button variant="outline" className="h-9 px-3" onClick={() => setPanel({ type: "create" })}>
          <Plus className="size-4" strokeWidth={1.75} aria-hidden />
          Thêm
        </Button>
      }
    >
      {root.attributes.length === 0 ? (
        <p className="px-4 py-6 text-sm text-zinc-600">
          Chưa có thuộc tính. Thêm màu sắc, kích cỡ… để phân biệt các biến thể.
        </p>
      ) : (
        <ul className="divide-y divide-zinc-200">
          {root.attributes.map((attribute) => (
            <li key={attribute.id} className="space-y-2.5 px-4 py-3">
              <div className="flex items-start gap-3">
                <h3 className="max-w-1/3 shrink-0 break-words py-2 text-sm font-medium">{attribute.name}</h3>
                <ul className="flex min-w-0 flex-1 flex-wrap gap-2">
                  {attribute.values.map((value) => (
                    <li key={value.id} className="flex max-w-full rounded-lg border border-zinc-200 bg-zinc-50 text-sm">
                      <button
                        type="button"
                        title="Sửa giá trị"
                        onClick={() => setPanel({ type: "edit-value", attribute, value })}
                        className="min-w-0 break-words rounded-l-lg py-1.5 pl-3 pr-1.5 text-left hover:text-amber-700 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
                      >
                        {value.value}
                      </button>
                      <button
                        type="button"
                        aria-label={`Xóa giá trị ${value.value}`}
                        onClick={() => setPanel({ type: "delete-value", attribute, value })}
                        className="rounded-r-lg px-2 text-zinc-600 hover:bg-rose-50 hover:text-rose-700 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
                      >
                        <X className="size-3.5" strokeWidth={1.75} aria-hidden />
                      </button>
                    </li>
                  ))}
                </ul>
                <span className="flex shrink-0">
                  <Button
                    variant="ghost"
                    size="icon"
                    title="Đổi tên"
                    aria-label={`Đổi tên thuộc tính ${attribute.name}`}
                    onClick={() => setPanel({ type: "edit", attribute })}
                  >
                    <Pencil className="size-4" strokeWidth={1.75} aria-hidden />
                  </Button>
                  <Button
                    variant="ghost"
                    size="icon"
                    title="Xóa"
                    aria-label={`Xóa thuộc tính ${attribute.name}`}
                    className="hover:bg-rose-50 hover:text-rose-700"
                    onClick={() => setPanel({ type: "delete", attribute })}
                  >
                    <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
                  </Button>
                </span>
              </div>
              <AddValueForm
                attribute={attribute}
                onAdd={(value) => actions.addValue(attribute, value)}
              />
            </li>
          ))}
        </ul>
      )}

      {panel?.type === "create" && (
        <CreateAttributeDialog
          onSubmit={async (name, values) => {
            await actions.create(name, values);
            closePanel();
          }}
          onClose={closePanel}
        />
      )}
      {panel?.type === "edit" && (
        <NameDialog
          title="Đổi tên thuộc tính"
          label="Tên thuộc tính"
          initialValue={panel.attribute.name}
          onSubmit={async (name) => {
            await actions.rename(panel.attribute, name);
            closePanel();
          }}
          onClose={closePanel}
        />
      )}
      {panel?.type === "edit-value" && (
        <NameDialog
          title={`Sửa giá trị ${panel.attribute.name}`}
          label="Giá trị"
          initialValue={panel.value.value}
          onSubmit={async (value) => {
            await actions.renameValue(panel.attribute, panel.value, value);
            closePanel();
          }}
          onClose={closePanel}
        />
      )}
      {panel?.type === "delete" && (
        <ConfirmDialog
          title="Xóa thuộc tính"
          description={`Xóa thuộc tính ${panel.attribute.name} cùng mọi giá trị của nó?${usageWarning(panel.attribute.values)}`}
          confirmLabel="Xóa thuộc tính"
          isDangerous
          onConfirm={async () => {
            await actions.remove(panel.attribute);
            closePanel();
          }}
          onClose={closePanel}
        />
      )}
      {panel?.type === "delete-value" && (
        <ConfirmDialog
          title="Xóa giá trị"
          description={`Xóa giá trị ${panel.value.value} của ${panel.attribute.name}?${usageWarning([panel.value])}`}
          confirmLabel="Xóa giá trị"
          isDangerous
          onConfirm={async () => {
            await actions.removeValue(panel.attribute, panel.value);
            closePanel();
          }}
          onClose={closePanel}
        />
      )}
    </DetailCard>
  );
}
