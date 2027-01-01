# Chạy các lệnh dưới đây ở thư mục gốc (nơi chứa Dockerfile này)
#
# Build từng image:
#   docker build --target backend -t thesis-backend:latest .
#   docker build --target frontend -t thesis-frontend:latest .
#
# Hoặc build cả hai bằng compose:
#   docker compose build backend frontend
#
# Chạy toàn bộ hệ thống sau khi build:
#   docker compose up -d
#
# Dừng hệ thống (dữ liệu vẫn giữ trong volume):
#   docker compose down

FROM maven:3.9-eclipse-temurin-25 AS backend-build
WORKDIR /app
COPY backend/pom.xml ./
COPY backend/src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -Dmaven.test.skip=true

FROM eclipse-temurin:25-jre-alpine AS backend
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=backend-build /app/target/*.jar app.jar
USER app
EXPOSE 3000
ENTRYPOINT ["java", "-jar", "app.jar"]

FROM node:24-alpine AS frontend-build
WORKDIR /app
ENV NEXT_TELEMETRY_DISABLED=1
ENV MINIO_URL=http://minio:9000
COPY frontend/package.json frontend/package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci
COPY frontend/ ./
RUN if ! grep -qE '^NEXT_PUBLIC_API_URL=https?://' .env; then echo "Thieu NEXT_PUBLIC_API_URL trong frontend/.env" >&2; exit 1; fi \
    && npm run build

FROM node:24-alpine AS frontend
WORKDIR /app
ENV NODE_ENV=production NEXT_TELEMETRY_DISABLED=1 PORT=3001 HOSTNAME=0.0.0.0
COPY --from=frontend-build --chown=node:node /app/.next/standalone ./
COPY --from=frontend-build --chown=node:node /app/.next/static ./.next/static
USER node
EXPOSE 3001
CMD ["node", "server.js"]
