#!/usr/bin/env bash
# Account and identities curl examples for the Courseman API.
# Usage: ./account.sh <command>   (run without arguments to list the commands)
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

get_account() {
  curl -sS -i -X GET "$BASE/api/v1/accounts/$ACCOUNT_ID" \
    -H "Authorization: Bearer $TOKEN"
}

confirm_email() {
  curl -sS -i -X POST "$BASE/api/v1/accounts/$ACCOUNT_ID/email-verification/confirm" \
    -H "Authorization: Bearer $TOKEN" \
    -H "Content-Type: application/json" \
    --data @- <<JSON
{
  "code": "$CODE"
}
JSON
}

resend_email() {
  curl -sS -i -X POST "$BASE/api/v1/accounts/$ACCOUNT_ID/email-verification/resend" \
    -H "Authorization: Bearer $TOKEN"
}

change_password() {
  curl -sS -i -X PUT "$BASE/api/v1/accounts/$ACCOUNT_ID/password" \
    -H "Authorization: Bearer $TOKEN" \
    -H "Content-Type: application/json" \
    --data @- <<JSON
{
  "currentPassword": "$PASSWORD",
  "newPassword": "$NEW_PASSWORD"
}
JSON
}

revoke_all() {
  curl -sS -i -X POST "$BASE/api/v1/accounts/$ACCOUNT_ID/sessions/revoke-all" \
    -H "Authorization: Bearer $TOKEN"
}

deletion_code() {
  curl -sS -i -X POST "$BASE/api/v1/accounts/$ACCOUNT_ID/deletion-code" \
    -H "Authorization: Bearer $TOKEN"
}

delete_account() {
  curl -sS -i -X DELETE "$BASE/api/v1/accounts/$ACCOUNT_ID" \
    -H "Authorization: Bearer $TOKEN" \
    -H "Content-Type: application/json" \
    --data @- <<JSON
{
  "password": "$PASSWORD"
}
JSON
}

identities_list() {
  curl -sS -i -X GET "$BASE/api/v1/accounts/$ACCOUNT_ID/identities" \
    -H "Authorization: Bearer $TOKEN"
}

identities_link_google() {
  curl -sS -i -X POST "$BASE/api/v1/accounts/$ACCOUNT_ID/identities/google" \
    -H "Authorization: Bearer $TOKEN" \
    -H "Content-Type: application/json" \
    --data @- <<JSON
{
  "idToken": "$GOOGLE_ID_TOKEN"
}
JSON
}

identities_link_apple() {
  curl -sS -i -X POST "$BASE/api/v1/accounts/$ACCOUNT_ID/identities/apple" \
    -H "Authorization: Bearer $TOKEN" \
    -H "Content-Type: application/json" \
    --data @- <<JSON
{
  "identityToken": "$APPLE_IDENTITY_TOKEN",
  "rawNonce": "$RAW_NONCE"
}
JSON
}

identities_unlink() {
  curl -sS -i -X DELETE "$BASE/api/v1/accounts/$ACCOUNT_ID/identities/$IDENTITY_ID" \
    -H "Authorization: Bearer $TOKEN"
}

case "${1:-}" in
  get_account) get_account ;;
  confirm_email) confirm_email ;;
  resend_email) resend_email ;;
  change_password) change_password ;;
  revoke_all) revoke_all ;;
  deletion_code) deletion_code ;;
  delete_account) delete_account ;;
  identities_list) identities_list ;;
  identities_link_google) identities_link_google ;;
  identities_link_apple) identities_link_apple ;;
  identities_unlink) identities_unlink ;;
  *)
    echo "Commands: get_account confirm_email resend_email change_password revoke_all deletion_code delete_account identities_list identities_link_google identities_link_apple identities_unlink" >&2
    exit 1
    ;;
esac
