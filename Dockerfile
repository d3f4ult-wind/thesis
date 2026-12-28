# ĐÓNG GÓI BACKEND VÀ FRONTEND THÀNH HAI IMAGE. Bình thường không cần gọi trực tiếp, "docker compose up -d --build" tự gọi.
#
# Mỗi image làm hai chặng: chặng "build" có đủ đồ nghề (Maven, node_modules) nên rất nặng, chặng sau chỉ chép kết quả sang
# một image gọn hơn để chạy. Cả hai chạy bằng tài khoản thường, không phải root.
#
# Muốn build tay từng image (gõ ở thư mục gốc, nơi có file này):
#   docker build --target backend -t thesis-backend:production .
#   docker build --target frontend --build-arg APP_ENVIRONMENT=production -t thesis-frontend:production .

# ---------- Backend: biên dịch Java thành một file app.jar ----------
FROM maven:3.9-eclipse-temurin-25 AS backend-build
WORKDIR /app
COPY backend/pom.xml ./
COPY backend/src ./src
# --mount=type=cache giữ lại thư viện đã tải, lần build sau không phải tải lại
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -Dmaven.test.skip=true

FROM eclipse-temurin:25-jre-alpine AS backend
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=backend-build /app/target/*.jar app.jar
USER app
EXPOSE 3000
ENTRYPOINT ["java", "-jar", "app.jar"]

# ---------- Frontend: build Next.js ----------
FROM node:24-alpine AS frontend-build
ARG APP_ENVIRONMENT=production
WORKDIR /app
ENV NEXT_TELEMETRY_DISABLED=1
COPY frontend/package.json frontend/package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci
COPY frontend/ ./
# Lấy file .env đúng môi trường đang build. tr -d '\r' bỏ ký tự xuống dòng kiểu Windows
RUN case "$APP_ENVIRONMENT" in development|production) ;; *) echo "APP_ENVIRONMENT phai la development hoac production" >&2; exit 1 ;; esac \
    && if ! grep -qE '^NEXT_PUBLIC_API_URL=https?://' ".env.$APP_ENVIRONMENT"; then echo "Thieu NEXT_PUBLIC_API_URL trong frontend/.env.$APP_ENVIRONMENT" >&2; exit 1; fi \
    && tr -d '\r' < ".env.$APP_ENVIRONMENT" > .env.production.local \
    && rm -f .env.development .env.production \
    && npm run build

FROM node:24-alpine AS frontend
WORKDIR /app
ENV NODE_ENV=production NEXT_TELEMETRY_DISABLED=1 PORT=3001 HOSTNAME=0.0.0.0
COPY --from=frontend-build --chown=node:node /app/.next/standalone ./
COPY --from=frontend-build --chown=node:node /app/.next/static ./.next/static
USER node
EXPOSE 3001
CMD ["node", "server.js"]
