# Stage 1: build frontend
FROM node:20 AS frontend-build
WORKDIR /src/frontend
COPY frontend ./
RUN npm ci --legacy-peer-deps && VITE_BACKEND_URL="" npm run build

# Stage 2: build backend (Java 25, matching pom.xml and GitLab CI)
FROM maven:3-eclipse-temurin-25 AS build
RUN apt-get update -qq && apt-get install -y --no-install-recommends git && rm -rf /var/lib/apt/lists/*
WORKDIR /src
COPY . /src
# bring in the frontend dist from Stage 1
COPY --from=frontend-build /src/frontend/dist /src/frontend/dist
RUN mkdir -p /src/backend/src/main/resources/static && \
    cp -rv /src/frontend/dist/* /src/backend/src/main/resources/static/
WORKDIR /src/backend
# skip checkstyle — code quality is enforced in CI, not in the production image build
RUN mvn -B -DskipTests -Dcheckstyle.skip=true package

# Stage 3: minimal runtime image
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /src/backend/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
