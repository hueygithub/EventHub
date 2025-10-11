# Makefile
SHELL := /bin/bash
.DEFAULT_GOAL := make

DOCKER_DIR := docker
DC := docker compose
MVN := $(shell if [ -x ./mvnw ]; then echo ./mvnw; else echo mvn; fi)

# Services (as named in docker/docker-compose.yml)
DB_SVC := mysqldb
ADMINER_SVC := adminer
DEV_SVC := webapp-dev
PROD_SVC := webapp-prod

# URLs
APP_URL_DEV := http://localhost:8081
APP_URL_PROD := http://localhost:8082
ADMINER_URL := http://localhost:9000
# If you have an actuator health endpoint, set e.g. "/actuator/health"
APP_READY_PATH := /

# Open command (Linux/Mac/Windows PowerShell)
OPEN_CMD := $(shell \
	if command -v xdg-open >/dev/null 2>&1; then echo xdg-open; \
	elif command -v open >/dev/null 2>&1; then echo open; \
	elif command -v powershell.exe >/dev/null 2>&1; then echo 'powershell.exe Start-Process'; \
	else echo 'echo'; fi)

# Wait config
WAIT_TIMEOUT_SECONDS ?= 120
WAIT_INTERVAL ?= 3

.PHONY: help build ensure-db wait-url wait-dev wait-prod wait-adminer \
        start-dev start-prod start-all open-dev open-prod open-adminer \
        up-open stop down logs run-local run-docker

help:
	@echo "Targets:"
	@echo "  make (up-open)  - Build image, start DB+Adminer+DEV+PROD, health-check, open URLs"
	@echo "  make start-dev  - Build image, start DB+Adminer+DEV,   health-check, open URLs"
	@echo "  make start-prod - Build image, start DB+Adminer+PROD,  health-check, open URLs"
	@echo "  make stop       - Stop containers"
	@echo "  make down       - Teardown (incl. volumes) + prune"
	@echo "  make logs       - Tail logs"
	@echo "URLs:"
	@echo "  DEV:  $(APP_URL_DEV)"
	@echo "  PROD: $(APP_URL_PROD)"
	@echo "  Adminer: $(ADMINER_URL)"

# Build the app image (Dockerfile at repo root)
build:
	@echo "[BUILD] Building Docker image..."
	docker build -t eventhub-webapp .
	@echo "[BUILD] Done."

# Ensure DB exists and is healthy (creates volume + runs initdb if first time)
ensure-db:
	@echo "[DB] Bringing up DB..."
	cd $(DOCKER_DIR) && $(DC) up -d $(DB_SVC)
	$(MAKE) wait-adminer-db-only

# Internal: wait for a URL to become HTTP 200/OK-ish
# Usage: $(MAKE) wait-url URL=http://localhost:8081/path NAME="DEV app"
wait-url:
	@url="$(URL)"; name="$(NAME)"; \
	echo "[WAIT] $$name @ $$url (timeout $(WAIT_TIMEOUT_SECONDS)s)"; \
	end=$$(($(WAIT_TIMEOUT_SECONDS)/$(WAIT_INTERVAL))); i=0; ok=0; \
	while [ $$i -le $$end ]; do \
	  if curl -fsS "$$url" >/dev/null 2>&1; then ok=1; break; fi; \
	  sleep $(WAIT_INTERVAL); i=$$((i+1)); \
	done; \
	if [ $$ok -eq 1 ]; then echo "[OK] $$name ready"; exit 0; \
	else echo "[WARN] $$name not ready before timeout"; exit 1; fi

# Waiters for specific services
wait-dev:
	@$(MAKE) --no-print-directory wait-url URL="$(APP_URL_DEV)$(APP_READY_PATH)" NAME="DEV app"

wait-prod:
	@$(MAKE) --no-print-directory wait-url URL="$(APP_URL_PROD)$(APP_READY_PATH)" NAME="PROD app"

wait-adminer:
	@$(MAKE) --no-print-directory wait-url URL="$(ADMINER_URL)" NAME="Adminer"

# When we only launched DB (no Adminer yet), poll DB port via mysqladmin
wait-adminer-db-only:
	@echo "[WAIT] DB ping (127.0.0.1:3307)"
	end=$$(($(WAIT_TIMEOUT_SECONDS)/$(WAIT_INTERVAL))); i=0; ok=0; \
	while [ $$i -le $$end ]; do \
	  if mysqladmin ping -h 127.0.0.1 -P 3307 -u root -proot >/dev/null 2>&1; then ok=1; break; fi; \
	  sleep $(WAIT_INTERVAL); i=$$((i+1)); \
	done; \
	if [ $$ok -eq 1 ]; then echo "[OK] DB ready"; exit 0; \
	else echo "[WARN] DB not ready before timeout"; exit 1; fi

# Openers
open-dev:
	@$(OPEN_CMD) "$(APP_URL_DEV)" >/dev/null 2>&1 || true

open-prod:
	@$(OPEN_CMD) "$(APP_URL_PROD)" >/dev/null 2>&1 || true

open-adminer:
	@$(OPEN_CMD) "$(ADMINER_URL)" >/dev/null 2>&1 || true

# === Public targets ===

# Start DEV stack (DB+Adminer+DEV → health → open) — no docker build needed
start-dev: ensure-db
	@echo "[UP] Starting DEV stack..."
	cd $(DOCKER_DIR) && $(DC) up -d $(ADMINER_SVC) $(DEV_SVC)
	-$(MAKE) wait-adminer
	$(MAKE) wait-dev
	$(MAKE) open-dev
	$(MAKE) open-adminer
	@echo "[UP] DEV ready at $(APP_URL_DEV)"

# Start PROD stack (build → DB+Adminer+PROD → health → open)
start-prod: build ensure-db
	@echo "[UP] Starting PROD stack..."
	cd $(DOCKER_DIR) && $(DC) up -d $(ADMINER_SVC) $(PROD_SVC)
	-$(MAKE) wait-adminer
	$(MAKE) wait-prod
	$(MAKE) open-prod
	$(MAKE) open-adminer
	@echo "[UP] PROD ready at $(APP_URL_PROD)"

# Default: build prod image, start DEV+PROD+Adminer, wait, open
make: build ensure-db
	@echo "[UP] Starting DEV + PROD + Adminer..."
	cd $(DOCKER_DIR) && $(DC) up -d $(ADMINER_SVC) $(DEV_SVC) $(PROD_SVC)
	-$(MAKE) wait-adminer
	-$(MAKE) wait-dev
	-$(MAKE) wait-prod
	$(MAKE) open-dev
	$(MAKE) open-prod
	$(MAKE) open-adminer
	@echo "[UP] DEV:  $(APP_URL_DEV)"
	@echo "[UP] PROD: $(APP_URL_PROD)"
	@echo "[UP] Adminer: $(ADMINER_URL)"

# Default: start both and open
up-open: start-all

stop:
	cd $(DOCKER_DIR) && $(DC) stop || true

down:
	cd $(DOCKER_DIR) && $(DC) down -v --remove-orphans || true
	docker system prune -f || true

logs:
	cd $(DOCKER_DIR) && $(DC) logs -f

# Optional: run app locally with dev profile, DB via compose
run-local:
	@lsof -ti :8081 | xargs kill -9 >/dev/null 2>&1 || true
	$(MAKE) ensure-db
	$(MAKE) wait-adminer-db-only
	$(MAKE) open-adminer
	$(OPEN_CMD) "$(APP_URL_DEV)" >/dev/null 2>&1 || true
	$(MVN) spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=dev"

# Optional: full docker path
run-docker:
	$(MAKE) up-open
