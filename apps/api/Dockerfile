# Imagem da API para o Render. Dois estágios (como um Dockerfile de Node com
# "npm ci && npm run build" num estágio e só o dist/ no final):
#   1) build: JDK + Maven Wrapper geram o .jar
#   2) runtime: só a JRE e o .jar, rodando com usuário sem privilégios

FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
# Dependências primeiro: enquanto o pom.xml não muda, esta camada fica em cache.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src/ src/
# Os testes rodam no CI (GitHub Actions), com banco; aqui só empacotamos.
RUN ./mvnw -B -q package -DskipTests && cp target/*.jar app.jar

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S spring && adduser -S -G spring -u 1001 spring
COPY --from=build /app/app.jar app.jar
USER spring
# Plano gratuito do Render = 512 MB e pouca CPU: a JVM usa até 75% da memória,
# com GC simples (menos memória e threads) e pilhas menores. TieredStopAtLevel=1
# usa só o compilador rápido (C1): a subida fica mais curta, que é o que importa
# num servidor que dorme e acorda o tempo todo.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
