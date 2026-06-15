# Guía para comenzar la base de datos de SoccerTeam

## 1. Objetivo

El proyecto debe administrar una liga de fútbol y permitir que un bot de Telegram consulte
equipos, partidos, posiciones, jugadores, entrenadores, goles, estadios y estadísticas.

La base de datos debe ser la fuente de verdad. Las colecciones `HashMap` de las clases Java
pueden servir temporalmente para trabajar en memoria, pero no deben representar directamente
las relaciones persistentes.

Para comenzar se recomienda usar **PostgreSQL + JDBC**. PostgreSQL facilita claves foráneas,
restricciones, vistas, consultas analíticas y el trigger obligatorio para validar la fecha de
los partidos.

## 2. Diagnóstico del paquete `project.bd.logic`

### Clases actuales

| Clase | Representa | Observaciones para la base de datos |
|---|---|---|
| `Football_Federation` | Federación que agrupa provincias, equipos y ligas | Es opcional si el sistema solo administrará una federación. |
| `Province` | Provincia de equipos y estadios | Le falta el atributo `name`. |
| `Team` | Equipo de fútbol | Le falta `name`; sus ligas participadas y ganadas no deben ser `HashMap`, sino relaciones calculables. |
| `member_team` | Miembro común de un equipo | Debe renombrarse a `TeamMember`; le faltan `number` y `yearsInTeam`, requeridos por el enunciado. |
| `Trainer` | Entrenador | Incorrectamente hereda de `SoccerPlayer`; debe heredar directamente de `TeamMember`. |
| `SoccerPlayer` | Jugador | Debe incluir partidos jugados, goles y posición, o calcular los acumulados desde eventos y alineaciones. |
| `Striker` | Estadísticas de delantero | Sus tiros a puerta deben asociarse a una temporada o partido, no ser un total permanente sin contexto. |
| `Midfielder` | Estadísticas de mediocampista | Igual: pases e intercepciones necesitan contexto temporal. |
| `Defense` | Estadísticas de defensa | Igual: entradas y bloqueos necesitan contexto temporal. |
| `GoalKeeper` | Estadísticas de portero | Igual: paradas y goles recibidos necesitan contexto temporal. |
| `League` | Competición | Actualmente contiene una sola temporada y un año. Conviene separar claramente liga y temporada. |
| `Season` | Edición temporal de una liga | Debe pertenecer a una liga y contener fechas. El ganador se puede calcular por puntos. |
| `Match` | Partido | Debe guardar equipo local y visitante, no ganador y perdedor como participantes. |
| `Gol` | Gol ocurrido en un partido | Le falta una relación explícita con el partido y datos como minuto. |
| `Kind_of_Goal` | Tipo de gol | Debe renombrarse a `GoalType`, con valores consistentes. |
| `Stadium` | Estadio | La audiencia pertenece a cada partido; no debe existir como un único total mutable del estadio. |

### Problemas importantes antes de persistir

1. **Falta la relación participación.** Los puntos, victorias y posición pertenecen a un equipo
   dentro de una temporada, no al equipo globalmente. Se necesita `season_team`.
2. **Un partido no está modelado con sus participantes.** `winnerTeam` y `losserTeam` no permiten
   representar correctamente un empate. Deben existir `home_team_id` y `away_team_id`.
3. **La validación de fecha de `Match.setDate` está invertida.** Actualmente lanza una excepción
   cuando la fecha sí está dentro de la temporada. Además puede producir `NullPointerException`
   si todavía no se asignó `season`.
4. **Las estadísticas de `Season` cuentan partidos de otros equipos.** Métodos como `getLosses`
   consideran derrota cualquier partido no ganado, aunque el equipo consultado no haya jugado.
5. **Las estadísticas de visitante no verifican al ganador o perdedor.** Solo comparan el equipo
   local del estadio y pueden contar resultados incorrectos.
6. **`Team.getWins()` fallará en ejecución.** Convierte un `Map.Entry` directamente a `League`
   y luego hace lo mismo con `Match`.
7. **Se usa `==` para comparar entidades.** Al cargar objetos desde una base de datos deben
   compararse sus identificadores o implementar correctamente `equals` y `hashCode`.
