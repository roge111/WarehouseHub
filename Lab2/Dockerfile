# ---------- build stage: collect every microservice jar ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY . .
RUN mvn -q -B -DskipTests package

# ---------- runtime stage: one image, jar selected by service command ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/eureka-server/target/eureka-server-0.0.1-SNAPSHOT.jar   /app/jars/eureka-server.jar
COPY --from=build /app/config-server/target/config-server-0.0.1-SNAPSHOT.jar   /app/jars/config-server.jar
COPY --from=build /app/gateway/target/gateway-0.0.1-SNAPSHOT.jar               /app/jars/gateway.jar
COPY --from=build /app/user-service/target/user-service-0.0.1-SNAPSHOT.jar     /app/jars/user-service.jar
COPY --from=build /app/product-service/target/product-service-0.0.1-SNAPSHOT.jar /app/jars/product-service.jar
COPY --from=build /app/inventory-service/target/inventory-service-0.0.1-SNAPSHOT.jar /app/jars/inventory-service.jar
COPY --from=build /app/order-service/target/order-service-0.0.1-SNAPSHOT.jar   /app/jars/order-service.jar
COPY --from=build /app/shipment-service/target/shipment-service-0.0.1-SNAPSHOT.jar /app/jars/shipment-service.jar
ENTRYPOINT ["java", "-jar", "/app/jars/gateway.jar"]
