#!/bin/bash
# JChat Release Builder for Linux
# Produces a self-contained release in release/

set -e

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$SCRIPT_DIR"

RELEASE_DIR="$SCRIPT_DIR/release"
JAR_NAME="JChat-1.0-SNAPSHOT.jar"

echo "===================================="
echo "  JChat Release Builder"
echo "===================================="
echo ""

# Step 1: Clean build
echo "[1/4] Building project..."
mvn clean package -q

if [ ! -f "target/$JAR_NAME" ]; then
    echo "ERROR: Build failed. JAR not found."
    exit 1
fi

# Step 2: Create release directory
echo "[2/4] Creating release directory..."
rm -rf "$RELEASE_DIR"
mkdir -p "$RELEASE_DIR"

# Step 3: Copy artifacts
echo "[3/4] Copying artifacts..."
cp "target/$JAR_NAME" "$RELEASE_DIR/"
cp jchat "$RELEASE_DIR/"
chmod +x "$RELEASE_DIR/jchat"
cp README.md "$RELEASE_DIR/"
cp BOT_API.md "$RELEASE_DIR/"

# Step 4: Create README
cat > "$RELEASE_DIR/INSTALL.txt" << 'EOF'
JChat Release Package
=====================

Requirements:
  - Java 25 or later
  - JavaFX 25 (auto-detected from Maven local repo)

Quick Start:
  ./jchat server    (starts the chat server)
  ./jchat client    (starts the chat client)

Default admin: admin / admin

Commands in chat:
  /help     - show all commands
  /msg      - private message
  /create   - create channel
  /kick     - kick user (MODERATOR+)
  /ban      - ban user (MODERATOR+)
  /federate - connect to another server

Documentation:
  README.md  - full project documentation
  BOT_API.md - bot API reference
EOF

echo "[4/4] Release complete!"
echo ""
echo "Release: $RELEASE_DIR"
echo ""
ls -la "$RELEASE_DIR"
echo ""
echo "Usage:"
echo "  cd release && ./jchat server"
echo "  cd release && ./jchat client"
