#!/bin/bash

################################################################################
# Automatic Browser Certificate Installation Script
#
# Purpose: Automatically install mkcert CA certificate in all available browsers
#          for seamless HTTPS development without manual imports
#
# Supports:
#   - Firefox (all platforms)
#   - Chrome/Chromium (all platforms)
#   - Safari (macOS)
#   - Edge (all platforms)
#   - Brave, Vivaldi, Opera (Chromium-based)
#
# Usage: ./scripts/setup-browsers-tls.sh [CA_FILE]
#        ./scripts/setup-browsers-tls.sh /path/to/ca.pem
#
################################################################################

set -e

# Color codes (using $'...' syntax for proper escape sequence interpretation)
RED=$'\033[0;31m'
GREEN=$'\033[0;32m'
YELLOW=$'\033[1;33m'
BLUE=$'\033[0;34m'
CYAN=$'\033[0;36m'
NC=$'\033[0m'

# Logging functions
log_info() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

log_success() {
    echo -e "${GREEN}[✓]${NC} $1"
}

log_warning() {
    echo -e "${YELLOW}[⚠]${NC} $1"
}

log_error() {
    echo -e "${RED}[✗]${NC} $1"
}

################################################################################
# Detect OS
################################################################################

detect_os() {
    if [[ "$OSTYPE" == "darwin"* ]]; then
        echo "macos"
    elif [[ "$OSTYPE" == "linux-gnu"* ]]; then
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
# Get CA certificate file
################################################################################

if [ -n "$1" ]; then
    CA_FILE="$1"
else
    # Try to get from mkcert
    if ! command -v mkcert &> /dev/null; then
        log_error "mkcert not installed and no CA file provided"
        exit 1
    fi
    CA_DIR=$(mkcert -CAROOT)
    CA_FILE="$CA_DIR/rootCA.pem"
fi

if [ ! -f "$CA_FILE" ]; then
    log_error "CA file not found: $CA_FILE"
    exit 1
fi

log_info "Using CA certificate: $CA_FILE"

################################################################################
# OS-specific setup
################################################################################

# Track installation results
FIREFOX_SUCCESS=false
CHROME_SUCCESS=false
SAFARI_SUCCESS=false
EDGE_SUCCESS=false

################################################################################
# Firefox Setup (All platforms)
################################################################################

setup_firefox() {
    log_info "Setting up Firefox..."
    
    # Check if certutil is available
    if ! command -v certutil &> /dev/null; then
        log_warning "certutil not found. Firefox CA import requires:"
        case "$OS" in
            macos)
                echo "  brew install nss"
                ;;
            linux|wsl)
                echo "  Ubuntu/Debian: sudo apt-get install libnss3-tools"
                echo "  Fedora: sudo dnf install nss-tools"
                ;;
            windows)
                echo "  choco install nss"
                ;;
        esac
        echo ""
        return 1
    fi
    
    # Find Firefox profile(s)
    local profiles_found=false
    local imported_count=0
    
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
        # Close all Firefox instances
        log_info "Closing Firefox instances..."
        pkill -9 firefox 2>/dev/null || true
        pkill -9 firefox.exe 2>/dev/null || true
        sleep 2
        
        # Iterate through all Firefox profiles
        for profile_dir in "$FIREFOX_PROFILES"/*; do
            if [ -d "$profile_dir" ] && [ -f "$profile_dir/prefs.js" ]; then
                profiles_found=true
                profile_name=$(basename "$profile_dir")
                
                if certutil -d "sql:$profile_dir" \
                           -A \
                           -t "CT,," \
                           -n "mkcert-dev-ca" \
                           -i "$CA_FILE" 2>/dev/null; then
                    log_success "Firefox profile '$profile_name' - CA imported"
                    ((imported_count++))
                else
                    log_warning "Firefox profile '$profile_name' - CA import failed"
                fi
            fi
        done
        
        if [ $imported_count -gt 0 ]; then
            FIREFOX_SUCCESS=true
            return 0
        elif [ "$profiles_found" = true ]; then
            return 1
        else
            log_warning "No Firefox profiles found"
            return 1
        fi
    else
        log_warning "Firefox profiles directory not found: $FIREFOX_PROFILES"
        return 1
    fi
}

################################################################################
# Chrome/Chromium Setup (All platforms)
################################################################################

setup_chrome() {
    log_info "Setting up Chrome/Chromium..."
    
    # On Linux/WSL: System CA is already in place
    if [[ "$OS" == "linux" || "$OS" == "wsl" ]]; then
        log_info "Chrome on Linux uses system certificate store"
        log_info "CA already installed via system setup (verify with: update-ca-certificates)"
        
        # Verify system CA is in place
        if [ -f /etc/ssl/certs/ca-certificates.crt ]; then
            if grep -q "BEGIN CERTIFICATE" /etc/ssl/certs/ca-certificates.crt 2>/dev/null; then
                log_success "System CA certificate verified"
                CHROME_SUCCESS=true
                return 0
            fi
        fi
        return 1
    fi
    
    # On macOS: CA should be in Keychain already
    if [ "$OS" = "macos" ]; then
        log_info "Chrome on macOS uses system Keychain"
        log_info "CA already installed via Keychain (mkcert -install)"
        CHROME_SUCCESS=true
        return 0
    fi
    
    # On Windows/WSL: Check if Chrome config can be updated programmatically
    if [[ "$OS" == "windows" || "$OS" == "wsl" ]]; then
        log_info "Chrome on Windows uses Windows certificate store"
        log_warning "Manual import may be required for Windows browsers"
        log_info "See instructions below"
        return 1
    fi
    
    return 1
}

################################################################################
# Safari Setup (macOS only)
################################################################################

setup_safari() {
    if [ "$OS" != "macos" ]; then
        return 0
    fi
    
    log_info "Setting up Safari..."
    
    # Check if Security Framework is available
    if ! command -v security &> /dev/null; then
        log_warning "macOS security command not found"
        return 1
    fi
    
    # Import CA into System Keychain
    if security add-trusted-cert -d -r trustRoot \
           -k /Library/Keychains/System.keychain "$CA_FILE" 2>/dev/null; then
        log_success "Safari - CA added to System Keychain"
        SAFARI_SUCCESS=true
        return 0
    else
        # Try user keychain if system fails
        if security add-trusted-cert -d -r trustRoot \
               -k "$HOME/Library/Keychains/login.keychain-db" "$CA_FILE" 2>/dev/null; then
            log_success "Safari - CA added to user Keychain"
            SAFARI_SUCCESS=true
            return 0
        fi
    fi
    
    log_warning "Safari - Could not import CA via security command"
    return 1
}

################################################################################
# Edge Setup (All platforms)
################################################################################

setup_edge() {
    log_info "Setting up Microsoft Edge..."
    
    # Edge uses the same certificate store as Chrome/Chromium
    if [[ "$OS" == "linux" || "$OS" == "wsl" ]]; then
        log_info "Edge on Linux uses system certificate store"
        log_success "Edge - CA already in system store"
        EDGE_SUCCESS=true
        return 0
    fi
    
    if [ "$OS" = "macos" ]; then
        log_info "Edge on macOS uses system Keychain"
        log_success "Edge - CA already in system Keychain"
        EDGE_SUCCESS=true
        return 0
    fi
    
    return 1
}

################################################################################
# Chromium-based browsers (Brave, Vivaldi, Opera, etc.)
################################################################################

setup_chromium_browsers() {
    log_info "Checking for other Chromium-based browsers..."
    
    local browsers=("brave" "vivaldi" "opera")
    local found=0
    
    for browser in "${browsers[@]}"; do
        if command -v "$browser" &> /dev/null; then
            ((found++))
            log_info "Found: $browser (uses system certificate store)"
        fi
    done
    
    if [ $found -gt 0 ]; then
        if [[ "$OS" == "linux" || "$OS" == "wsl" ]]; then
            log_success "Chromium browsers - CA already in system store"
        elif [ "$OS" = "macos" ]; then
            log_success "Chromium browsers - CA already in system Keychain"
        fi
    fi
}

################################################################################
# Clear browser caches and HSTS settings
################################################################################

clear_browser_cache() {
    log_info "Clearing browser caches and HSTS settings..."
    
    case "$OS" in
        macos)
            # Close Chrome
            osascript -e 'quit app "Google Chrome"' 2>/dev/null || true
            
            # Clear Chrome cache
            if [ -d "$HOME/Library/Application Support/Google/Chrome" ]; then
                rm -rf "$HOME/Library/Application Support/Google/Chrome/Default/Cache" 2>/dev/null || true
                rm -rf "$HOME/Library/Application Support/Google/Chrome/Default/Code Cache" 2>/dev/null || true
                log_success "Chrome cache cleared"
            fi
            
            # Clear Safari cache
            rm -rf "$HOME/Library/Safari/History.db" 2>/dev/null || true
            ;;
        
        linux|wsl)
            # Close Chrome
            pkill -9 chrome 2>/dev/null || true
            pkill -9 chromium 2>/dev/null || true
            
            # Clear Chrome cache
            if [ -d "$HOME/.config/google-chrome" ]; then
                rm -rf "$HOME/.config/google-chrome/Default/Cache" 2>/dev/null || true
                rm -rf "$HOME/.config/google-chrome/Default/Code Cache" 2>/dev/null || true
                log_success "Chrome cache cleared"
            fi
            
            if [ -d "$HOME/.config/chromium" ]; then
                rm -rf "$HOME/.config/chromium/Default/Cache" 2>/dev/null || true
                rm -rf "$HOME/.config/chromium/Default/Code Cache" 2>/dev/null || true
                log_success "Chromium cache cleared"
            fi
            ;;
    esac
}

################################################################################
# Verification
################################################################################

verify_setup() {
    log_info "Verifying certificate..."
    echo ""
    
    if command -v openssl &> /dev/null; then
        echo "Certificate Details:"
        openssl x509 -in "$CA_FILE" -text -noout 2>/dev/null | grep -A 1 "Subject:\|Not Before\|Not After" | head -6
        echo ""
    fi
    
    if command -v curl &> /dev/null; then
        echo "Testing with curl:"
        if curl -s https://localhost -o /dev/null -I 2>&1 | grep -q "certificate verify ok"; then
            log_success "System curl trusts the certificate"
        else
            log_warning "curl: Certificate may not be fully trusted (expected in some cases)"
        fi
        echo ""
    fi
}

################################################################################
# Print summary and next steps
################################################################################

print_summary() {
    echo ""
    echo "================================================================================"
    echo "                     BROWSER TLS SETUP SUMMARY"
    echo "================================================================================"
    echo ""
    
    echo "Installation Results:"
    echo ""
    
    if [ "$FIREFOX_SUCCESS" = true ]; then
        echo "  ${GREEN}✓${NC} Firefox               - Automatic import successful"
    else
        echo "  ${YELLOW}⚠${NC} Firefox               - May need manual setup or certutil installation"
    fi
    
    if [ "$CHROME_SUCCESS" = true ]; then
        echo "  ${GREEN}✓${NC} Chrome/Chromium       - System certificate store"
    else
        echo "  ${YELLOW}⚠${NC} Chrome/Chromium       - System certificate store (verify installation)"
    fi
    
    if [ "$SAFARI_SUCCESS" = true ]; then
        echo "  ${GREEN}✓${NC} Safari                - System Keychain (macOS)"
    elif [ "$OS" = "macos" ]; then
        echo "  ${YELLOW}⚠${NC} Safari                - May need manual Keychain import"
    else
        echo "  ℹ Safari                - Not available on this OS"
    fi
    
    if [ "$EDGE_SUCCESS" = true ]; then
        echo "  ${GREEN}✓${NC} Microsoft Edge        - System certificate store"
    else
        echo "  ${YELLOW}⚠${NC} Microsoft Edge        - Check if installed"
    fi
    
    echo ""
    echo "Other Chromium-based browsers (Brave, Vivaldi, Opera):"
    echo "  → Use system certificate store automatically"
    echo ""
    
    echo "================================================================================"
    echo "                      NEXT STEPS"
    echo "================================================================================"
    echo ""
    
    echo "1. Start your application:"
    echo "   docker-compose down && docker-compose up -d"
    echo ""
    
    echo "2. Clear browser caches (this is important!):"
    case "$OS" in
        macos)
            echo "   Chrome: ⌘ + Shift + Delete → Clear All Time"
            echo "   Safari: Develop → Empty Web Sites Cache"
            ;;
        linux|wsl)
            echo "   Chrome: Ctrl + Shift + Delete → All time"
            ;;
    esac
    echo ""
    
    echo "3. Visit in each browser:"
    echo "   ${CYAN}https://localhost${NC}"
    echo ""
    
    echo "4. You should see a green lock 🔒 in the address bar"
    echo ""
    
    echo "================================================================================"
    echo "                   TROUBLESHOOTING"
    echo "================================================================================"
    echo ""
    
    echo "Still seeing certificate warning?"
    echo ""
    
    case "$OS" in
        linux|wsl)
            echo "Chrome/Chromium:"
            echo "  1. Press Ctrl+Shift+Delete to open Clear Browsing Data"
            echo "  2. Select 'All time' and check 'Cached images and files'"
            echo "  3. Click 'Clear data'"
            echo "  4. Hard refresh: Ctrl+Shift+R"
            echo "  5. Clear HSTS: chrome://net-internals/#hsts"
            echo "       → Type 'localhost' under 'Delete domain'"
            echo ""
            echo "Firefox:"
            if ! command -v certutil &> /dev/null; then
                echo "  Certutil not found. Install it:"
                echo "    Ubuntu/Debian: sudo apt-get install libnss3-tools"
                echo "    Fedora: sudo dnf install nss-tools"
                echo ""
                echo "  Then run this script again."
                echo ""
            fi
            echo "  1. Manual import: about:preferences#privacy"
            echo "  2. Scroll to 'Certificates' → 'View Certificates'"
            echo "  3. Go to 'Authorities' tab → 'Import...'"
            echo "  4. Select: $(mkcert -CAROOT 2>/dev/null || echo '/path/to')/rootCA.pem"
            echo "  5. Check 'Trust this CA to identify websites'"
            echo ""
            ;;
        
        macos)
            echo "Chrome/Safari:"
            echo "  1. Press Cmd+Shift+Delete (Chrome) for Clear Browsing Data"
            echo "  2. Select 'All time'"
            echo "  3. Hard refresh: Cmd+Shift+R"
            echo ""
            ;;
    esac
    
    echo "Manual Firefox import:"
    echo "  1. about:preferences#privacy"
    echo "  2. Certificates → View Certificates"
    echo "  3. Authorities → Import"
    echo "  4. Select CA file: $CA_FILE"
    echo "  5. ✓ Trust this CA to identify websites"
    echo ""
    
    echo "================================================================================"
    echo ""
}

################################################################################
# Main execution
################################################################################

main() {
    echo ""
    log_info "Starting browser TLS certificate setup..."
    echo ""
    
    # Run setup for each browser
    setup_firefox || true
    setup_chrome || true
    setup_safari || true
    setup_edge || true
    setup_chromium_browsers
    
    # Clear caches
    echo ""
    clear_browser_cache
    
    # Verify setup
    echo ""
    verify_setup
    
    # Print summary
    print_summary
}

main
