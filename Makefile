# Makefile for team-project-group-p03-06
SHELL := /bin/bash
.DEFAULT_GOAL := start

DOCKER_DIR := docker
DC := docker compose
MVN := $(shell if [ -x ./mvnw ]; then echo ./mvnw; else echo mvn; fi)

APP_URL := http://localhost:8080
# If you have an actuator health endpoint, set to /actuator/health; else leave "/"
APP_READY_PATH := /

# Detect an "open URL" command (Linux/Mac/Windows PowerShell)
OPEN_CMD := $(shell \
	if command -v xdg-open >/dev/null 2>&1; then echo xdg-open; \
	elif command -v open >/dev/null 2>&1; then echo open; \
	elif command -v powershell.exe >/dev/null 2>&1; then echo 'powershell.exe Start-Process'; \
	else echo 'echo'; fi)

.PHONY: help start up ps wait run open open-when-ready logs stop down clean

help:
	@echo "Targets:"
	@echo "  make start     - Up DB -> wait for health -> run app (opens browser when ready)"
	@echo "  make up        - Start DB (docker compose up -d)"
	@echo "  make ps        - Show docker compose status"
	@echo "  make wait      - Wait until all services with healthchecks are healthy"
	@echo "  make run       - Run Spring Boot (foreground)"
	@echo "  make open      - Open $(APP_URL) now"
	@echo "  make logs      - Tail DB logs"
	@echo "  make stop      - Stop DB containers (no volume delete)"
	@echo "  make down      - Stop and remove DB + volumes"
	@echo "  make clean     - Remove build artifacts"

# Simple Makefile for EventHub Docker setup
SHELL := /bin/bash

DOCKER_DIR := docker
DC := docker compose

.PHONY: help build start stop logs clean

help:
	@echo "EventHub Docker Commands:"
	@echo "  make build    - Build the Spring Boot app and Docker image"
	@echo "  make start    - Start the database, webapp, and adminer"
	@echo "  make stop     - Stop all services"
	@echo "  make logs     - Show logs from all services"
	@echo "  make clean    - Stop services and remove everything"
	@echo ""
	@echo "Access Points:"
	@echo "  Web App:      http://localhost:8080"
	@echo "  Adminer:      http://localhost:9000"

# Build the Spring Boot app first, then build Docker image
build:
	@echo "Building Spring Boot application..."
	./mvnw clean package -DskipTests
	@echo "Building Docker image..."
	docker build -t eventhub-webapp .
	@echo "Build complete!"

# Start all services
start:
	@echo "Starting EventHub services..."
	cd $(DOCKER_DIR) && $(DC) up -d
	@echo "Services started! Visit http://localhost:8080"

# Stop all services
stop:
	@echo "Stopping services..."
	cd $(DOCKER_DIR) && $(DC) down
	@echo "Services stopped!"

# Show logs
logs:
	cd $(DOCKER_DIR) && $(DC) logs -f

# Clean everything
clean:
	@echo "Cleaning up..."
	cd $(DOCKER_DIR) && $(DC) down -v
	docker system prune -f
	@echo "Cleanup complete!"
