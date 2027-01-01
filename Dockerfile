#   docker build --target backend -t thesis:backend .
#   docker build --target frontend -t thesis:frontend .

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
RUN npm run build

FROM node:24-alpine AS frontend
WORKDIR /app
ENV NODE_ENV=production NEXT_TELEMETRY_DISABLED=1 PORT=3001 HOSTNAME=0.0.0.0
COPY --from=frontend-build --chown=node:node /app/.next/standalone ./
COPY --from=frontend-build --chown=node:node /app/.next/static ./.next/static
USER node
EXPOSE 3001
CMD ["node", "server.js"]
