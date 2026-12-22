#!/usr/bin/env bash
# Asks for the release settings and stores them in this repository's GitHub variables and secrets.
# Nothing is written to disk, and secret values are not shown while you type.
set -euo pipefail

command -v gh >/dev/null || { echo "Install the GitHub CLI first: https://cli.github.com"; exit 1; }
gh auth status >/dev/null 2>&1 || gh auth login
echo "Repository: $(gh repo view --json nameWithOwner --jq .nameWithOwner)"
echo "Press Enter to skip a value and leave it as it is."
echo

variable() {
  local value
  read -r -p "$1 ($2): " value
  [ -z "$value" ] || gh variable set "$1" --body "$value"
}

secret() {
  local value
  read -r -s -p "$1 ($2): " value
  echo
  [ -z "$value" ] || printf '%s' "$value" | gh secret set "$1"
}

variable ADMOB_APP_ID "contains ~"
variable ADMOB_BANNER_ID "contains /"
variable ADMOB_INTERSTITIAL_ID "contains /"
variable ADMOB_REWARDED_ID "contains /"
variable PRIVACY_POLICY_URL "https://..."

read -r -p "Path to the .jks signing key: " keystore
if [ -n "$keystore" ]; then
  [ -f "$keystore" ] || { echo "No file at $keystore"; exit 1; }
  base64 < "$keystore" | tr -d '\n' | gh secret set ANDROID_KEYSTORE_BASE64
fi
secret KEYSTORE_PASSWORD "hidden"
secret KEY_ALIAS "hidden, for example wordhunt"
secret KEY_PASSWORD "hidden"

echo
echo "Stored variables:"; gh variable list
echo "Stored secrets (names only):"; gh secret list
