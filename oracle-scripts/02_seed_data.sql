-- ============================================================
-- CDY2204 - Plataforma de Venta de Entradas a Eventos
-- Script 02: Datos iniciales de prueba (Seed Data)
-- ============================================================

INSERT INTO EVENTOS (NOMBRE, DESCRIPCION, FECHA_EVENTO, UBICACION, PRECIO, ENTRADAS_DISPONIBLES, ACTIVO)
VALUES (
    'Cloud Native Summit Chile 2027',
    'Conferencia anual de arquitectura de microservicios, Kubernetes, Spring Boot y AWS.',
    TO_TIMESTAMP('2027-03-18 09:00:00', 'YYYY-MM-DD HH24:MI:SS'),
    'Centro de Eventos CasaPiedra, Santiago',
    45000.00,
    250,
    1
);

INSERT INTO EVENTOS (NOMBRE, DESCRIPCION, FECHA_EVENTO, UBICACION, PRECIO, ENTRADAS_DISPONIBLES, ACTIVO)
VALUES (
    'Festival Indie Valparaiso',
    'Jornada musical al aire libre con bandas nacionales y food trucks locales.',
    TO_TIMESTAMP('2027-04-05 16:00:00', 'YYYY-MM-DD HH24:MI:SS'),
    'Parque Cultural de Valparaiso',
    25000.00,
    500,
    1
);

INSERT INTO EVENTOS (NOMBRE, DESCRIPCION, FECHA_EVENTO, UBICACION, PRECIO, ENTRADAS_DISPONIBLES, ACTIVO)
VALUES (
    'Workshop Intensivo de RabbitMQ y Kafka',
    'Taller practico de mensajeria asincrona, colas de trabajo y patrones event-driven en Java.',
    TO_TIMESTAMP('2027-04-22 10:00:00', 'YYYY-MM-DD HH24:MI:SS'),
    'Auditorio Duoc UC Antonio Varas',
    18000.00,
    80,
    1
);

INSERT INTO EVENTOS (NOMBRE, DESCRIPCION, FECHA_EVENTO, UBICACION, PRECIO, ENTRADAS_DISPONIBLES, ACTIVO)
VALUES (
    'Noche de Stand-Up Tecnologico',
    'Comedia en vivo enfocada en la vida diaria de desarrolladores y equipos DevOps.',
    TO_TIMESTAMP('2027-05-10 20:30:00', 'YYYY-MM-DD HH24:MI:SS'),
    'Teatro Nescafe de las Artes',
    15000.00,
    180,
    1
);

COMMIT;
