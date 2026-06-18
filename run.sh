#!/usr/bin/env bash
set -euo pipefail

if [[ ! -f .env ]]; then
    echo "Falta el archivo .env. Copia .env.example y completa sus valores." >&2
    exit 1
fi

set -a
# shellcheck disable=SC1091
source .env
set +a

mvn clean compile exec:java
