#!/bin/bash
set -e

echo "Starting PostgreSQL..."
docker-compose up -d

echo "Waiting for PostgreSQL to be ready..."
sleep 5

echo "Starting application..."
./mvnw spring-boot:run
