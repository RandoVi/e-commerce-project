#!/bin/bash
# Idempotent local dev environment setup for dot-com-retail
# Ensures all Docker and mkcert requirements are met for any OS

set -euo pipefail

# Color codes
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

log_info() { echo -e "${BLUE}[INFO]${NC} $1"; }
log_success() { echo -e "${GREEN}[SUCCESS]${NC} $1"; }
log_warning() { echo -e "${YELLOW}[WARNING]${NC} $1"; }
log_error() { echo -e "${RED}[ERROR]${NC} $1"; }

NON_INTERACTIVE=false
while [[ "$#" -gt 0 ]]; do
    case "$1" in
        -y|--yes) NON_INTERACTIVE=true; shift ;;
        -h|--help) echo "Usage: $0 [-y|--yes]"; exit 0 ;;
        *) shift ;;
    esac
done

SCRIPT_DIR=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
OS="$(uname | tr '[:upper:]' '[:lower:]')"

# Docker check
if ! command -v docker &> /dev/null; then
    log_error "Docker is not installed or not in PATH."
    echo "  Install Docker: https://docs.docker.com/get-docker/"
    exit 1
fi

prefer_docker_compose=""
if docker compose version &> /dev/null; then
    prefer_docker_compose="docker compose"
elif command -v docker-compose &> /dev/null; then
    prefer_docker_compose="docker-compose"
else
    log_error "Neither 'docker compose' (plugin) nor 'docker-compose' found in PATH."
    echo "  Install or enable Docker Compose: https://docs.docker.com/compose/install/"
    exit 1
fi

log_success "Docker available via: $prefer_docker_compose"

# Propagate root .env to frontend/backend
ROOT_ENV="$SCRIPT_DIR/../.env"
ENV_EXAMPLE="$SCRIPT_DIR/../.env.example"
if [ ! -f "$ROOT_ENV" ]; then
    if [ -f "$ENV_EXAMPLE" ]; then
        log_info ".env not found — creating from .env.example"
        cp "$ENV_EXAMPLE" "$ROOT_ENV"
        log_success "Created .env from .env.example at project root. Edit it to add real secrets if needed."
    else
        log_warning ".env and .env.example not found — cannot propagate env values"
    fi
fi
if [ -f "$SCRIPT_DIR/setup-root-env.sh" ]; then
    if ! bash "$SCRIPT_DIR/setup-root-env.sh"; then
        log_warning "Failed to propagate root .env (ensure .env exists and contains required keys)."
    fi
else
    log_warning "setup-root-env.sh not found; skipping env propagation"
fi

# mkcert check and install (idempotent)
MKCERT_PRESENT=true
if ! command -v mkcert &> /dev/null; then
    MKCERT_PRESENT=false
    log_warning "mkcert not found — attempting to install mkcert."
    if [[ "$OS" == *darwin* ]]; then
        if command -v brew &> /dev/null; then
            brew install mkcert nss || true
        fi
    elif [[ "$OS" == *linux* ]]; then
        if command -v apt-get &> /dev/null; then
            sudo apt-get update && sudo apt-get install -y libnss3-tools mkcert || true
        elif command -v yum &> /dev/null; then
            sudo yum install -y nss-tools mkcert || true
        elif command -v brew &> /dev/null; then
            brew install mkcert || true
        else
            log_warning "Please install mkcert manually: https://github.com/FiloSottile/mkcert/releases"
        fi
    elif [[ "$OS" == *mingw* || "$OS" == *msys* || "$OS" == *cygwin* ]]; then
        if command -v choco &> /dev/null; then
            choco install mkcert -y || true
        elif command -v scoop &> /dev/null; then
            scoop install mkcert || true
        else
            log_warning "Please install mkcert manually: https://github.com/FiloSottile/mkcert/releases"
        fi
    fi
    if ! command -v mkcert &> /dev/null; then
        log_error "mkcert installation failed or not found. HTTPS will not be host-trusted."
        if [ "$NON_INTERACTIVE" = true ]; then
            proceed_without_mkcert="y"
        else
            read -p "Proceed without mkcert (HTTPS will be self-signed/untrusted)? [y/N]: " proceed_without_mkcert
        fi
        if [[ ! "$proceed_without_mkcert" =~ ^([yY][eE][sS]|[yY])$ ]]; then
            echo "Please install mkcert and re-run this script to enable host-trusted HTTPS."
            exit 1
        fi
    else
        MKCERT_PRESENT=true
    fi
fi

if [ "$MKCERT_PRESENT" = true ]; then
    log_success "mkcert found: $(mkcert --version 2>/dev/null || echo 'unknown')"
    log_info "Preparing HTTPS certificates using scripts/setup-https.sh"
    if ! bash "$SCRIPT_DIR/setup-https.sh"; then
        log_warning "HTTPS setup script failed. On Windows/Git Bash you may need to run 'mkcert -install' from an elevated PowerShell to add the CA to the Windows trust store."
        if [ "$NON_INTERACTIVE" = true ]; then
            exit 1
        else
            read -p "Continue without successful HTTPS setup? [y/N]: " cont_no_https
            if [[ ! "$cont_no_https" =~ ^([yY][eE][sS]|[yY])$ ]]; then
                exit 1
            fi
        fi
    else
        log_success "HTTPS preparation complete (certs generated and CA installation attempted)."
    fi
else
    log_info "Skipping HTTPS preparation (mkcert not present)."
fi

# Verify essential env keys exist in root .env before starting services
check_env_keys() {
    REQUIRED_KEYS=(
        "SPRING_DATASOURCE_URL"
        "SPRING_DATASOURCE_USERNAME"
        "SPRING_DATASOURCE_PASSWORD"
        "TOKEN_SECRET"
        "ENCRYPTION_SECRET"
        # OAuth
        "NEXT_PUBLIC_GOOGLE_CLIENT_ID"
        "GOOGLE_CLIENT_ID"
        "GOOGLE_CLIENT_SECRET"
        "NEXT_PUBLIC_GOOGLE_REDIRECT_URI"
        # reCaptcha
        "NEXT_PUBLIC_RECAPTCHA_V3_SITE_KEY"
        "RECAPTCHA_V3_SECRET"
        "NEXT_PUBLIC_RECAPTCHA_V2_SITE_KEY"
        "RECAPTCHA_V2_SECRET"
    )
    MISSING=()
    for k in "${REQUIRED_KEYS[@]}"; do
        if ! grep -qE "^${k}=" "$ROOT_ENV" 2>/dev/null; then
            MISSING+=("$k")
        fi
    done
    if [ ${#MISSING[@]} -gt 0 ]; then
        log_error "Missing required environment variables in $ROOT_ENV: ${MISSING[*]}"
        echo "  Please add them to $ROOT_ENV (or edit $ENV_EXAMPLE and re-run)."
        return 1
    fi
    return 0
}

log_info "Setup complete! After setting up OAuth and reCaptcha V3 API Keys in .env (in root), run the following command to start the project:"
echo "  ${prefer_docker_compose} up -d"
echo "  # or for full logs:"
echo "  ${prefer_docker_compose} up"
echo ""
log_info "Useful commands:"
echo "  • View logs: ${prefer_docker_compose} logs -f"
echo "  • Stop services: ${prefer_docker_compose} down"
echo ""
exit 0
