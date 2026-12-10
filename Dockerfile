FROM eclipse-temurin:21-jdk-jammy AS build
WORKDIR /app
COPY src/ src/
COPY lib/ lib/
RUN mkdir build && javac --release 21 -cp "lib/*" -d build src/*.java

FROM eclipse-temurin:21-jre-jammy
RUN apt-get update && apt-get install -y --no-install-recommends poppler-utils tesseract-ocr tesseract-ocr-eng && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /app/build build/
COPY --from=build /app/lib lib/
COPY web/ web/
RUN mkdir data && chown 10001:10001 data
USER 10001:10001
EXPOSE 8080
CMD ["sh", "-c", "exec java -cp 'build:lib/*' App \"${PORT:-8080}\""]
