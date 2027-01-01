import { ApiError } from "@/lib/api";

export const IMAGE_ACCEPT = "image/jpeg,image/png,image/webp";

const MAX_ORIGINAL_SIZE = 1024 * 1024;
const MAX_SIDE = 2560;

export async function compressImage(file: File, isJpegRequired = false): Promise<File> {
  if (!IMAGE_ACCEPT.split(",").includes(file.type)) {
    throw new ApiError(400, "Ảnh phải có định dạng JPG, PNG hoặc WEBP.");
  }
  if (!isJpegRequired && file.size <= MAX_ORIGINAL_SIZE) return file;

  let bitmap: ImageBitmap;
  try {
    bitmap = await createImageBitmap(file);
  } catch {
    throw new ApiError(400, `Không đọc được ảnh ${file.name}.`);
  }
  const scale = Math.min(1, MAX_SIDE / Math.max(bitmap.width, bitmap.height));
  const canvas = document.createElement("canvas");
  canvas.width = Math.max(1, Math.round(bitmap.width * scale));
  canvas.height = Math.max(1, Math.round(bitmap.height * scale));
  const context = canvas.getContext("2d");
  if (context) {
    context.fillStyle = "#ffffff";
    context.fillRect(0, 0, canvas.width, canvas.height);
    context.drawImage(bitmap, 0, 0, canvas.width, canvas.height);
  }
  bitmap.close();
  const blob = await new Promise<Blob | null>((resolve) => canvas.toBlob(resolve, "image/jpeg", 0.85));
  if (!context || !blob) throw new ApiError(400, `Không đọc được ảnh ${file.name}.`);
  return new File([blob], "image.jpg", { type: "image/jpeg" });
}
