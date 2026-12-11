#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
ENV_FILE="$ROOT_DIR/.env"

if [[ -f "$ENV_FILE" ]]; then
  set -a
  # shellcheck disable=SC1090
  source "$ENV_FILE"
  set +a
else
  echo "Aviso: no se encontró $ENV_FILE; usando variables de entorno actuales." >&2
fi

if [[ -n "${CLOUDFLARE_API_TOKEN:-}" ]]; then
  unset CLOUDFLARE_EMAIL CLOUDFLARE_API_KEY
fi

export TF_VAR_custom_domain="${TF_VAR_custom_domain:-api.upegui.xyz}"

if [[ -n "${CLOUDFLARE_ZONE_ID:-}" ]]; then
  export TF_VAR_cloudflare_zone_id="${TF_VAR_cloudflare_zone_id:-$CLOUDFLARE_ZONE_ID}"
fi

if [[ -n "${REPO_URL:-}" ]]; then
  export TF_VAR_repo_url="${TF_VAR_repo_url:-$REPO_URL}"
fi

if [[ $# -eq 0 ]]; then
  echo "Uso: $0 <subcomando terraform> [args...]"
  echo "Ejemplo: $0 init && $0 plan"
  exit 1
fi

exec terraform -chdir="$SCRIPT_DIR" "$@"
