# Etapa 1: compila o front-end. O Node só existe aqui, e não na imagem final
FROM node:24-slim AS frontend
WORKDIR /frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY frontend ./
RUN npm run build

# Etapa 2: compila com o JDK completo
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
# Se o projeto foi clonado no Windows, o mvnw pode vir com CRLF (\r\n).
# O Linux não entende o \r e responde "./mvnw: not found". Aqui removemos o \r
# e garantimos a permissão de execução, que o Windows não guarda.
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
RUN ./mvnw -q dependency:go-offline
COPY src src
COPY --from=frontend /frontend/dist/index.html src/main/resources/react/index.html
COPY --from=frontend /frontend/dist/assets src/main/resources/static/assets
RUN ./mvnw -q package -DskipTests

# Etapa 3: roda só com o JRE, imagem menor
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system app
USER app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
