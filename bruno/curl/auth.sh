#!/usr/bin/env bash
# Auth and social sign-in curl examples for the Courseman API.
# Usage: ./auth.sh <command>   (run without arguments to list the commands)
# Reads everything from the environment; no secrets in this file. Example:
#   export EMAIL=test.user@example.com PASSWORD='...'
#   export TOKEN='<access token>' ACCOUNT_ID='<account uuid>' REFRESH_TOKEN='<refresh token>'
set -euo pipefail

BASE="${BASE:-http://localhost:8080}"
EMAIL="${EMAIL:-test.user@example.com}"
PASSWORD="${PASSWORD:-ChangeMe2026x}"
NEW_PASSWORD="${NEW_PASSWORD:-ChangeMe2026y}"
FIRST_NAME="${FIRST_NAME:-Test}"
LAST_NAME="${LAST_NAME:-User}"
BIRTH_DATE="${BIRTH_DATE:-1990-01-01}"
ACCOUNT_TYPE="${ACCOUNT_TYPE:-USER}"
TERMS_VERSION="${TERMS_VERSION:-2026-12-01}"
PRIVACY_VERSION="${PRIVACY_VERSION:-2026-12-01}"
CODE="${CODE:-000000}"
TOKEN="${TOKEN:-}"
REFRESH_TOKEN="${REFRESH_TOKEN:-}"
ACCOUNT_ID="${ACCOUNT_ID:-}"
IDENTITY_ID="${IDENTITY_ID:-}"
GOOGLE_ID_TOKEN="${GOOGLE_ID_TOKEN:-}"
APPLE_IDENTITY_TOKEN="${APPLE_IDENTITY_TOKEN:-}"
RAW_NONCE="${RAW_NONCE:-}"
SIGNUP_TOKEN="${SIGNUP_TOKEN:-}"
CITY_ID="${CITY_ID:-}"
DISTRICT_ID="${DISTRICT_ID:-}"
BRANCH_ID="${BRANCH_ID:-}"
PROVIDER_ID="${PROVIDER_ID:-}"
PROVIDER_VERSION="${PROVIDER_VERSION:-}"
LOCATION_ID="${LOCATION_ID:-}"
LOCATION_VERSION="${LOCATION_VERSION:-}"
STOP_ID="${STOP_ID:-}"
INVITATION_ID="${INVITATION_ID:-}"
INVITATION_TOKEN="${INVITATION_TOKEN:-}"
MEMBER_ACCOUNT_ID="${MEMBER_ACCOUNT_ID:-}"
INVITE_EMAIL="${INVITE_EMAIL:-staff.member@example.com}"

register() {
  curl -sS -i -X POST "$BASE/api/v1/auth/register" \
    -H "Content-Type: application/json" \
    --data @- <<JSON
{
  "email": "$EMAIL",
  "password": "$PASSWORD",
  "firstName": "$FIRST_NAME",
  "lastName": "$LAST_NAME",
  "birthDate": "$BIRTH_DATE",
  "accountType": "$ACCOUNT_TYPE",
  "acceptedTermsVersion": "$TERMS_VERSION",
  "acceptedPrivacyVersion": "$PRIVACY_VERSION"
}
JSON
}

login() {
  curl -sS -i -X POST "$BASE/api/v1/auth/login" \
    -H "Content-Type: application/json" \
    --data @- <<JSON
{
  "email": "$EMAIL",
  "password": "$PASSWORD",
  "deviceLabel": "curl"
}
JSON
}

refresh() {
  curl -sS -i -X POST "$BASE/api/v1/auth/refresh" \
    -H "Content-Type: application/json" \
    --data @- <<JSON
{
  "refreshToken": "$REFRESH_TOKEN",
  "deviceLabel": "curl"
}
JSON
}

logout() {
  curl -sS -i -X POST "$BASE/api/v1/auth/logout" \
    -H "Authorization: Bearer $TOKEN" \
    -H "Content-Type: application/json" \
    --data @- <<JSON
{
  "refreshToken": "$REFRESH_TOKEN"
}
JSON
}

password_reset_request() {
  curl -sS -i -X POST "$BASE/api/v1/auth/password-reset/request" \
    -H "Content-Type: application/json" \
    --data @- <<JSON
{
  "email": "$EMAIL"
}
JSON
}

password_reset_confirm() {
  curl -sS -i -X POST "$BASE/api/v1/auth/password-reset/confirm" \
    -H "Content-Type: application/json" \
    --data @- <<JSON
{
  "email": "$EMAIL",
  "code": "$CODE",
  "newPassword": "$NEW_PASSWORD"
}
JSON
}

google() {
  curl -sS -i -X POST "$BASE/api/v1/auth/google" \
    -H "Content-Type: application/json" \
    --data @- <<JSON
{
  "idToken": "$GOOGLE_ID_TOKEN",
  "deviceLabel": "curl"
}
JSON
}

apple() {
  curl -sS -i -X POST "$BASE/api/v1/auth/apple" \
    -H "Content-Type: application/json" \
    --data @- <<JSON
{
  "identityToken": "$APPLE_IDENTITY_TOKEN",
  "rawNonce": "$RAW_NONCE",
  "deviceLabel": "curl"
}
JSON
}

social_complete() {
  curl -sS -i -X POST "$BASE/api/v1/auth/social/complete" \
    -H "Content-Type: application/json" \
    --data @- <<JSON
{
  "signupToken": "$SIGNUP_TOKEN",
  "birthDate": "$BIRTH_DATE",
  "accountType": "$ACCOUNT_TYPE",
  "acceptedTermsVersion": "$TERMS_VERSION",
  "acceptedPrivacyVersion": "$PRIVACY_VERSION",
  "firstName": "$FIRST_NAME",
  "lastName": "$LAST_NAME"
}
JSON
}

apple_notification() {
  curl -sS -i -X POST "$BASE/api/v1/auth/apple/notifications" \
    -H "Content-Type: application/json" \
    --data @- <<JSON
{
  "payload": "PASTE_APPLE_SIGNED_JWT_HERE"
}
JSON
}

case "${1:-}" in
  register) register ;;
  login) login ;;
  refresh) refresh ;;
  logout) logout ;;
  password_reset_request) password_reset_request ;;
  password_reset_confirm) password_reset_confirm ;;
  google) google ;;
  apple) apple ;;
  social_complete) social_complete ;;
  apple_notification) apple_notification ;;
  *)
    echo "Commands: register login refresh logout password_reset_request password_reset_confirm google apple social_complete apple_notification" >&2
    exit 1
    ;;
esac