8. **Hay datos duplicados o ambiguos.** `SoccerPlayer` tiene `id_player` además del identificador
   heredado; `Stadium` tiene dos setters de audiencia; `League` mezcla liga, año y temporada.
9. **No se inicializan las colecciones.** Varios métodos pueden fallar con `NullPointerException`.
10. **Los nombres no siguen convenciones Java ni SQL.** Ejemplos: `member_team`,
    `Football_Federation`, `Kind_of_Goal`, `id_match`, `losserTeam` y `audiene`.
11. **Faltan restricciones de negocio.** Marcadores, capacidad, audiencia y estadísticas no deben
    aceptar negativos; local y visitante deben ser equipos distintos.
12. **El proyecto completo no compila actualmente.** `mvn test` falla por código incompleto del
    antiguo bot de tareas en `SoccerBot`, no por las clases de `logic`.

## 3. Modelo conceptual recomendado

La decisión principal es separar:

- **Liga:** identidad estable de la competición, por ejemplo "Liga Nacional".
- **Temporada:** edición de una liga con fecha de inicio y fin, por ejemplo "2026".
- **Participación:** equipo inscrito en una temporada y sus puntos.
- **Partido:** encuentro entre equipo local y visitante durante una temporada.
- **Gol:** evento ocurrido dentro de un partido.
- **Estadísticas:** valores de un jugador dentro de una temporada, no valores eternos.

```mermaid
erDiagram
    FOOTBALL_FEDERATION ||--o{ PROVINCE : contiene
    FOOTBALL_FEDERATION ||--o{ LEAGUE : organiza
    PROVINCE ||--o{ TEAM : representa
    PROVINCE ||--o{ STADIUM : posee
    LEAGUE ||--o{ SEASON : tiene
    SEASON ||--o{ SEASON_TEAM : inscribe
    TEAM ||--o{ SEASON_TEAM : participa
    TEAM ||--o{ TEAM_MEMBER : agrupa
    TEAM_MEMBER ||--o| TRAINER : puede_ser
    TEAM_MEMBER ||--o| PLAYER : puede_ser
    PLAYER ||--o{ PLAYER_SEASON_STATS : acumula
    SEASON ||--o{ PLAYER_SEASON_STATS : contextualiza
    SEASON ||--o{ MATCH : programa
    TEAM ||--o{ MATCH : juega_como_local
    TEAM ||--o{ MATCH : juega_como_visitante
    STADIUM ||--o{ MATCH : alberga
    MATCH ||--o{ GOAL : contiene
    PLAYER ||--o{ GOAL : marca
    PLAYER ||--o{ GOAL : asiste
```

## 4. Esquema relacional mínimo

Los identificadores pueden ser `BIGINT GENERATED ALWAYS AS IDENTITY`. Es más sencillo que
mantener identificadores `String` creados manualmente.

### Tablas principales

| Tabla | Columnas esenciales |
|---|---|
| `football_federation` | `id PK`, `name UNIQUE NOT NULL` |
| `province` | `id PK`, `federation_id FK`, `name UNIQUE NOT NULL` |
| `team` | `id PK`, `province_id FK`, `name UNIQUE NOT NULL`, `mascot`, `color` |
| `stadium` | `id PK`, `province_id FK`, `name NOT NULL`, `capacity CHECK (capacity > 0)` |
| `league` | `id PK`, `federation_id FK`, `name NOT NULL` |
| `season` | `id PK`, `league_id FK`, `name`, `start_date`, `end_date`, `CHECK (start_date <= end_date)` |
| `season_team` | `season_id FK`, `team_id FK`, `points`, clave primaria compuesta |
| `team_member` | `id PK`, `team_id FK`, `name`, `number`, `years_in_team`, `member_type` |
| `trainer` | `member_id PK/FK`, `years_experience` |
| `player` | `member_id PK/FK`, `position` |
| `player_season_stats` | `player_id FK`, `season_id FK`, estadísticas comunes y específicas |
| `match` | `id PK`, `season_id FK`, `stadium_id FK`, `home_team_id FK`, `away_team_id FK`, `match_date`, `home_goals`, `away_goals`, `audience` |
| `goal` | `id PK`, `match_id FK`, `scorer_id FK`, `assistant_id FK NULL`, `team_id FK`, `goal_type`, `minute` |

