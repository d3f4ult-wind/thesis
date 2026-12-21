# syntax=docker/dockerfile:1
# =====================================================================================
# Dockerfile – đóng gói ứng dụng QLBH (bản refactor E:\thesis) thành "image" Docker – CÁCH 2: máy chủ cloud
#
# Image = một "hộp" chứa sẵn Java + file .jar + giao diện của ứng dụng, chạy giống hệt nhau ở mọi máy có Docker.
# File này KHÔNG chạy trực tiếp: docker-compose.yml (cùng thư mục) gọi nó khi chạy
#     docker compose up -d --build
#
# Dockerfile chia 2 GIAI ĐOẠN (multi-stage build):
#   Giai đoạn 1 "build": image có Maven + JDK 25 biên dịch mã nguồn backend/ -> ra file .jar
#   Giai đoạn 2 (chạy) : chỉ chép file .jar + thư mục frontend/ sang image nhỏ hơn có JRE 25
#                        (không có Maven, không có mã nguồn Java) -> ít phần mềm thừa = ít lỗ hổng hơn.
#
# Thư mục gốc khi build (build context) là THƯ MỤC GỐC REPO (E:\thesis trên máy dev, ~/qlbh trên máy chủ) –
# khai báo trong docker-compose.yml. Lý do: image cần CẢ backend/ (mã Java) LẪN frontend/ (HTML/JS/CSS).
# Bản refactor KHÔNG nhét giao diện vào jar: ứng dụng đọc giao diện từ thư mục ngoài, đường dẫn lấy từ
# biến FRONTEND_DIR (application.properties: spring.web.resources.static-locations=file:${FRONTEND_DIR:../frontend}/).
#
# File Dockerfile.dockerignore cạnh file này quyết định file nào được gửi vào Docker: CHỈ backend/ và frontend/,
# và chặn hẳn backend/.env (file chứa mật khẩu MySQL, JWT_SECRET thật trên máy dev) -> bí mật không bao giờ vào image.
#
# Unit test KHÔNG chạy ở đây (-DskipTests): hãy chạy ".\mvnw.cmd test" trên máy dev TRƯỚC khi triển khai
# (39 ca kiểm thử, cần MySQL của máy dev).
# =====================================================================================

# ---------- GIAI ĐOẠN 1: BUILD ----------
# Cú pháp: FROM <image>:<tag> AS <tên giai đoạn>
#   maven:3.9-eclipse-temurin-25 = image chính thức của Maven 3.9 kèm JDK Temurin 25 (có bản cho máy x86 lẫn ARM,
#   nên chạy được trên máy ảo Ampere A1 của Oracle). pom.xml đặt java.version=25 nên bắt buộc JDK 25.
FROM maven:3.9-eclipse-temurin-25 AS build

# WORKDIR: chọn (và tự tạo) thư mục làm việc bên trong image; các lệnh sau chạy trong thư mục này.
WORKDIR /src

# COPY <nguồn (tính từ build context = gốc repo)> <đích trong image>: chỉ chép đúng 2 thứ cần để build.
COPY backend/pom.xml ./pom.xml
COPY backend/src ./src

# RUN: chạy lệnh trong lúc build image.
#   --mount=type=cache,target=/root/.m2 : giữ lại thư mục thư viện Maven (~/.m2) giữa các lần build
#                                         -> lần build sau không phải tải lại hàng trăm MB thư viện.
#   -B (batch) : chạy không hỏi đáp; -ntp : không in tiến trình tải từng file cho đỡ rối log.
#   package    : biên dịch + đóng gói -> target/backend-0.0.1-SNAPSHOT.jar (jar "béo": chứa cả Tomcat, Spring, thư viện).
#   cp target/backend-*.jar : dấu * khớp mọi phiên bản; file *.jar.original (bản chưa đóng gói) KHÔNG khớp vì đuôi khác.
#                             Nếu lỡ khớp 2 file thì cp báo lỗi và build dừng – tốt hơn là chép nhầm file.
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp -DskipTests package \
 && cp target/backend-*.jar /src/app.jar

# ---------- GIAI ĐOẠN 2: CHẠY ----------
# eclipse-temurin:25-jre = chỉ có Java Runtime 25 (không có trình biên dịch), nền Ubuntu, hỗ trợ x86 và ARM.
FROM eclipse-temurin:25-jre

# Tạo người dùng hệ thống "qlbh" không có quyền root, không đăng nhập được (nologin).
# Lý do: nếu ứng dụng bị lỗ hổng, kẻ tấn công chỉ có quyền của user này, không phải root trong container.
RUN groupadd --system qlbh \
 && useradd --system --gid qlbh --no-create-home --shell /usr/sbin/nologin qlbh

WORKDIR /app

# COPY --from=build: lấy file từ GIAI ĐOẠN 1 (không lấy gì khác của giai đoạn đó).
COPY --from=build /src/app.jar /app/app.jar
# Giao diện (HTML/JS/CSS, manifest + biểu tượng app) lấy thẳng từ build context. File thuộc root, user qlbh chỉ đọc được
# -> kể cả khi ứng dụng bị chiếm quyền cũng không sửa được giao diện để cài mã độc.
COPY frontend/ /app/frontend/

# ENV: biến môi trường có sẵn trong image. Ứng dụng đọc FRONTEND_DIR để biết thư mục giao diện.
ENV FRONTEND_DIR=/app/frontend

# Từ đây mọi lệnh (và chính ứng dụng) chạy bằng user qlbh.
USER qlbh

# EXPOSE chỉ là "ghi chú" ứng dụng nghe cổng 8080 bên trong container; KHÔNG tự mở cổng ra Internet
# (docker-compose.yml cố ý không mở cổng 8080, chỉ Caddy được nói chuyện với app).
EXPOSE 8080

# ENTRYPOINT: lệnh chạy khi container khởi động (dạng mảng JSON = chạy thẳng, không qua shell).
#   -Xmx768m : giới hạn bộ nhớ heap của Java 768 MB – dư cho cửa hàng nhỏ, không chiếm hết RAM của máy chủ.
#   Múi giờ: ứng dụng tự đặt Asia/Ho_Chi_Minh trong BackendApplication.main() nên không cần cấu hình thêm.
#   Các tham số "--spring...", "--springdoc..." trong docker-compose.yml (khóa command:) được nối vào SAU lệnh này.
ENTRYPOINT ["java", "-Xmx768m", "-jar", "/app/app.jar"]
