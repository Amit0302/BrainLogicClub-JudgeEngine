# Dockerfile for the BLC Judge Engine

FROM openjdk:17-jdk-bullseye

USER root

RUN apt-get update && apt-get install -y \
    build-essential \
    python3 \
    erlang \
    rabbitmq-server \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY target/judging-engine-1.0.jar app.jar

COPY entrypoint.sh .

RUN chmod +x ./entrypoint.sh

CMD ["./entrypoint.sh"]