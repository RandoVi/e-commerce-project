#!/bin/bash

################################################################################
# Universal HTTPS mkcert Setup Script
#
# Sets up locally-trusted HTTPS certificates with mkcert for development
# Works across all OSes (macOS, Linux, Windows WSL) and browsers
# (Chrome, Firefox, Safari, Edge)
#
# Usage: ./setup-https.sh
#        ./setup-https.sh --export-ca        (export CA for Windows access)
#
################################################################################

set -e

# Color codes
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

log_info() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

log_success() {
    echo -e "${GREEN}[SUCCESS]${NC} $1"
}

log_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

log_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

################################################################################
# Detect OS
################################################################################

detect_os() {
    if [[ "$OSTYPE" == "darwin"* ]]; then
        echo "macos"
    elif [[ "$OSTYPE" == "linux-gnu"* ]]; then
        # Check if running in WSL
        if grep -qi microsoft /proc/version 2>/dev/null; then
            echo "wsl"
        else
            echo "linux"
        fi
    elif [[ "$OSTYPE" == "msys" || "$OSTYPE" == "cygwin" ]]; then
        echo "windows"
    else
        echo "unknown"
    fi
}

OS=$(detect_os)

log_info "Detected OS: $OS"

################################################################################
# Check if mkcert is installed
################################################################################

if ! command -v mkcert &> /dev/null; then
    log_error "mkcert is not installed!"
    echo ""
    echo "Installation instructions:"
    echo "  macOS:   brew install mkcert"
    echo "  Linux:   brew install mkcert (linuxbrew) OR apt-get install mkcert"
    echo "  Windows: choco install mkcert"
    echo ""
    echo "Get installers: https://github.com/FiloSottile/mkcert"
    exit 1
fi

log_success "mkcert found: $(mkcert --version)"

################################################################################
# Check if CA exists in shared repo location
################################################################################

SHARED_CA_DIR="certs"
SHARED_CA_FILE="$SHARED_CA_DIR/mkcert-ca.pem"

if [ -f "$SHARED_CA_FILE" ]; then
    log_info "Found shared team CA in repo: $SHARED_CA_FILE"
    CA_FILE="$SHARED_CA_FILE"
    IS_SHARED_CA=true
else
    IS_SHARED_CA=false
    log_info "Using local mkcert CA (not shared)"
fi

################################################################################
# Setup paths
################################################################################

CERT_DIR="nginx/ssl"
CERT_FILE="$CERT_DIR/mkcert.crt"
KEY_FILE="$CERT_DIR/mkcert.key"

mkdir -p "$CERT_DIR"
log_info "Using certificate directory: $CERT_DIR"

################################################################################
# Get CA root
################################################################################

CA_DIR=$(mkcert -CAROOT)
if [ -z "$CA_FILE" ]; then
    CA_FILE="$CA_DIR/rootCA.pem"
fi

log_info "mkcert CA root: $CA_DIR"

################################################################################
# Install CA to system and generate certificates
################################################################################

log_info "Installing local Certificate Authority..."
mkcert -install
log_success "Local CA installed"

################################################################################
# Generate certificates
################################################################################

log_info "Generating certificates for localhost..."
mkcert -cert-file "$CERT_FILE" \
       -key-file "$KEY_FILE" \
       localhost \
       127.0.0.1 \
       "*.localhost" \
       "localhost.localdomain"

log_success "Certificates generated"
chmod 644 "$CERT_FILE"
chmod 600 "$KEY_FILE"

################################################################################
# OS-specific CA installation
################################################################################

