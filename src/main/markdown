
# Proyecto: Base de datos con Java + Maven y Bot de Telegram

Tengo la siguiente problemática tengo que hacer un proyecto de base de datos donde utilizo java+maven y la api de telegram para bot. Desarrollo de la lógica
<Proyecto: Sistema de Gestión de la Liga de Fútbol
El Instituto Nacional de Deporte, Educación Física y Recreación (INDER) necesita un sistema
que le permita controlar todos los datos asociados a la Liga Nacional de Fútbol para que se
realice de manera más eficiente. En la Liga compiten varios equipos, de los cuales se conoce: el
nombre, la provincia que representan, la cantidad de campeonatos en los que ha participado, la
cantidad de campeonatos ganados, la mascota y el color.
Cada equipo está compuesto por un grupo de futbolistas, de los que se conoce el nombre, número
y cantidad de años en el equipo. Los futbolistas se dividen en dos categorías: los entrenadores y
los jugadores, que son los que juegan los partidos. De los entrenadores se conoce la cantidad de
años de experiencia y de los jugadores se conoce la posición principal en la puede jugar, la
cantidad de partidos jugados, la cantidad de goles marcados, asistencias, y el promedio de goles
por partido.
Dependiendo de la posición en la que juegue el jugador, se almacenar estadísticas específicas.
o Para los delanteros, podrías querer almacenar tiros a puerta.
o Para los mediocampistas pases completados e intercepciones.
o Para los defensas entradas y bloqueos.
o Para los porteros paradas, goles encajados.
Para cada partido de la Liga, se debe registrar los equipos participantes (equipo visitante y
equipo local), la fecha, el estadio y el resultado. Al final de cada partido, el equipo ganador suma
3 puntos, el equipo que empata suma 1 punto, y el equipo que pierde no suma puntos. Al final
de la Liga, gana el equipo que más puntos haya acumulado.
Además, el sistema a desarrollar deberá ser capaz de generar los siguientes reportes:
Tabla de posiciones de la liga: se mostrará el listado de los equipos participantes en la Liga
ordenados de acuerdo a la cantidad de puntos obtenidos. El reporte deberá incluir el nombre y la
cantidad de puntos de cada equipo.
Partidos por equipos: se mostrará, dado dos equipos, la información de los partidos que
involucran a esos equipos (goles y asistentes por cada equipo).
Partidos jugados por fecha: se mostrará, dada una fecha y un estadio, la información del
partido realizado que cumpla con esos parámetros. Si el estadio no se pasa como parámetro, se
mostrará la información correspondiente a todos los partidos realizados en esa fecha.
Entrenadores con más experiencia: El reporte deberá incluir el nombre, el número y los años
de experiencia del entrenador y equipo al que pertenece, y estar ordenado descendentemente por
la cantidad de campeonatos ganados por los mismos.
Estadios con mayor audiencia: se mostrará el listado de los estadios ordenados a partir de su
porcentaje de audiencia, es decir, la audiencia total que ha tenido el estadio / la audiencia total
que pudo haber tenido * 100.
Estado de un equipo: se mostrará, dado un equipo, la cantidad de juegos que ganó, empató y
perdió (la cantidad total, la cantidad como visitante y la cantidad como local).
Equipo todo estrellas: se mostrará el listado de jugadores (cada uno perteneciente a una
posición distinta) que conformarán el equipo todos estrellas de la Liga. Cada jugador se
seleccionará por las mejores estadísticas con respecto a los otros jugadores de esa posición. El
reporte deberá incluir la posición, el nombre del jugador, el nombre del equipo al que pertenece y
las estadísticas que lo hicieron ser seleccionado para el equipo.
Debe existir un trigger que verifique cuando se vaya a registrar la fecha de un partido, que la
misma esté comprendida en el rango de fechas establecido por la temporada de la Liga.>
<Errores: Señalamientos del DER y de partes de mi programa:

* El diagrama entregado no es un Diagrama entidad relación

* Si se trata liga como entidad: le falta la clave primaria propia

*De cada Temporada se necesita saber la fecha de inicio y fin. Cómo se trata esto si temporada está como atributo de Liga?

Analizar el atributo puntos en la entidad Equipo porque los puntos pertenecen a la participación de un equipo en una liga específica. Un mismo equipo puede competir en múltiples ligas o temporadas con puntajes distintos.
No hay forma de calcular la tabla de posiciones con este modelo porque los puntos están en EQUIPO como dato estático.

Provincia se podría manejar como entidad y no como atributo

Faltan atributos en EQUIPO: campeonatos_participados, campeonatos_ganados, mascota, color, provincia.

Si no hay entidad GOL, cómo se puede saber quién marcó cada gol para listar goles y asistentes por cada equipo? El atributo goles_marcados en la entidad Jugador almacena el total acumulado de goles del jugador, pero no permite saber en qué partido específico se marcó cada gol ni quién asistió, esta información se pide en el Reporte 2. Además, resultado como string en PARTIDO es ambiguo. Lo que se necesita es goles_local y goles_visitante. Cómo se gestiona?

Siendo estadio un atributo de partido y no una entidad cómo se puede calcular el reporte: Estadios con mayor audiencia. Cómo se guarda la capacidad? Además, falta el atributo audiencia, que es necesario para ese reporte.
El enunciado dice que tanto entrenadores como jugadores son futbolistas del equipo, con atributos comunes (nombre, numero, años_en_equipo). En el diagrama JUGADOR y ENTRENADOR son entidades completamente separadas sin tabla padre.

Hay que tener en cuenta que se puedan cumplir todos los reportes con el diseño que se realiza.

>

```# Proyecto: Base de datos con Java + Maven y Bot de Telegram


