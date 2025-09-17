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

# Default: full flow; launches a background waiter to open the browser once the app is up
start: up wait open-when-ready run

up:
	cd $(DOCKER_DIR) && $(DC) up -d

ps:
	cd $(DOCKER_DIR) && $(DC) ps

# Wait for compose services (those with healthchecks) to be healthy
wait:
	@echo "Waiting for Docker services to become healthy (timeout 3 minutes)..."
	@cd $(DOCKER_DIR); \
	end=$$((SECONDS+180)); \
	while [ $$SECONDS -lt $$end ]; do \
	  ids="$$( $(DC) ps -q )"; \
	  [ -z "$$ids" ] && { echo "No containers yet. Retrying..."; sleep 2; continue; }; \
	  unhealthy=0; \
	  for id in $$ids; do \
	    hs="$$(docker inspect --format='{{if .State.Health}}{{.State.Health.Status}}{{else}}none{{end}}' $$id)"; \
	    [ "$$hs" = "none" ] && continue; \
	    [ "$$hs" = "healthy" ] || unhealthy=1; \
	  done; \
	  [ $$unhealthy -eq 0 ] && { echo "All services healthy."; exit 0; }; \
	  sleep 2; \
	done; \
	echo "Timed out waiting for health." >&2; exit 1

# Background helper: waits until the app answers HTTP, then opens the browser
open-when-ready:
	@{ \
	  ( \
	    echo "Waiting for app at $(APP_URL) to be ready..."; \
	    end=$$((SECONDS+120)); \
	    while [ $$SECONDS -lt $$end ]; do \
	      if curl -fsS "$(APP_URL)$(APP_READY_PATH)" >/dev/null 2>&1 || curl -fsS "$(APP_URL)/" >/dev/null 2>&1; then \
	        echo "App is ready. Opening browser..."; \
	        $(OPEN_CMD) "$(APP_URL)" >/dev/null 2>&1 || true; \
	        exit 0; \
	      fi; \
	      sleep 2; \
	    done; \
	    echo "App did not become ready in time (but server may still start)."; \
	    exit 0; \
	  ) & \
	}

run:
	$(MVN) -q -DskipTests spring-boot:run

open:
	@$(OPEN_CMD) "$(APP_URL)" || true
	@echo "If the browser didn't open, visit: $(APP_URL)"

logs:
	cd $(DOCKER_DIR) && $(DC) logs -f

stop:
	cd $(DOCKER_DIR) && $(DC) stop

down:
	cd $(DOCKER_DIR) && $(DC) down -v

clean:
	@echo "Cleaning build artifacts..."
	@rm -rf target
	@echo "Done."
