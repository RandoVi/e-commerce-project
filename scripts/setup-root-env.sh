#!/bin/bash
# setup-root-env.sh
# Copies root .env variables to all required locations for local/dev/docker
# Usage: source this script or run it before starting dev or docker

set -e

ROOT_ENV="$(dirname "$0")/../.env"
FRONTEND_ENV="$(dirname "$0")/../frontend/.env.local"
BACKEND_ENV="$(dirname "$0")/../backend/.env.local"

if [ ! -f "$ROOT_ENV" ]; then
  echo "Root .env file not found at $ROOT_ENV"
  exit 1
fi

# Parse and copy relevant variables to frontend/.env.local
# (Preserve existing comments and non-overlapping vars)
copy_var() {
  VAR="$1"
  VAL=$(grep -E "^$VAR=" "$ROOT_ENV" | head -n1)
  if [ -n "$VAL" ]; then
    if grep -q "^$VAR=" "$2"; then
      sed -i "s|^$VAR=.*|$VAL|" "$2"
    else
      echo "$VAL" >> "$2"
    fi
  fi
}

# Ensure frontend/.env.local exists
[ -f "$FRONTEND_ENV" ] || touch "$FRONTEND_ENV"

# Copy frontend public env vars (universal names)
copy_var RECAPTCHA_V3_SITE_KEY "$FRONTEND_ENV"
copy_var RECAPTCHA_V2_SITE_KEY "$FRONTEND_ENV"
copy_var BACKEND_URL "$FRONTEND_ENV"
copy_var GOOGLE_CLIENT_ID "$FRONTEND_ENV"
copy_var STRIPE_PUBLISHABLE_KEY "$FRONTEND_ENV"

# Ensure backend/.env.local exists for backend (for Spring, etc.)
[ -f "$BACKEND_ENV" ] || touch "$BACKEND_ENV"

# Copy backend env vars
copy_var DB_PASSWORD "$BACKEND_ENV"
copy_var RABBITMQ_USER "$BACKEND_ENV"
copy_var RABBITMQ_PASS "$BACKEND_ENV"
copy_var TOKEN_SECRET "$BACKEND_ENV"
copy_var ENCRYPTION_SECRET "$BACKEND_ENV"
copy_var STRIPE_SECRET_KEY "$BACKEND_ENV"
copy_var STRIPE_PUBLISHABLE_KEY "$BACKEND_ENV"
copy_var STRIPE_WEBHOOK_SECRET "$BACKEND_ENV"
copy_var GOOGLE_CLIENT_ID "$BACKEND_ENV"
copy_var GOOGLE_CLIENT_SECRET "$BACKEND_ENV"
copy_var APP_BASE_URL "$BACKEND_ENV"

# Print summary
echo "Root environment variables delivered to frontend/.env.local and backend/.env.local."
