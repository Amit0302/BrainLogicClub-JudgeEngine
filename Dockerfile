# Dockerfile for the BLC Judge Engine

# 1. Start from a base image that has Java 17 and is based on Debian.
FROM openjdk:17-jdk-bullseye

# 2. Switch to the 'root' user to install software.
USER root

# 3. Update the package list and install all the required software.
RUN apt-get update && apt-get install -y \
    build-essential \
    python3 \
    erlang \
    rabbitmq-server \
    && rm -rf /var/lib/apt/lists/*

# 4. Set the working directory inside the container.
WORKDIR /app

# 5. Copy your JAR file into the container.
#    (Replace 'JudgingEngine-0.0.1-SNAPSHOT.jar' with your actual JAR file name)
COPY target/judging-engine-1.0.jar app.jar

# ✅ --- THIS IS THE NEW PART --- ✅
# 6. Copy the new entrypoint script into the container.
COPY entrypoint.sh .

# 7. Make the script executable.
RUN chmod +x ./entrypoint.sh

# 8. This is the new, recommended way to run the command.
#    It now uses the "exec form" to call our script.
CMD ["./entrypoint.sh"]