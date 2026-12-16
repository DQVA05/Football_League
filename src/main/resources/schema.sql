CREATE TABLE IF NOT EXISTS football_federation (
    id              VARCHAR(80) PRIMARY KEY,
    name            VARCHAR(150) NOT NULL
);

CREATE TABLE IF NOT EXISTS province (
    id              VARCHAR(80) PRIMARY KEY,
    name            VARCHAR(150) NOT NULL,
    federation_id   VARCHAR(80) NOT NULL REFERENCES football_federation(id) ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS league (
    id              VARCHAR(80) PRIMARY KEY,
    name            VARCHAR(150) NOT NULL,
    league_year     INTEGER NOT NULL CHECK (league_year >= 0),
    federation_id   VARCHAR(80) NOT NULL REFERENCES football_federation(id) ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS team (
    id              VARCHAR(80) PRIMARY KEY,
    mascot          VARCHAR(150) NOT NULL,
    color           VARCHAR(100) NOT NULL,
    province_id     VARCHAR(80) REFERENCES province(id) ON UPDATE CASCADE ON DELETE SET NULL,
    federation_id   VARCHAR(80) NOT NULL REFERENCES football_federation(id) ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS team_league (
    team_id         VARCHAR(80) NOT NULL REFERENCES team(id) ON UPDATE CASCADE ON DELETE CASCADE,
    league_id       VARCHAR(80) NOT NULL REFERENCES league(id) ON UPDATE CASCADE ON DELETE CASCADE,
    won             BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (team_id, league_id)
);

CREATE TABLE IF NOT EXISTS season (
    id              VARCHAR(80) PRIMARY KEY,
    league_id       VARCHAR(80) NOT NULL REFERENCES league(id) ON UPDATE CASCADE ON DELETE CASCADE,
    start_date      DATE NOT NULL,
    end_date        DATE NOT NULL,
    finished        BOOLEAN NOT NULL DEFAULT FALSE,
    winner_team_id  VARCHAR(80) REFERENCES team(id) ON UPDATE CASCADE ON DELETE SET NULL,
    CHECK (end_date > start_date)
);

CREATE TABLE IF NOT EXISTS trainer (
    id                  VARCHAR(80) PRIMARY KEY,
    name                VARCHAR(150) NOT NULL,
    team_id             VARCHAR(80) NOT NULL UNIQUE REFERENCES team(id) ON UPDATE CASCADE ON DELETE CASCADE,
    trainer_number      INTEGER NOT NULL CHECK (trainer_number >= 0),
    years_experience    INTEGER NOT NULL CHECK (years_experience >= 0)
);

CREATE TABLE IF NOT EXISTS player (
    id                  VARCHAR(80) PRIMARY KEY,
    name                VARCHAR(150) NOT NULL,
    team_id             VARCHAR(80) NOT NULL REFERENCES team(id) ON UPDATE CASCADE ON DELETE CASCADE,
    shirt_number        INTEGER NOT NULL CHECK (shirt_number >= 0),
    age                 INTEGER NOT NULL CHECK (age >= 0),
    assists             INTEGER NOT NULL CHECK (assists >= 0),
    position            VARCHAR(30) NOT NULL CHECK (position IN ('Delantero', 'Mediocampista', 'Defensa', 'Portero')),
    shots_on_goal       INTEGER NOT NULL DEFAULT 0 CHECK (shots_on_goal >= 0),
    passes_completed    INTEGER NOT NULL DEFAULT 0 CHECK (passes_completed >= 0),
    interceptions       INTEGER NOT NULL DEFAULT 0 CHECK (interceptions >= 0),
    entries_count       INTEGER NOT NULL DEFAULT 0 CHECK (entries_count >= 0),
    blocks_count        INTEGER NOT NULL DEFAULT 0 CHECK (blocks_count >= 0),
    saves_count         INTEGER NOT NULL DEFAULT 0 CHECK (saves_count >= 0),
    goals_conceded      INTEGER NOT NULL DEFAULT 0 CHECK (goals_conceded >= 0)
);

CREATE TABLE IF NOT EXISTS stadium (
    id              VARCHAR(80) PRIMARY KEY,
    name            VARCHAR(150) NOT NULL,
    capacity        INTEGER NOT NULL CHECK (capacity >= 0),
    province_id     VARCHAR(80) REFERENCES province(id) ON UPDATE CASCADE ON DELETE SET NULL,
    local_team_id   VARCHAR(80) REFERENCES team(id) ON UPDATE CASCADE ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS matches (
    id                  VARCHAR(80) PRIMARY KEY,
    league_id           VARCHAR(80) NOT NULL REFERENCES league(id) ON UPDATE CASCADE ON DELETE CASCADE,
    season_id           VARCHAR(80) NOT NULL REFERENCES season(id) ON UPDATE CASCADE ON DELETE CASCADE,
    stadium_id          VARCHAR(80) NOT NULL REFERENCES stadium(id) ON UPDATE CASCADE ON DELETE CASCADE,
    visitor_team_id     VARCHAR(80) NOT NULL REFERENCES team(id) ON UPDATE CASCADE ON DELETE CASCADE,
    match_date          DATE NOT NULL,
    audience            INTEGER NOT NULL CHECK (audience >= 0)
);

CREATE TABLE IF NOT EXISTS goal (
    id                  VARCHAR(80) PRIMARY KEY,
    match_id            VARCHAR(80) NOT NULL REFERENCES matches(id) ON UPDATE CASCADE ON DELETE CASCADE,
    team_id             VARCHAR(80) REFERENCES team(id) ON UPDATE CASCADE ON DELETE SET NULL,
    player_id           VARCHAR(80) REFERENCES player(id) ON UPDATE CASCADE ON DELETE SET NULL,
    assist_player_id    VARCHAR(80) REFERENCES player(id) ON UPDATE CASCADE ON DELETE SET NULL,
    kind                VARCHAR(20) NOT NULL CHECK (kind IN ('Goal', 'Penalty', 'Own_Goal'))
);

CREATE INDEX IF NOT EXISTS idx_team_province ON team(province_id);
CREATE INDEX IF NOT EXISTS idx_season_league ON season(league_id);
CREATE INDEX IF NOT EXISTS idx_player_team ON player(team_id);
CREATE INDEX IF NOT EXISTS idx_matches_season ON matches(season_id);
CREATE INDEX IF NOT EXISTS idx_matches_date ON matches(match_date);
CREATE INDEX IF NOT EXISTS idx_goal_match ON goal(match_id);

-- Trigger exigido por el enunciado: la fecha de un partido debe estar dentro
-- del rango de fechas de la temporada a la que pertenece.
CREATE OR REPLACE FUNCTION check_match_date_in_season() RETURNS TRIGGER AS $$
DECLARE
    season_start DATE;
    season_end   DATE;
BEGIN
    SELECT start_date, end_date INTO season_start, season_end
    FROM season WHERE id = NEW.season_id;

    IF NEW.match_date < season_start OR NEW.match_date > season_end THEN
        RAISE EXCEPTION 'La fecha del partido % (%) está fuera de la temporada % (% a %)',
            NEW.id, NEW.match_date, NEW.season_id, season_start, season_end;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_match_date_in_season ON matches;

CREATE TRIGGER trg_match_date_in_season
    BEFORE INSERT OR UPDATE OF match_date, season_id ON matches
    FOR EACH ROW EXECUTE FUNCTION check_match_date_in_season();
