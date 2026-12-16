# SoccerBot + PostgreSQL + DBeaver + VS Code

## 1. Qué se agregó

El bot conserva `SoccerBot`, los formularios, botones, validaciones y reportes. La fuente de datos ahora se conecta mediante:

- `DatabaseConfig`: lee `DB_URL`, `DB_USER` y `DB_PASSWORD`.
- `ConnectionFactory`: abre conexiones JDBC.
- `DatabaseInitializer`: ejecuta `src/main/resources/schema.sql`.
- `LeagueDatabaseRepository`: carga y guarda las entidades.
- `PostgresLeagueDataService`: conecta PostgreSQL con `SoccerBot`.

Las operaciones válidas del bot se guardan dentro de una transacción. Al reiniciar el programa, los datos se cargan nuevamente desde PostgreSQL.

## 2. Crear la base de datos en DBeaver

1. Conéctate al servidor PostgreSQL usando la base `postgres` y un usuario administrador.
2. Abre un editor SQL.
3. Abre `create_database.sql` (en la raíz del repositorio).
4. Cambia `CAMBIA_ESTA_CLAVE` por una contraseña real.
5. Ejecuta primero `CREATE USER` y después `CREATE DATABASE`.
6. Crea en DBeaver una conexión nueva:
   - Host: `localhost`
   - Puerto: `5432`
   - Database: `soccer_league`
   - Usuario: `soccer_bot`
   - Contraseña: la que configuraste

No necesitas crear manualmente las tablas: el programa ejecuta `schema.sql` al arrancar.

## 3. Configurar VS Code

Desde la carpeta que contiene `pom.xml`:

```bash
cp .env.example .env
```

Abre `.env` y reemplaza los valores de ejemplo por los tuyos. El archivo está ignorado por Git para evitar publicar el token y la contraseña.

La configuración `.vscode/launch.json` permite abrir `Main.java` y ejecutar **Ejecutar SoccerBot** desde la sección **Run and Debug** de VS Code.

También puedes definir las variables directamente en la terminal:

```bash
export TELEGRAM_BOT_USERNAME="TU_USERNAME_SIN_ARROBA"
export TELEGRAM_BOT_TOKEN="TU_TOKEN"
export DB_URL="jdbc:postgresql://localhost:5432/soccer_league"
export DB_USER="soccer_bot"
export DB_PASSWORD="TU_CONTRASEÑA"
```

## 4. Compilar y ejecutar

Opción Maven:

```bash
mvn clean compile
mvn exec:java
```

Opción mediante el script incluido:

```bash
./run.sh
```

El `mainClass` ya está configurado en `pom.xml`, por lo que no necesitas escribirlo en el comando.

## 5. Ver los datos en DBeaver

Después de agregar información desde Telegram:

1. Expande `soccer_league` → `Schemas` → `public` → `Tables`.
2. Haz clic derecho en una tabla, por ejemplo `team`.
3. Selecciona **View Data → All Rows**.
4. Pulsa **Refresh** para ver los cambios recientes.

Consulta general útil:

```sql
SELECT * FROM football_federation;
SELECT * FROM province;
SELECT * FROM league;
SELECT * FROM team;
SELECT * FROM season;
SELECT * FROM stadium;
SELECT * FROM trainer;
SELECT * FROM player;
SELECT * FROM matches;
SELECT * FROM goal;
```

## 6. Orden recomendado de entrada desde Telegram

1. Federación.
2. Provincias.
3. Ligas.
4. Temporadas.
5. Equipos.
6. Entrenadores y jugadores.
7. Estadios.
8. Partidos.
9. Goles.

Los resultados, la tabla de posiciones y los demás reportes se reconstruyen con los datos cargados desde PostgreSQL.

## 7. Uso correcto de DBeaver mientras el bot está activo

En esta primera integración, el bot carga la base al iniciar y guarda una fotografía transaccional después de cada operación CRUD. Usa DBeaver principalmente para consultar y verificar los datos. Si haces cambios manuales con SQL, detén el bot, realiza los cambios y vuelve a iniciarlo; de lo contrario, una operación posterior desde Telegram podría reemplazar esos cambios manuales.
