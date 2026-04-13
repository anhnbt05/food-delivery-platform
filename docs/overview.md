# System Architecture Design Document (SADD)
# Food Delivery Microservices Platform

> Tài liệu thiết kế hoàn chỉnh, chia thành các phần chi tiết bên dưới.

## Mục lục

| # | Phần | File | Nội dung |
|---|------|------|----------|
| 1 | Tổng quan & Kiến trúc | [01-architecture.md](file:///home/baonq/.gemini/antigravity/brain/589ea909-f9b1-4be9-88cd-7936cbd8a80a/docs/01-architecture.md) | High-level architecture, C4 diagrams, principles |
| 2 | Domain & Microservices | [02-services.md](file:///home/baonq/.gemini/antigravity/brain/589ea909-f9b1-4be9-88cd-7936cbd8a80a/docs/02-services.md) | DDD Bounded Contexts, đặc tả từng service, DB schema, API |
| 3 | Event-Driven & Saga | [03-events-saga.md](file:///home/baonq/.gemini/antigravity/brain/589ea909-f9b1-4be9-88cd-7936cbd8a80a/docs/03-events-saga.md) | Kafka topics, Saga pattern, Sequence diagrams, Error handling |
| 4 | DevOps & Infrastructure | [04-devops.md](file:///home/baonq/.gemini/antigravity/brain/589ea909-f9b1-4be9-88cd-7936cbd8a80a/docs/04-devops.md) | K8s, CI/CD, GitOps, Observability, Security |
| 5 | Repo Structure & Standards | [05-repo-standards.md](file:///home/baonq/.gemini/antigravity/brain/589ea909-f9b1-4be9-88cd-7936cbd8a80a/docs/05-repo-standards.md) | Monorepo layout, coding conventions, Git workflow |

## Tóm tắt Quyết định Kiến trúc (ADR Summary)

| Quyết định | Lựa chọn | Lý do |
|------------|----------|-------|
| Architecture Style | Event-Driven Microservices | Loose coupling, independent scaling |
| API Gateway | Kong Ingress Controller | K8s-native, plugin ecosystem, không cần tự code |
| Message Broker | Apache Kafka | High throughput, event log persistence, industry standard |
| Inter-service Sync | gRPC (Protobuf) | Type-safe, hiệu năng cao hơn REST 10x |
| DB Strategy | Polyglot Persistence (Database-per-Service) | Autonomy, right tool for right job |
| Source Code | Polyglot Monorepo (Makefile + Docker) | Team nhỏ (3 người), shared protos, dễ CI/CD |
| Container Orchestration | Kubernetes | Production-grade, self-healing, auto-scaling |
| CD Strategy | GitOps (ArgoCD) | Git = single source of truth, audit trail |
| Observability | Prometheus + Grafana + Loki + OpenTelemetry + Jaeger | Full-stack monitoring (Metrics, Logs, Traces) |
| Distributed Transactions | Choreography-based Saga + Transactional Outbox | Eventual consistency, no single point of failure |

## Tech Stack Overview

| Layer | Technology | Owner |
|-------|-----------|-------|
| Order Service | Java (Spring Boot) + PostgreSQL | SWE 1 |
| Restaurant Service | Java (Spring Boot) + MongoDB | SWE 2 |
| User/Identity Service | Java (Spring Boot) + PostgreSQL | SWE 1/2 |
| Payment Service | Java (Spring Boot) + PostgreSQL | SWE 1/2 |
| Dispatch Service | Go + Redis (Geospatial) | DevOps/SWE (Bạn) |
| Notification Service | Node.js + Socket.io/SSE | DevOps/SWE (Bạn) |
| API Gateway | Kong (K8s Ingress Controller) | DevOps (Bạn) |
| Message Broker | Apache Kafka | DevOps (Bạn) |
| CI/CD | GitHub Actions + ArgoCD | DevOps (Bạn) |
| Monitoring | Prometheus + Grafana + Loki + Jaeger | DevOps (Bạn) |
| Local Dev | Kind/Minikube + Skaffold | DevOps (Bạn) |

> [!IMPORTANT]
> Hãy đọc từng phần chi tiết theo thứ tự từ 01 đến 05 để có cái nhìn toàn diện.
