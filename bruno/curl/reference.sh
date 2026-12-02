#!/usr/bin/env bash
# Reference data curl examples for the Courseman API.
# Usage: ./reference.sh <command>   (run without arguments to list the commands)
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

cities() {
  curl -sS -i -X GET "$BASE/api/v1/reference/cities" \
    -H "Authorization: Bearer $TOKEN"
}

districts() {
  curl -sS -i -X GET "$BASE/api/v1/reference/cities/$CITY_ID/districts" \
    -H "Authorization: Bearer $TOKEN"
}

neighborhoods() {
  curl -sS -i -X GET "$BASE/api/v1/reference/districts/$DISTRICT_ID/neighborhoods" \
    -H "Authorization: Bearer $TOKEN"
}

course_types() {
  curl -sS -i -X GET "$BASE/api/v1/reference/course-types" \
    -H "Authorization: Bearer $TOKEN"
}

branch_categories() {
  curl -sS -i -X GET "$BASE/api/v1/reference/branch-categories?type=SPORTS" \
    -H "Authorization: Bearer $TOKEN"
}

branches() {
  curl -sS -i -X GET "$BASE/api/v1/reference/branches?type=SPORTS&featured=true" \
    -H "Authorization: Bearer $TOKEN"
}

branch_detail() {
  curl -sS -i -X GET "$BASE/api/v1/reference/branches/$BRANCH_ID" \
    -H "Authorization: Bearer $TOKEN"
}

disability_types() {
  curl -sS -i -X GET "$BASE/api/v1/reference/disability-types" \
    -H "Authorization: Bearer $TOKEN"
}

lesson_formats() {
  curl -sS -i -X GET "$BASE/api/v1/reference/lesson-formats" \
    -H "Authorization: Bearer $TOKEN"
}

case "${1:-}" in
  cities) cities ;;
  districts) districts ;;
  neighborhoods) neighborhoods ;;
  course_types) course_types ;;
  branch_categories) branch_categories ;;
  branches) branches ;;
  branch_detail) branch_detail ;;
  disability_types) disability_types ;;
  lesson_formats) lesson_formats ;;
  *)
    echo "Commands: cities districts neighborhoods course_types branch_categories branches branch_detail disability_types lesson_formats" >&2
    exit 1
    ;;
esac
