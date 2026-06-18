# Flujo de entrada y administración de datos

El bot tiene ahora dos áreas en el menú principal:

1. **Consultar reportes**: conserva el flujo anterior de liga → temporada → reporte.
2. **Administrar datos**: permite agregar, buscar, modificar y eliminar registros.

## Datos administrables

- Federación
- Provincias
- Estadios
- Ligas
- Temporadas
- Equipos
- Entrenadores
- Jugadores
- Partidos
- Goles

`Gol` se administra por separado porque contiene el goleador, el asistente y el tipo de gol. Al agregar, modificar o eliminar un gol, el resultado del partido y la tabla de posiciones se recalculan automáticamente.

## Uso de botones y texto

Los botones se emplean para:

- seleccionar la entidad y la operación CRUD;
- seleccionar registros existentes;
- relacionar provincia, liga, temporada, equipo, estadio, partido y jugador;
- seleccionar posición del jugador y tipo de gol;
- confirmar eliminaciones.

El texto se usa solamente para valores libres:

- identificadores;
- nombres y colores;
- fechas;
- capacidades, audiencia y estadísticas numéricas.

Comandos disponibles:

- `/start`: reinicia la navegación y muestra el menú principal;
- `/menu`: recupera la pantalla correspondiente al estado actual;
- `/cancel`: cancela el formulario o vuelve al menú anterior.

## Orden recomendado para cargar datos

1. Federación, si la actual fue eliminada.
2. Provincias.
3. Ligas.
4. Temporadas.
5. Equipos.
6. Entrenadores y jugadores.
7. Estadios con su equipo local.
8. Partidos.
9. Goles de cada partido.

## Separación para la futura base de datos

`SoccerBot` depende de la interfaz `LeagueDataService`.

La implementación actual es `InMemoryLeagueDataService`, que trabaja con los `HashMap` del modelo. Para conectar PostgreSQL se podrá crear una implementación JDBC de `LeagueDataService` y pasarla al segundo constructor de `SoccerBot`, sin reconstruir la navegación ni los formularios.

## Integridad de reportes

El servicio recalcula la tabla desde cero después de cambios en partidos o goles. También evita modificaciones que dejarían relaciones inválidas, por ejemplo:

- un visitante igual al equipo local;
- un partido fuera de las fechas de su temporada;
- una audiencia superior a la capacidad del estadio;
- un goleador que no pertenece al equipo indicado;
- cambiar equipos de un partido mientras existan goles incompatibles;
- mover de equipo a un jugador que aparece en goles registrados.
