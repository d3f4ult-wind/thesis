"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { SelectField, TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { Skeleton } from "@/components/ui/skeleton";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { getShopAi, updateShopAi } from "@/lib/shops";
import { useQuery } from "@/lib/use-query";
import { validateApiKey } from "@/lib/validation";

interface AiDialogProps {
  shopId: string;
  onSaved: () => void;
  onClose: () => void;
}

export function AiDialog({ shopId, onSaved, onClose }: AiDialogProps) {
  const showToast = useToast();
  const { data, error, reload } = useQuery(`shop-ai:${shopId}`, (signal) => getShopAi(shopId, signal));
  const [selectedModel, setSelectedModel] = useState<string | null>(null);
  const [apiKey, setApiKey] = useState("");
  const [fieldError, setFieldError] = useState<string>();
  const [isSubmitting, setIsSubmitting] = useState(false);
  const model = selectedModel ?? data?.model ?? "";

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextError = validateApiKey(apiKey);
    setFieldError(nextError);
    if (nextError || !model) return;
    setIsSubmitting(true);
    try {
      await updateShopAi(shopId, { model, api_key: apiKey.trim() || null });
      onSaved();
    } catch (cause) {
      showToast(errorMessage(cause), "error");
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title="AI" isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          {error ? (
            <div role="alert" className="space-y-3 text-sm text-rose-700">
              <p>{error}</p>
              <Button variant="outline" onClick={reload}>
                Thử lại
              </Button>
            </div>
          ) : !data ? (
            <div role="status" aria-label="Đang tải cài đặt AI" className="space-y-5">
              <Skeleton className="h-16" />
              <Skeleton className="h-16" />
            </div>
          ) : (
            <>
              <SelectField
                label="Model"
                disabled={isSubmitting}
                value={model}
                onChange={(event) => setSelectedModel(event.target.value)}
              >
                {data.models.map(({ value, name }) => (
                  <option key={value} value={value}>
                    {name}
                  </option>
                ))}
              </SelectField>
              <TextField
                label="API key"
                type="password"
                autoComplete="new-password"
                placeholder="Để trống để giữ key đã lưu"
                disabled={isSubmitting}
                value={apiKey}
                error={fieldError}
                onChange={(event) => setApiKey(event.target.value)}
              />
            </>
          )}
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={isSubmitting} disabled={!data}>
            Lưu
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
