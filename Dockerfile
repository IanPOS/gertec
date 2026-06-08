# ─── Stage 1: Build ───────────────────────────────────────────────────────────
FROM maven:3.9.6-eclipse-temurin-21 AS build

WORKDIR /build
COPY pom.xml .
# Baixa dependências antes de copiar o fonte (cache de camadas)
RUN mvn dependency:go-offline -q

COPY src ./src
RUN mvn clean package -Dmaven.test.skip=true -q

# ─── Stage 2: Runtime ─────────────────────────────────────────────────────────
# Eclipse Temurin 21 (Ubuntu 22.04 "jammy") — mais estável que o OpenJDK empacotado
# pela Ubuntu. O Ubuntu's OpenJDK 21.0.10+7 tem bugs conhecidos no G1 GC que causam
# SIGSEGV em G1ParCopyClosure::do_oop quando código nativo (JNA) usa grandes structs.
FROM eclipse-temurin:21-jre-jammy

LABEL org.opencontainers.image.description="gertec — middleware GERTEC + Sankhya OM"

# curl — usado pelo healthcheck do docker-compose
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/*

# ─── Instalar libTCgertec ─────────────────────────────────────────────────────
# Copia a lib nativa para /usr/local/lib e cria o link canônico
COPY libs/libTCgertec_x64.so /usr/local/lib/libTCgertec.so

# Registra /usr/local/lib no linker e atualiza o cache
RUN echo "/usr/local/lib" >> /etc/ld.so.conf.d/gertec.conf \
 && ldconfig

# ─── Aplicação ────────────────────────────────────────────────────────────────
WORKDIR /app
COPY --from=build /build/target/gertec-*.jar app.jar

# Porta Spring Boot (HTTP / Actuator)
EXPOSE 8080
# Porta do servidor SC501 (terminal → servidor)
EXPOSE 6500

ENV SPRING_PROFILES_ACTIVE=prod
ENV JAVA_OPTS="-XX:+UseSerialGC -Xms64m -Xmx512m"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
