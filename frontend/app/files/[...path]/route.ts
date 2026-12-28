/**
 * XEM ẢNH SẢN PHẨM: /files/product/<mã cửa hàng>/<tên file>.
 *
 * Kho ảnh (MinIO) nằm kín trong mạng của Docker, trình duyệt không với tới được. Trang này đứng giữa: lấy ảnh từ kho rồi
 * đưa ra cho trình duyệt, nhờ vậy kho ảnh không phải mở cổng ra ngoài.
 *
 * Vì sao không khai báo "rewrites" trong next.config.ts cho gọn: Next.js chuyển thẳng câu trả lời của kho ảnh cho trình duyệt
 * và BỎ QUA các header bảo vệ khai báo ở đó. Tự đưa ra thì mình quyết định được loại file và header.
 */
const MINIO_URL = (process.env.MINIO_URL ?? "http://localhost:9000").replace(/\/$/, "");
const TIMEOUT_MS = 10_000;

/** Đúng dạng đường dẫn mà máy chủ đặt lúc nhận ảnh (hàm upload của MinioService). Dạng khác thì coi như không có. */
const IMAGE_PATH = /^product\/[0-9a-f-]{36}\/[0-9a-f-]{36}\.(jpg|png|webp)$/;

const CONTENT_TYPES: Record<string, string> = { jpg: "image/jpeg", png: "image/png", webp: "image/webp" };

export async function GET(_request: Request, { params }: { params: Promise<{ path: string[] }> }) {
  const path = (await params).path.join("/");
  const extension = IMAGE_PATH.exec(path)?.[1];
  if (!extension) return new Response(null, { status: 404 });

  // Kho ảnh chưa bật hoặc trả lời quá lâu: báo 502, trang vẫn dùng được, chỉ thiếu ảnh
  const signal = AbortSignal.timeout(TIMEOUT_MS);
  const image = await fetch(`${MINIO_URL}/thesis/${path}`, { cache: "no-store", signal }).catch(() => null);
  if (!image) return new Response(null, { status: 502 });
  if (!image.ok) {
    await image.body?.cancel();
    return new Response(null, { status: 404 });
  }

  return new Response(image.body, {
    headers: {
      // Loại file lấy theo đuôi mà máy chủ đã đặt, không tin loại do kho ảnh trả về
      "Content-Type": CONTENT_TYPES[extension],
      // Đổi ảnh thì tên file cũng đổi, nên trình duyệt cứ giữ ảnh đã tải, lần sau khỏi tải lại
      "Cache-Control": "public, max-age=31536000, immutable",
    },
  });
}
