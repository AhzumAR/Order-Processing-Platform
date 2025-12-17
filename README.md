# Event-Driven Order Processing Platform

This project is a hands-on learning platform for building an event-driven backend using:

- Java 21
- Spring Boot
- Apache Kafka
- Apache Cassandra
- Docker Compose
- Spring Boot Actuator + Prometheus + Grafana + Loki

The core flow models how orders move through a small distributed system:

1. An HTTP request creates an order.
2. The service stores initial order state.
3. An OrderCreated event is published to Kafka.
4. A consumer processes the event and checks inventory in Cassandra.
5. Inventory and reservation state are updated.
6. Order status is moved to reserved or rejected.

## Current Project Status

The project has completed the foundational build phases and now runs end to end locally.

### What Was Built So Far

- A running Spring Boot order service with health endpoint
- Order create/read APIs
- Kafka event publishing and consuming
- Cassandra-backed inventory and reservation flow
- Order lifecycle status updates (created, reserved, rejected variants)
- Observability:
  - Actuator endpoints
  - Custom metrics via Micrometer
  - Prometheus scraping
  - Grafana and Loki stack in Docker Compose

## What I Learned

This project helped solidify practical architecture and backend engineering concepts:

- How request-driven APIs and event-driven messaging can be combined in one flow
- How Kafka decouples order intake from downstream processing
- How to model inventory reservation with Cassandra tables and conditional updates
- Why order status transitions are critical for system correctness and debugging
- How logs and metrics reveal behavior without stepping through code
- How local platform tooling (Docker Compose + observability tools) improves development feedback loops

## What Is Still Planned

### Phase 7: Containerization (Local)

- Finalize which components run as containers
- Document all required environment variables and config values
- Refine Docker Compose service relationships and startup order

### Phase 8: CI Basics with GitHub Actions

- Define the minimum build and test pipeline
- Add workflow triggers for pushes and pull requests
- Plan future checks (integration tests, linting, quality gates)

### Phase 9: Lightweight Frontend Demo

- Build a minimal UI to create orders and view status
- Connect UI calls to backend endpoints
- Show the end-to-end path from user action to inventory/status update

### Phase 10: Reflection and Next Iterations

- Capture phase-by-phase learnings
- Redraw architecture from current understanding
- Identify advanced topics to explore next

## Project Structure

- order-service: Spring Boot application
- docker-compose.yml: local platform services (Kafka, Cassandra, Prometheus, Grafana, Loki, Promtail)
- promtail-config.yml: log shipping config
- logs: local application logs for observability pipeline

## Setup and Run

### Prerequisites

- Docker + Docker Compose
- Java 21
- Bash shell

Maven wrapper is included in order-service, so no global Maven install is required.

### 1) Start Infrastructure

From the repository root:

	docker compose up -d

This starts:

- Kafka on port 9092
- Cassandra on port 9042
- Prometheus on port 9090
- Grafana on port 3000
- Loki on port 3100
- Promtail for log collection

### 2) Seed Cassandra Inventory Data

From repository root:

	cd order-service
	chmod +x reset-seed-cassandra.sh
	./reset-seed-cassandra.sh

The script truncates and reseeds inventory and reservation tables in keyspace order_processing.

### 3) Run the Order Service

From order-service directory:

	./mvnw spring-boot:run

The service runs on port 8080 by default.

### 4) Verify Health and APIs

Health check:

	curl http://localhost:8080/health/

Create an order:

	curl -X POST http://localhost:8080/orders \
	  -H "Content-Type: application/json" \
	  -d '{"productId":"P-RED-SHOE","quantity":2}'

Get order by ID:

	curl http://localhost:8080/orders/<ORDER_ID>

List in-memory orders currently held by the service:

	curl http://localhost:8080/orders

### 5) Observability Endpoints

Actuator endpoints from order service:

- http://localhost:8080/actuator/health
- http://localhost:8080/actuator/metrics
- http://localhost:8080/actuator/prometheus

Platform UIs:

- Prometheus: http://localhost:9090
- Grafana: http://localhost:3000

## Notes

- Kafka and Cassandra hosts are configured as localhost in application properties.
- Application logs are written to logs/order-service.log and are scraped by Promtail.
- Current implementation includes both persistent order storage and a temporary in-memory map while migration is in progress.

## Next Milestone Suggestion

Focus on Phase 7 next by containerizing the order service itself and wiring configuration through environment variables so the entire flow runs from one docker compose up command.
