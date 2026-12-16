# ⚽ Football League · Bot de Telegram para gestionar una liga de fútbol

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)
![Maven](https://img.shields.io/badge/Maven-3.9-C71A36?logo=apachemaven)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white)
![Telegram](https://img.shields.io/badge/Telegram-Bot-26A5E4?logo=telegram&logoColor=white)

Sistema de gestión de la **Liga Nacional de Fútbol** (proyecto universitario de Bases de Datos). Toda la interacción se hace desde un **bot de Telegram**: con botones y formularios guiados se registran federaciones, provincias, estadios, ligas, temporadas, equipos, entrenadores, jugadores, partidos y goles, y se consultan los reportes que pide el enunciado. Los datos se guardan en **PostgreSQL** mediante JDBC.

## Funcionalidades

**Administración de datos (CRUD)** desde el chat, con validaciones de integridad:
- un equipo no puede jugar contra sí mismo;
- la fecha del partido debe estar dentro de su temporada (validado en Java **y** con un trigger en la base de datos);
- la audiencia no puede superar la capacidad del estadio;
- el goleador debe pertenecer al equipo indicado.

**Reportes**
| Reporte | Descripción |
|---|---|
| Tabla de posiciones | Equipos ordenados por puntos (3 victoria, 1 empate, 0 derrota) |
| Partidos por equipos | Partidos entre dos equipos, con goles y asistencias |
| Partidos por fecha | Partidos de una fecha, opcionalmente en un estadio |
| Entrenadores con más experiencia | Ordenados por campeonatos ganados |
| Estadios con mayor audiencia | Porcentaje de audiencia sobre la capacidad |
| Estado de un equipo | Ganados, empatados y perdidos (total, local y visitante) |
| Equipo todos estrellas | Mejor jugador de cada posición según sus estadísticas |

Comandos del bot: `/start` (menú principal), `/menu` (vuelve a la pantalla actual) y `/cancel` (cancela el formulario).

## Tecnologías

- **Java 21** y **Maven**
- **TelegramBots** 6.9 (long polling)
- **PostgreSQL** + JDBC (sin ORM), esquema en `src/main/resources/schema.sql`
- SLF4J para logs

## Arquitectura

```
src/main/java/project/bd/
├── Main.java          # Punto de entrada: lee variables de entorno y registra el bot
├── bot/               # SoccerBot, menús, formularios y estados de cada usuario
├── service/           # LeagueDataService: lógica y validaciones (memoria + PostgreSQL)
├── repo/              # LeagueDatabaseRepository: carga y guarda en PostgreSQL
├── database/          # Configuración, conexión y creación del esquema
├── logic/             # Modelo del dominio (Team, Match, Season, SoccerPlayer…)
└── demo/              # Datos de ejemplo
```

`SoccerBot` solo conoce la interfaz `LeagueDataService`. `PostgresLeagueDataService` delega la lógica en `InMemoryLeagueDataService` y guarda cada operación válida en una transacción.

## Puesta en marcha

### Requisitos
- JDK 21
- Maven 3.9+
- PostgreSQL 14+
- Un bot de Telegram creado con [@BotFather](https://t.me/BotFather)

### 1. Crear la base de datos
Conectado como administrador a la base `postgres`, ejecuta `create_database.sql` después de cambiar `CAMBIA_ESTA_CLAVE` por tu contraseña. Las tablas y el trigger se crean solos al arrancar la aplicación.

### 2. Configurar las variables de entorno
```bash
cp .env.example .env
# edita .env con tu token de Telegram y la contraseña de la base de datos
```
`.env` está en `.gitignore`: **nunca subas tu token ni tus contraseñas al repositorio**.

### 3. Ejecutar
```bash
./run.sh                    # carga .env, compila y arranca el bot
# o bien
mvn clean compile exec:java # con las variables ya exportadas
```
En VS Code también puedes usar la configuración **Ejecutar SoccerBot** (lee `.env`).

## Documentación

- [Enunciado y correcciones del DER](docs/ENUNCIADO.md)
- [Configuración de PostgreSQL y DBeaver](docs/CONFIGURACION_BASE_DE_DATOS.md)
- [Flujo del bot y administración de datos](docs/FLUJO_DEL_BOT.md)
- [Guía de diseño de la base de datos](docs/GUIA_BASE_DE_DATOS.md)

## Autor

Desarrollado por [DQVA05](https://github.com/DQVA05).
