-- Ejecuta estas sentencias conectado a la base "postgres" con un usuario administrador.
-- En DBeaver puedes ejecutarlas una por una.

CREATE USER soccer_bot WITH PASSWORD 'CAMBIA_ESTA_CLAVE';
CREATE DATABASE soccer_league OWNER soccer_bot ENCODING 'UTF8';

-- Después abre una conexión nueva a soccer_league usando el usuario soccer_bot.
-- Las tablas se crean automáticamente cuando se inicia la aplicación Java.
