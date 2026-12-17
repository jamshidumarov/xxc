# syntax=docker/dockerfile:1.7

FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /src
COPY pom.xml ./
# Kutubxonalar alohida qatlamda: kod o'zgarganda qayta yuklanmaydi.
RUN mvn -q -B dependency:go-offline
COPY src src
# Testlar CI'da alohida bosqichda o'tadi.
RUN mvn -q -B package -Dmaven.test.skip=true \
    && cp target/xxc-back-*.jar app.jar \
    && java -Djarmode=tools -jar app.jar extract --layers --destination layers

FROM eclipse-temurin:21-jre-alpine
# /data ga Docker volume ulanadi: bo'sh volume egasini shu papkadan oladi
RUN addgroup -S -g 10001 app && adduser -S -u 10001 -G app -h /app app \
    && install -d -o app -g app /data
WORKDIR /app
COPY --from=build /src/layers/dependencies/ ./
COPY --from=build /src/layers/spring-boot-loader/ ./
COPY --from=build /src/layers/snapshot-dependencies/ ./
COPY --from=build /src/layers/application/ ./
USER app

# 4 GB serverda qalam-ai bilan yonma-yon turadi. Limit docker-compose.yml da: 640 MB.
ENV TZ=Asia/Tashkent \
    MEDIA_DIR=/data \
    JAVA_OPTS="-Xms64m -Xmx320m -XX:+UseSerialGC -Djava.awt.headless=true -XX:+ExitOnOutOfMemoryError"

EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=5s --start-period=90s --retries=3 \
    CMD wget -q -O /dev/null http://127.0.0.1:8080/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
