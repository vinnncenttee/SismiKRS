FROM eclipse-temurin:17-jdk-alpine
WORKDIR /app
COPY . .
RUN javac SistemKrsWeb.java
CMD ["java", "SistemKrsWeb"]
