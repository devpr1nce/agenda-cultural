# Etapa 1: compila com o JDK completo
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
RUN ./mvnw -q package -DskipTests

# Etapa 2: roda só com o JRE, imagem menor
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system app
USER app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
