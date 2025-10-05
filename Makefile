# Makefile for team-project-group-p03-06
SHELL := /bin/bash
.DEFAULT_GOAL := up-open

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

.PHONY: help build start stop down logs wait open up-open

help:
	@echo "EventHub Docker Commands:"
	@echo "  make build    - Build Docker image with multi-stage build"
	@echo "  make start    - Start the database, webapp, and adminer (detached)"
	@echo "  make stop     - Stop containers (preserve them & volumes)"
	@echo "  make down     - FULL teardown: containers, network, volumes, prune dangling artifacts"
	@echo "  make logs     - Show logs from all services"
	@echo ""
	@echo "Access Points:"
	@echo "  Web App:      http://localhost:8080"
	@echo "  Adminer:      http://localhost:9000"

# Build Docker image (multi-stage build handles Maven)
build:
	@echo "Building Docker image with multi-stage build..."
	docker build -t eventhub-webapp .
	@echo "Build complete!"

# Start all services
start:
	@echo "Starting EventHub services..."
	cd $(DOCKER_DIR) && $(DC) up -d
	@echo "Services started! Visit http://localhost:8080"

# Wait for webapp and adminer to respond (simple HTTP poll)
WAIT_TIMEOUT_SECONDS ?= 120
WAIT_INTERVAL ?= 3
wait:
	@echo "Waiting for services (timeout $(WAIT_TIMEOUT_SECONDS)s)..."
	@echo " - Webapp: $(APP_URL)"
	end=$$(($(WAIT_TIMEOUT_SECONDS)/$(WAIT_INTERVAL))); i=0; \
	while [ $$i -le $$end ]; do \
	  if curl -fsS $(APP_URL) >/dev/null 2>&1; then echo "Webapp ready"; break; fi; \
	  sleep $(WAIT_INTERVAL); i=$$((i+1)); \
	done; \
	if ! curl -fsS $(APP_URL) >/dev/null 2>&1; then echo "ERROR: Webapp not ready before timeout"; exit 1; fi
	@echo " - Adminer: http://localhost:9000"
	end=$$(($(WAIT_TIMEOUT_SECONDS)/$(WAIT_INTERVAL))); i=0; \
	while [ $$i -le $$end ]; do \
	  if curl -fsS http://localhost:9000 >/dev/null 2>&1; then echo "Adminer ready"; break; fi; \
	  sleep $(WAIT_INTERVAL); i=$$((i+1)); \
	done; \
	if ! curl -fsS http://localhost:9000 >/dev/null 2>&1; then echo "WARNING: Adminer not ready yet (continuing)"; fi

# Open both URLs in browser (best-effort)
open:
	@echo "Opening browser tabs..."
	@$(OPEN_CMD) $(APP_URL) >/dev/null 2>&1 || true
	@$(OPEN_CMD) http://localhost:9000 >/dev/null 2>&1 || true

# Full sequence used by default 'make'
up-open: build start wait open

# Stop running containers without removing them
stop:
	@echo "Stopping containers (preserving) ..."
	cd $(DOCKER_DIR) && $(DC) stop || true
	@echo "Stopped. Use 'make start' to resume or 'make down' to remove."

## Full teardown: containers, network, volumes + prune
down:
	@echo "[DOWN] Full teardown (containers, network, volumes, prune) ..."
	cd $(DOCKER_DIR) && $(DC) down -v || true
	@echo "[DOWN] Pruning dangling images/containers/build cache ..."
	docker system prune -f
	@echo "[DOWN] Complete."

# Show logs
logs:
	cd $(DOCKER_DIR) && $(DC) logs -f

# (clean target removed; use 'make down')