### Restricciones esenciales

- `season_team`: `PRIMARY KEY (season_id, team_id)` y `CHECK (points >= 0)`.
- `match`: `CHECK (home_team_id <> away_team_id)`.
- `match`: marcadores no negativos.
- `match`: audiencia no negativa y no superior a la capacidad del estadio.
- `goal`: el goleador debe pertenecer al equipo acreditado en el momento del partido.
- `goal`: `assistant_id` puede ser `NULL`, especialmente en autogoles.
- `goal_type`: limitar a `REGULAR`, `PENALTY` y `OWN_GOAL`.
- `player.position`: limitar a `STRIKER`, `MIDFIELDER`, `DEFENDER` y `GOALKEEPER`.

### Participación y puntos

`season_team` resuelve el problema central del modelo. Un equipo puede participar en muchas
temporadas y tener puntos distintos en cada una.

Hay dos estrategias válidas:

1. Calcular los puntos al consultar los resultados.
2. Guardar `points` y actualizarlos con un trigger o servicio transaccional.

Para una primera versión se recomienda **calcular los puntos con una vista SQL**. Así se evita
que los puntos almacenados queden desactualizados al editar un resultado.

## 5. Trigger obligatorio para la fecha del partido

Ejemplo para PostgreSQL:

```sql
CREATE OR REPLACE FUNCTION validate_match_date()
RETURNS TRIGGER AS $$
DECLARE
    season_start DATE;
    season_end DATE;
BEGIN
    SELECT start_date, end_date
      INTO season_start, season_end
      FROM season
     WHERE id = NEW.season_id;

    IF NEW.match_date < season_start OR NEW.match_date > season_end THEN
        RAISE EXCEPTION 'La fecha del partido no pertenece a la temporada';
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_validate_match_date
BEFORE INSERT OR UPDATE OF match_date, season_id ON match
FOR EACH ROW
EXECUTE FUNCTION validate_match_date();
```

También conviene conservar esta validación en Java para mostrar un error amigable, pero el
trigger garantiza la regla aunque los datos se inserten fuera de la aplicación.

## 6. Cómo producir los reportes solicitados

| Reporte | Datos y estrategia |
|---|---|
| Tabla de posiciones | Consultar partidos por temporada, sumar 3 por victoria y 1 por empate, agrupar por equipo y ordenar por puntos. |
| Partidos entre dos equipos | Filtrar `match` por ambos equipos y unir con `goal`, goleador y asistente. |
| Partidos por fecha y estadio | Filtrar `match_date`; añadir `stadium_id` solo cuando se reciba. |
| Entrenadores con más experiencia | Unir `trainer`, `team_member`, `team` y temporadas ganadas; ordenar por campeonatos ganados y experiencia. |
| Estadios con mayor audiencia | Agrupar partidos por estadio y calcular `SUM(audience) / SUM(capacity) * 100`. |
| Estado de un equipo | Agregación condicional de victorias, empates y derrotas, separando local y visitante. |
| Equipo todo estrellas | Comparar `player_season_stats` por posición dentro de una temporada. |

La cantidad de campeonatos participados y ganados por un equipo debe calcularse:

- Participados: cantidad de filas de `season_team`.
- Ganados: cantidad de temporadas donde el equipo terminó primero.

No es necesario guardar ambos totales en `team`.

## 7. Cambios recomendados en las clases Java

### Prioridad alta

1. Renombrar `member_team` a `TeamMember`.
2. Cambiar la herencia para que `Trainer extends TeamMember`.
3. Añadir `name` a `Team` y `Province`.
4. Sustituir en `Match`:
   - `winnerTeam` por `homeTeam`.
   - `losserTeam` por `awayTeam`.
   - `score1` por `homeGoals`.
   - `score2` por `awayGoals`.
