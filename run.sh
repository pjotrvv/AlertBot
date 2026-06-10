#!/usr/bin/env sh
# AlertBot — Discord moderation bot with local AI profanity detection
#
# Prerequisites:
#   1. Discord bot token: https://discord.com/developers/applications
#   2. Ollama: https://ollama.com — run "ollama pull llama3.2"
#
# Usage:
#   export DISCORD_TOKEN="your-token"
#   ./run.sh

set -e

if [ -z "$DISCORD_TOKEN" ]; then
    echo "ERROR: DISCORD_TOKEN is not set."
    echo "Create a bot at https://discord.com/developers/applications"
    echo "then: export DISCORD_TOKEN=\"your-token\""
    exit 1
fi

AI_API_KEY="${AI_API_KEY:-ollama}"
OLLAMA_ENDPOINT="${OLLAMA_ENDPOINT:-http://localhost:11434}"
OLLAMA_MODEL="${OLLAMA_MODEL:-llama3.2}"

echo "==> Checking Ollama..."
if command -v ollama >/dev/null 2>&1; then
    if ! ollama list 2>/dev/null | grep -q "$OLLAMA_MODEL"; then
        echo "==> Pulling $OLLAMA_MODEL (first run may take a while)..."
        ollama pull "$OLLAMA_MODEL"
    fi
else
    echo "WARNING: Ollama not found. Install from https://ollama.com"
fi

echo "==> Starting AlertBot..."
exec java -jar target/alertbot-*.jar
