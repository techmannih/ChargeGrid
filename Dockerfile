FROM node:22-bookworm-slim AS ui
WORKDIR /ui
COPY web/package*.json ./
RUN npm ci --no-audit --no-fund
COPY web/ ./
RUN npm run build

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
COPY --from=ui /ui/dist ./web/dist
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/chargegrid-*.jar app.jar
ENV SERVER_ADDRESS=0.0.0.0 DEMO_PUBLIC=true SPRING_DATASOURCE_URL=jdbc:h2:mem:demo
EXPOSE 80
CMD ["sh","-c","exec java -XX:TieredStopAtLevel=1 -Xmx384m -jar app.jar --server.port=${PORT:-80}"]
