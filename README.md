# ⚽ Football League — Telegram Bot

![Java](https://img.shields.io/badge/Java-21-orange)
![Telegram](https://img.shields.io/badge/Telegram%20Bots-6.9-26A5E4)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-JDBC-4169E1)
![Maven](https://img.shields.io/badge/Build-Maven-C71A36)

**SoccerBot** is a Telegram bot to manage and query a football (soccer) league. From a chat with inline-keyboard menus you can register federations, provinces, stadiums, leagues, seasons, teams, coaches, players, matches and goals, and then get league reports. All data is stored in **PostgreSQL**.

University project for the *Databases* course.

## Features

### Data management (CRUD)

Create, search, update and delete records for:

| Federation | Province | Stadium | League | Season |
| --- | --- | --- | --- | --- |
| **Team** | **Coach** | **Player** | **Match** | **Goal** |

- Guided forms with field validation and paginated selection lists
- Confirmation before deleting
- Every valid operation runs inside a database transaction
- A PostgreSQL trigger (`trg_match_date_in_season`) rejects any match whose date falls outside its season, as the assignment requires

### Reports

- League standings table
- Matches by team and by date
- Best coaches
- Stadium attendance
- Team status
- Season "dream team"

## Tech stack

- **Java 21**
- **TelegramBots** 6.9 (Long Polling)
- **PostgreSQL** with plain JDBC (`postgresql` driver 42.7)
- **Maven** (`exec-maven-plugin` to run)
- SLF4J Simple for logging

## Architecture

```text
src/main/java/project/bd
├── Main.java          # Entry point: reads env vars, starts the bot
├── bot/               # SoccerBot, menus, forms, callbacks, user state
├── logic/             # Domain model (League, Season, Team, Player, Match, Goal…)
├── service/           # LeagueDataService (PostgreSQL and in-memory implementations)
├── repo/              # LeagueDatabaseRepository: loads and saves entities with JDBC
├── database/          # DatabaseConfig, ConnectionFactory, DatabaseInitializer
└── demo/              # Demo data factory
src/main/resources/schema.sql   # Tables and trigger, created automatically on startup
```

## Getting started

### 1. Requirements

- Java 21
- Maven 3.9+
- PostgreSQL
- A Telegram bot token from [@BotFather](https://t.me/BotFather)

### 2. Create the database

Run [`create_database.sql`](create_database.sql) as an admin user (replace `CAMBIA_ESTA_CLAVE` with your own password). The tables are created automatically from `schema.sql` when the bot starts.

### 3. Configure environment variables

```bash
cp .env.example .env
```

Edit `.env` with your values:

| Variable | Description |
| --- | --- |
| `TELEGRAM_BOT_USERNAME` | Bot username, without `@` |
| `TELEGRAM_BOT_TOKEN` | Token from BotFather |
| `DB_URL` | e.g. `jdbc:postgresql://localhost:5432/soccer_league` |
| `DB_USER` | Database user |
| `DB_PASSWORD` | Database password |

`.env` is ignored by Git, so your secrets never get committed.

### 4. Run

```bash
./run.sh
```

or, with the variables already exported:

```bash
mvn clean compile exec:java
```

In VS Code you can also use the **Ejecutar SoccerBot** launch configuration, which loads `.env` automatically.

## Documentation

- [Database setup with PostgreSQL and DBeaver](README_DATABASE.md)
- [Database guide](docs/GUIA_BASE_DE_DATOS.md)
- [CRUD flow of the bot](src/main/CRUD_FLOW.md)

## Author

Developed by [DQVA05](https://github.com/DQVA05).
