#!/bin/sh

# Start the RabbitMQ server in the background
service rabbitmq-server start

# Start the main Java application in the foreground
# This becomes the main process of the container
exec java -jar app.jar