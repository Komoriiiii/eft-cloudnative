# Plataforma de Venta de Entradas — Eventos Cloud Native (CDY2204 EFT S9)

Sistema de microservicios Spring Boot 3 / Java 17 para gestión de eventos y venta de entradas, con mensajería asíncrona en RabbitMQ (Docker), almacenamiento Cloud (AWS S3), autenticación IDaaS (Microsoft Entra ID / Azure AD con Spring Security OAuth2 Resource Server), scripts Oracle Database, especificación OpenAPI para API Manager, frontend con MSAL.js y pipeline CI/CD en GitHub Actions.

## Arquitectura del repositorio

```text
eventos-cloud-native/
├── ms-events/            # Puerto 8081: CRUD eventos, reserva stock, afiches en AWS S3
├── ms-orders-queue/      # Puerto 8082: Productor y consumidor RabbitMQ, órdenes, comprobantes S3
├── ms-bff/               # Puerto 8080: Backend for Frontend (orquesta eventos y colas)
├── frontend/             # Puerto 3000: Interfaz web Nginx + MSAL.js (Azure AD)
├── oracle-scripts/       # DDL (01_schema.sql), seed (02_seed_data.sql), reset (03_reset.sql)
├── openapi/              # Especificación OpenAPI 3.0.3 para API Manager (AWS / Azure)
├── postman/              # Colección y environments (Local Docker y AWS)
├── .github/workflows/    # Pipeline CI/CD en GitHub Actions (ci-cd.yml)
├── docker-compose.yml    # Entorno local de desarrollo con RabbitMQ
├── docker-compose.prod.yml # Stack para despliegue en AWS EC2
└── .env.example          # Plantilla de variables de entorno
```

## Ejecución rápida en local (Docker)

1. Copia `.env.example` a `.env` (los valores por defecto levantan en perfil `dev` con H2 en memoria y almacenamiento local simulado para probar sin credenciales AWS/Azure):
   ```bash
   cp .env.example .env
   ```
2. Levanta todos los servicios y RabbitMQ:
   ```bash
   docker compose up --build
   ```
3. Accesos:
   - **Frontend Web**: `http://localhost:3000`
   - **BFF (API principal)**: `http://localhost:8080/api/bff/health`
   - **ms-events**: `http://localhost:8081/api/v1/events`
   - **ms-orders-queue**: `http://localhost:8082/api/v1/queue/status`
   - **RabbitMQ Management UI**: `http://localhost:15672` (`guest` / `guest`)

## Cambio a producción / nube AWS

- **Base de datos Oracle**: ejecuta `oracle-scripts/01_schema.sql` y `02_seed_data.sql`, luego configura `SPRING_PROFILES_ACTIVE=prod`, `ORACLE_JDBC_URL`, `ORACLE_USERNAME` y `ORACLE_PASSWORD`.
- **Identity as a Service (Azure AD)**: configura `SECURITY_ENABLED=true`, `AZURE_TENANT_ID`, `AZURE_CLIENT_ID`, `AZURE_ISSUER_URI`, `AZURE_JWK_SET_URI` en `.env` y activa `AZURE_AD.enabled = true` en `frontend/config.js`.
- **Almacenamiento Cloud (AWS S3)**: cambia `STORAGE_MODE=s3` y completa `AWS_REGION`, `AWS_S3_BUCKET`, `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY` (y `AWS_SESSION_TOKEN` si usas AWS Academy).
- **URLs de APIs en AWS**: actualiza `BFF_BASE_URL` en `frontend/config.js`, `EVENTS_SERVICE_URL` / `ORDERS_SERVICE_URL` en `.env`, e importa `openapi/api-specification.yaml` en AWS API Gateway.
- **GitHub Actions**: el workflow `.github/workflows/ci-cd.yml` compila los 3 microservicios Java, construye/publica las 4 imágenes Docker en GHCR y despliega en AWS EC2 al habilitar la variable de repositorio `ENABLE_AWS_DEPLOY=true` junto con los secrets `AWS_EC2_HOST`, `AWS_EC2_USER` y `AWS_EC2_SSH_KEY`.

## Pruebas con Postman

Importa `postman/CloudNative_Eventos.postman_collection.json` y el environment `CloudNative_Local.postman_environment.json` (o `CloudNative_AWS.postman_environment.json` al desplegar). Por defecto `RABBITMQ_AUTO_CONSUME=false` para demostrar paso a paso:
1. `POST /api/bff/tickets/produce` → encola el mensaje (visible en RabbitMQ UI).
2. `GET /api/bff/queue/status` → verifica `pendingMessages >= 1`.
3. `POST /api/bff/tickets/consume` → consume el mensaje, descuenta stock, guarda la orden, sube el comprobante JSON a Cloud Storage y devuelve el resumen completo.
