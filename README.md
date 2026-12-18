# Eventos Cloud Native

Plataforma web de venta de entradas a eventos desarrollada para la Evaluación Final Transversal (EFT) de **Desarrollo Cloud Native (CDY2204)** — Duoc UC Online.

Permite ver un catálogo de eventos (con nombre, fecha, ubicación, cupos y precio), agregar eventos nuevos, elegir cuántas entradas comprar y recibir el resumen de compra con su comprobante guardado en la nube.

## ¿Qué contiene el repositorio?

- `ms-events/` — Microservicio en Java (Spring Boot 3.2.5) que maneja los eventos, el stock y la subida/descarga de afiches.
- `ms-orders-queue/` — Microservicio en Java que procesa las compras con colas de RabbitMQ y guarda los comprobantes JSON en AWS S3.
- `ms-bff/` — Backend for Frontend; es el único servicio al que llama la página web y se encarga de coordinar los otros dos.
- `frontend/` — Interfaz web en HTML, CSS y JavaScript con inicio de sesión de Microsoft (MSAL.js 2.38.0), servida con Nginx.
- `oracle-scripts/` — Scripts SQL para Oracle (`01_schema.sql`, `02_seed_data.sql` y `03_reset.sql`).
- `openapi/` — Archivo `api-specification.yaml` para importar las rutas en AWS API Gateway.
- `postman/` — Colección y entornos (`Local` y `AWS`) para probar todos los endpoints.
- `.github/workflows/ci-cd.yml` — Pipeline de GitHub Actions que compila, crea las imágenes Docker y despliega en AWS EC2.

## Servicios y puertos

| Servicio | Puerto | Función principal |
|---|---|---|
| `frontend` | `80` (EC2) / `3000` (local) | Página web de eventos y compra de entradas. |
| `ms-bff` | `8080` | Punto de entrada único para el frontend (reenvía el token JWT). |
| `ms-events` | `8081` | Catálogo de eventos, cupos disponibles y afiches. |
| `ms-orders-queue` | `8082` | Productor/consumidor RabbitMQ, órdenes y comprobantes en S3. |
| `rabbitmq` | `5672` / `15672` | Servidor de colas y panel web de administración. |

## Base de datos

En `oracle-scripts/` están las tablas para Oracle (`EVENTOS`, `ORDENES_COMPRA` y `AUDITORIA_COLAS`) junto con 4 eventos iniciales de prueba. En local también se puede conectar a un contenedor Oracle en el puerto `1521`. Para que la instancia EC2 funcione liviana sin quedarse sin memoria RAM, en el despliegue en la nube se usa el perfil `dev` con H2 en modo de compatibilidad con Oracle.

## Servicios en la nube e identidad

- **Azure AD (Microsoft Entra ID):** autenticación con login SPA y tokens JWT v2.0 (scope `acceso-usuario`). Los endpoints protegidos devuelven `401 Unauthorized` si no se envía un token válido.
- **AWS API Gateway (`us-east-1`):** REST API desplegada en el stage `prod` que redirige hacia el BFF en EC2 (`https://py6dyab0b9.execute-api.us-east-1.amazonaws.com/prod`).
- **RabbitMQ:** exchange `ticket.exchange`, cola principal `ticket.purchase.queue` y cola de respaldo `ticket.purchase.dlq`. El consumo automático está desactivado (`RABBITMQ_AUTO_CONSUME=false`) para poder probar `produce` y `consume` por separado.
- **AWS S3 (`eft-cloudnative`):** guarda los comprobantes de cada compra confirmada en formato JSON dentro de `receipts/`.

## Endpoints principales (vía BFF)

- `GET /api/bff/health` — Verifica que el servicio esté activo.
- `GET /api/bff/events` — Lista todos los eventos.
- `POST /api/bff/events` — Crea un nuevo evento (requiere token JWT).
- `GET /api/bff/events/{id}` — Obtiene el detalle de un evento.
- `GET /api/bff/queue/status` — Consulta cuántos mensajes hay pendientes en RabbitMQ.
- `POST /api/bff/tickets/produce` — Envía una solicitud de compra a la cola (`202 Accepted`).
- `POST /api/bff/tickets/consume` — Procesa un mensaje pendiente de la cola y genera el comprobante en S3.
- `POST /api/bff/tickets/purchase` — Ejecuta el flujo completo (producir y consumir en un solo paso).
- `GET /api/bff/orders` — Lista las órdenes registradas.
- `GET /api/bff/orders/{id}/receipt` — Obtiene el comprobante JSON guardado.

## Cómo levantarlo en local

1. Copia `.env.example` a `.env` y completa las variables de Azure AD y AWS (si vas a usar S3).
2. Desde la raíz del proyecto ejecuta:

```bash
docker compose up --build