case "$OS" in
    macos)
        log_info "macOS: CA already installed in Keychain via mkcert -install"
        ;;
    
    linux)
        log_info "Installing CA to system certificate store..."
        
        if command -v update-ca-certificates &> /dev/null; then
            # Ubuntu/Debian
            sudo mkdir -p /usr/local/share/ca-certificates
            sudo cp "$CA_FILE" /usr/local/share/ca-certificates/mkcert-ca.crt
            sudo chmod 644 /usr/local/share/ca-certificates/mkcert-ca.crt
            sudo update-ca-certificates --fresh 2>/dev/null || true
            
            # Also add to the system bundle directly
            sudo bash -c "cat '$CA_FILE' >> /etc/ssl/certs/ca-certificates.crt 2>/dev/null" || true
            log_success "CA installed to system certificate store (Ubuntu/Debian)"
        elif command -v update-ca-trust &> /dev/null; then
            # RHEL/CentOS/Fedora
            sudo cp "$CA_FILE" /etc/pki/ca-trust/source/anchors/mkcert-ca.crt
            sudo update-ca-trust
            log_success "CA installed to system certificate store (RHEL/Fedora)"
        else
            log_warning "Could not auto-install CA. Manual installation may be needed."
        fi
        ;;
    
    wsl)
        log_info "WSL detected: Installing CA to Linux system store..."
        
        if command -v update-ca-certificates &> /dev/null; then
            sudo mkdir -p /usr/local/share/ca-certificates
            sudo cp "$CA_FILE" /usr/local/share/ca-certificates/mkcert-ca.crt
            sudo chmod 644 /usr/local/share/ca-certificates/mkcert-ca.crt
            sudo update-ca-certificates --fresh 2>/dev/null || true
            sudo bash -c "cat '$CA_FILE' >> /etc/ssl/certs/ca-certificates.crt 2>/dev/null" || true
            log_success "CA installed to WSL certificate store"
        fi
        
        log_warning "WSL: You also need to import CA into Windows for browser support"
        log_info "See: Browser Setup Instructions below"
        ;;
esac

################################################################################
# Firefox-specific setup (if available)
################################################################################

