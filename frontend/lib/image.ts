/** Thu nhỏ ảnh ngay trên máy trước khi gửi lên: ảnh chụp điện thoại 8 MB còn vài trăm KB, gửi và mở lại nhanh hơn nhiều. */
import { ApiError } from "@/lib/api";

export const IMAGE_ACCEPT = "image/jpeg,image/png,image/webp";

/** File nhẹ hơn maxSize thì giữ nguyên. Nặng hơn thì thu cho cạnh dài còn tối đa maxSide điểm ảnh. */
interface CompressLimit {
  maxSize: number;
  maxSide: number;
}

/** Ảnh bảng giá cho AI đọc: phải còn đủ nét để đọc chữ nhỏ. */
const READ_LIMIT: CompressLimit = { maxSize: 1024 * 1024, maxSide: 2560 };

/** Ảnh sản phẩm: xem kín màn hình là đủ, để càng nhẹ càng tốt vì trang Bán hàng tải nhiều ảnh một lúc bằng mạng điện thoại. */
export const PRODUCT_LIMIT: CompressLimit = { maxSize: 300 * 1024, maxSide: 1280 };

export async function compressImage(file: File, { maxSize, maxSide }: CompressLimit = READ_LIMIT): Promise<File> {
  if (!IMAGE_ACCEPT.split(",").includes(file.type)) {
    throw new ApiError(400, "Ảnh phải có định dạng JPG, PNG hoặc WEBP.");
  }
  if (file.size <= maxSize) return file;

  let bitmap: ImageBitmap;
  try {
    bitmap = await createImageBitmap(file);
  } catch {
    throw new ApiError(400, `Không đọc được ảnh ${file.name}.`);
  }
  const scale = Math.min(1, maxSide / Math.max(bitmap.width, bitmap.height));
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
