-- ============================================================
-- CDY2204 - Plataforma de Venta de Entradas a Eventos
-- Script 03: Limpieza / Reset del Esquema Oracle
-- ============================================================

DROP TABLE AUDITORIA_COLAS CASCADE CONSTRAINTS PURGE;
DROP TABLE ORDENES_COMPRA CASCADE CONSTRAINTS PURGE;
DROP TABLE EVENTOS CASCADE CONSTRAINTS PURGE;

COMMIT;
