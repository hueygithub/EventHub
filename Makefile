SHELL := /bin/bash
.DEFAULT_GOAL := up-open

# Updated DOCKER_DIR to point to the root directory
DOCKER_DIR := .
DC := docker compose

# Define the command to open URLs on macOS
OPEN_CMD=open

# Define the application URL
APP_URL=http://localhost:8080

.PHONY: help build start stop down logs wait open up-open pull

help:
	@echo "EventHub Docker Commands:"
	@echo "  make build    - Build Docker image with multi-stage build"
	@echo "  make start    - Start the database, webapp, and adminer (detached)"
	@echo "  make stop     - Stop containers (preserve them & volumes)"
	@echo "  make down     - FULL teardown: containers, network, volumes, prune dangling artifacts"
	@echo "  make logs     - Show logs from all services"
	@echo "  make pull     - Pull the latest images for all services"
	@echo "  make wait     - Wait for services to become ready"
	@echo "  make open     - Open browser tabs for the web app and Adminer"
	@echo "  make up-open  - Build, start, wait, and open browser tabs"

	@echo ""
	@echo "Access Points:"
	@echo "  Web App:      http://localhost:8080"
	@echo "  Adminer:      http://localhost:9000"

# Build the Docker image using the multi-stage build
build:
	@echo "Building Docker image (multi-stage)..."
	cd $(DOCKER_DIR) && $(DC) build
	@echo "Build complete."

# Start services: db, webapp, adminer (detached)
start:
	cd $(DOCKER_DIR) && $(DC) up -d
	@echo "Services started! Visit http://localhost:8080"

# Pull the latest images for all services
pull:
	@echo "[PULL] Pulling latest images for all services..."
	cd $(DOCKER_DIR) && $(DC) pull
	@echo "[PULL] Done."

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
up-open: build pull start wait open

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