5. Calcular ganador y empate a partir del marcador; no guardarlos como estado independiente.
6. Añadir `match` a `Gol`.
7. Separar `League` de `Season` como relación uno a muchos.
8. Crear una clase `SeasonTeam` o `Standing` para representar participación y puntos.

### Prioridad media

1. Renombrar campos y clases usando `camelCase` y nombres en singular.
2. Usar `List` o `Set` en el dominio en lugar de exponer `HashMap`.
3. Inicializar colecciones en constructores.
4. Validar valores negativos y campos obligatorios.
5. Implementar `equals` y `hashCode` usando identificadores estables.
6. Mover consultas y cálculos globales fuera de entidades como `Team`, hacia servicios o
   repositorios.

### Modelo Java sugerido

```text
project.bd
├── bot                 # Interacción de Telegram
├── domain              # Entidades y enums
├── repository          # Interfaces y JDBC
├── service             # Reglas de negocio y reportes
├── config              # Configuración de conexión
└── dto                 # Respuestas preparadas para el bot
```

## 8. Integración recomendada con Maven

Dependencias iniciales para PostgreSQL, migraciones y pruebas:

```xml
<dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
    <version>${postgresql.version}</version>
</dependency>
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-core</artifactId>
    <version>${flyway.version}</version>
</dependency>
<dependency>
    <groupId>org.junit.jupiter</groupId>
    <artifactId>junit-jupiter</artifactId>
    <version>${junit.version}</version>
    <scope>test</scope>
</dependency>
```

Las propiedades de versión deben definirse en el bloque `properties` de Maven después de
comprobar versiones estables y compatibles con Java 17. Según la versión elegida de Flyway,
PostgreSQL puede requerir además un módulo específico de base de datos.
La conexión nunca debe contener usuario, contraseña o token del bot directamente en el código.
Usar variables de entorno:

```text
DB_URL=jdbc:postgresql://localhost:5432/soccerteam
DB_USER=soccerteam_app
DB_PASSWORD=...
TELEGRAM_BOT_TOKEN=...
```

## 9. Orden recomendado de implementación

### Fase 1: estabilizar el dominio

- Corregir la herencia y los nombres.
- Modelar partido con local y visitante.
- Crear participación por temporada.
- Definir qué estadísticas son derivadas y cuáles se almacenan.
- Añadir pruebas unitarias para fechas, marcadores y resultados.

### Fase 2: crear la base de datos

- Instalar PostgreSQL y crear una base `soccerteam`.
- Añadir el driver JDBC y Flyway.
- Crear `V1__initial_schema.sql` con tablas, claves y restricciones.
- Crear `V2__match_date_trigger.sql`.
- Insertar un conjunto pequeño de datos de prueba.

### Fase 3: repositorios y servicios

- Crear primero repositorios para `Province`, `Team`, `League`, `Season` y `Match`.
- Usar `PreparedStatement` para todas las consultas.
- Ejecutar operaciones relacionadas dentro de transacciones.
- Crear servicios separados para registrar partidos y generar reportes.

### Fase 4: reportes

- Implementar una consulta y una prueba de integración por reporte.
- Crear vistas SQL para posiciones y estadísticas repetidas.
- Verificar empates, temporadas sin partidos y asistentes nulos.

### Fase 5: bot de Telegram

- Reemplazar el flujo antiguo del bot de tareas por comandos del dominio de fútbol.
- Hacer que el bot llame servicios, nunca SQL directamente.
- Formatear resultados en mensajes cortos y paginados.
- Mantener el token únicamente en variables de entorno.

## 10. Primer entregable concreto

Antes de conectar el bot, el proyecto debería poder demostrar este flujo:

1. Crear provincia, estadio y dos equipos.
2. Crear liga y temporada.
3. Inscribir ambos equipos en la temporada.
4. Registrar jugadores y entrenador.
5. Registrar un partido válido y sus goles.
6. Rechazar un partido fuera de las fechas de la temporada.
7. Consultar la tabla de posiciones.
8. Consultar los goles y asistentes del partido.

Cuando ese flujo funcione mediante pruebas de integración, la base del sistema estará preparada
para conectarse al bot.