if command -v certutil &> /dev/null; then
    log_info "Setting up Firefox..."
    
    case "$OS" in
        macos)
            FIREFOX_PROFILES="$HOME/Library/Application Support/Firefox/Profiles"
            ;;
        linux|wsl)
            FIREFOX_PROFILES="$HOME/.mozilla/firefox"
            ;;
        windows)
            FIREFOX_PROFILES="$APPDATA/Mozilla/Firefox/Profiles"
            ;;
    esac
    
    if [ -d "$FIREFOX_PROFILES" ]; then
        # Find first profile with a sql: database
        for profile_dir in "$FIREFOX_PROFILES"/*; do
            if [ -d "$profile_dir" ] && [ -f "$profile_dir/prefs.js" ]; then
                log_info "Importing CA into Firefox profile..."
                
                # Close Firefox if running
                pkill -9 firefox 2>/dev/null || true
                sleep 1
                
                if certutil -d "sql:$profile_dir" \
                           -A \
                           -t "CT,," \
                           -n "mkcert development CA" \
                           -i "$CA_FILE" 2>/dev/null; then
                    log_success "CA imported into Firefox"
                    break
                fi
            fi
        done
    fi
else
    log_warning "certutil not found. Firefox CA import skipped."
    log_info "To install certutil:"
    echo "  Ubuntu/Debian: sudo apt-get install libnss3-tools"
    echo "  macOS:         brew install nss"
    echo "  Fedora:        sudo dnf install nss-tools"
fi

################################################################################
# Certificate details
################################################################################

echo ""
log_info "Certificate Details:"
echo "  Certificate: $CERT_FILE"
echo "  Private Key: $KEY_FILE"
echo ""

log_info "Certificate Validity:"
openssl x509 -in "$CERT_FILE" -text -noout 2>/dev/null | grep -A 2 "Subject:\|Not Before\|Not After" || true

################################################################################
# Verification
################################################################################

echo ""
log_success "HTTPS Setup Complete! 🎉"
echo ""
echo "Certificate verified by system: "
curl -s https://localhost -o /dev/null -I 2>&1 | grep -q "certificate verify ok" && echo "  ✓ YES (curl verified)" || echo "  ✗ Needs browser cache clear"

################################################################################
# Automatic Browser Certificate Installation
################################################################################

echo ""
log_info "Running automatic browser certificate installation..."
echo ""

# Call the dedicated browser setup script
BROWSER_SETUP_SCRIPT="$(dirname "${BASH_SOURCE[0]}")/setup-browsers-tls.sh"
if [ -f "$BROWSER_SETUP_SCRIPT" ]; then
    bash "$BROWSER_SETUP_SCRIPT" "$CA_FILE" || {
        log_warning "Browser setup script encountered some issues"
        log_info "Advanced browser configuration may be needed (see instructions below)"
    }
else
    log_warning "Browser setup script not found: $BROWSER_SETUP_SCRIPT"
    log_info "Falling back to manual browser setup instructions"
fi

################################################################################
# Browser setup instructions
################################################################################

echo ""
echo "================================================================================"
echo "                        BROWSER SETUP INSTRUCTIONS"
echo "================================================================================"
echo ""

################################################################################
# Verification and final instructions
################################################################################

echo ""
echo "================================================================================"
echo "                     ✨ HTTPS SETUP COMPLETE ✨"
echo "================================================================================"
echo ""

echo "Certificate Details:"
echo "  File: $CERT_FILE"
echo ""

echo "Verification:"
curl -s https://localhost -o /dev/null -I 2>&1 | grep -q "certificate verify ok" && echo "  ${GREEN}✓${NC} System curl trusts the certificate" || echo "  ${YELLOW}⚠${NC} System verification pending"

echo ""
echo "================================================================================"
echo "                        NEXT STEPS"
echo "================================================================================"
echo ""

echo "1. Start your application:"
echo "   docker-compose down && docker-compose up -d"
echo ""

echo "2. Clear your browser cache (IMPORTANT!):"
case "$OS" in
    macos)
        echo "   Chrome:  Cmd+Shift+Delete → All time"
        echo "   Safari:  Develop → Empty Web Sites Cache"
        ;;
    linux|wsl)
        echo "   Chrome:  Ctrl+Shift+Delete → All time"
        ;;
esac
echo ""

echo "3. Visit in all your browsers:"
echo "   ${CYAN}https://localhost${NC}"
echo ""

echo "4. You should see a green lock 🔒 in the address bar"
echo ""

echo "================================================================================"
echo "                    BROWSER SUPPORT & TROUBLESHOOTING"
echo "================================================================================"
echo ""

echo "Supported browsers:"
echo "  • Chrome / Chromium       → System certificate store"
echo "  • Firefox                 → Automatic certificate import"
echo "  • Safari (macOS)          → System Keychain"
echo "  • Microsoft Edge          → System certificate store"
echo "  • Brave, Vivaldi, Opera   → System certificate store"
echo ""

echo "Certificate not trusted in a browser?"
echo ""
echo "Run the browser setup script to re-install certificates:"
echo "  ./scripts/setup-browsers-tls.sh"
echo ""

echo "or diagnose manually:"
echo "  ./scripts/setup-browsers-tls.sh /path/to/ca.pem"
echo ""

echo "For detailed troubleshooting, see:"
echo "  docs/HTTPS_SETUP_GUIDE.md"
echo ""

echo "================================================================================"

################################################################################
# OS-specific final instructions
################################################################################

case "$OS" in
    wsl)
        echo ""
        log_warning "WSL Special Instructions:"
        echo ""
        echo "To access from Windows browser:"
        echo "  1. Find your WSL IP:"
        echo "     wsl hostname -I"
        echo "  2. Or use your machine name if hostname resolution works"
        echo "  3. Add to /etc/wsl.conf to enable localhost forwarding"
        echo ""
        echo "Getting the CA certificate from Windows:"
        echo "  1. In PowerShell/CMD:"
        echo "     wsl cat /home/randov/.local/share/mkcert/rootCA.pem > mkcert-ca.pem"
        echo "  2. Now import mkcert-ca.pem into Windows certificate stores"
        echo ""
        ;;
esac

################################################################################
# Export CA option
################################################################################

if [ "$1" == "--export-ca" ] || [ "$1" == "--shared-ca" ]; then
    echo ""
    log_info "Setting up shared team CA..."
    
    # Create shared CA directory
    mkdir -p "$SHARED_CA_DIR"
    
    # Copy CA to shared location
    cp "$CA_FILE" "$SHARED_CA_FILE"
    
    log_success "Shared CA created at: $SHARED_CA_FILE"
    echo ""
    echo "Next steps for your team:"
    echo "  1. Commit to git:"
    echo "     git add $SHARED_CA_DIR/"
    echo "     git commit -m 'Add shared development CA'"
    echo "  2. Push to repo"
    echo "  3. Other devs run: ./scripts/setup-https.sh"
    echo "     (It will auto-detect and use the shared CA)"
    echo ""
    echo "Benefits:"
    echo "  ✓ All developers use the same CA"
    echo "  ✓ No need to manually import CA"
    echo "  ✓ Consistent certificates across team"
    echo ""
    exit 0
fi

if [ "$1" == "--export-ca" ]; then
    echo ""
    log_info "Exporting mkcert CA for external use..."
    
    EXPORT_FILE="mkcert-ca-export.pem"
    cp "$CA_FILE" "$EXPORT_FILE"
    
    log_success "CA exported to: $EXPORT_FILE"
    echo ""
    echo "Copy this file to your other machine and import it:"
    echo "  • Windows: Use certmgr.msc (Windows + R → certmgr.msc)"
    echo "  • macOS: Import into Keychain"
    echo "  • Linux: Copy to /usr/local/share/ca-certificates/ and run update-ca-certificates"
    echo ""
fi

echo ""
log_success "Setup complete! Start docker-compose and visit https://localhost"
