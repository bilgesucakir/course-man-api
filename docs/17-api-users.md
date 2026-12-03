# 17. API: users (profile, branch interests) and IDOR protection

Status: built (branch `feature/users`, API step 4). Schema: [12-data-model.md](12-data-model.md) section 2 (`account`, `account_branch_interest`), **no migration needed**. Requirements: [03-users-and-applicants.md](03-users-and-applicants.md). Code: `com.kursbul.api.account` (`AccountController`, `BranchInterestController`, `AccountService`, `BranchInterestService`, `dto`), `activitylog.service.ActivityLogService`. Tests: `UserProfileTest` and the IDOR matrix `security/IdorMatrixTest`.

Every endpoint needs a logged-in account with a **verified email** (doc 13), except `GET /accounts/{accountId}`, which an unverified account may still call. JSON only, unknown fields are 400 `INVALID_REQUEST`. No `/me`: the account id is in the path and checked on the server (`@access`).

## Endpoints

| Endpoint | Who | Answer |
|---|---|---|
| `GET /api/v1/accounts/{accountId}` | self, admin | 200 account (now with phone and home location) |
| `PUT /api/v1/accounts/{accountId}/profile` | **self only** (an admin gets 403) | 200 account |
| `GET /api/v1/accounts/{accountId}/branch-interests` | self, admin | 200 `[{id, slug, nameTr, nameEn, type}]` |
| `PUT /api/v1/accounts/{accountId}/branch-interests` `{branchIds}` | **self only** | 200 the new list |

The profile update lives under `/profile` (not on `PUT /accounts/{accountId}`) so it is clear that only these fields are replaced: the account itself (email, birth date, type, status) is not editable through it.

### Account response (`GET`, and the answer of `PUT /profile`)

```json
{
  "id": "…", "accountType": "USER", "email": "…", "emailVerified": true,
  "firstName": "Ayşe", "lastName": "Yılmaz", "phone": "+905321234567",
  "birthDate": "1990-05-17", "status": "ACTIVE", "hasPassword": true,
  "homeCityId": 34, "homeCityName": "İstanbul",
  "homeDistrictId": 1, "homeDistrictName": "…",
  "homeNeighborhoodId": null, "homeNeighborhoodName": null,
  "createdAt": "…"
}
```
`phone` and the home location fields are `null` when unset.

## Profile update (`UpdateProfileRequest`)

```json
{ "firstName": "Ayşe", "lastName": "Yılmaz", "phone": "0532 123 45 67",
  "homeCityId": 34, "homeDistrictId": 1, "homeNeighborhoodId": null }
```

It is a **full replace** (like the provider update, doc 15): a field left out is cleared. The names are required, so only the phone and the home location can be cleared. There is **no `version`**: only the owner of the account edits it, so last write wins.

| Field | Rule |
|---|---|
| `firstName`, `lastName` | Required. **Same as sign-up** (doc 13, "Input rules"): trimmed, runs of spaces collapsed, 1 to 100 characters, starts with a letter, then letters, spaces, `'`, `’`, `-`, `.` (`Text.PERSON_NAME`). 400 `VALIDATION_FAILED` otherwise |
| `phone` | Optional. A **Turkish mobile number** in any usual notation: `0532 123 45 67`, `+90 532 123 4567`, `+90 (532) 123-45-67`, `0090 532 …`, `5321234567`. Stored as **E.164 `+905XXXXXXXXX`** (`ProviderRules.normalizePhone`, plus "must start with 5"). Blank or missing clears it. Landlines (`0212 …`), foreign numbers and anything else: 400 `INVALID_PHONE`. Longer than 30 characters: 400 `VALIDATION_FAILED` |
| `homeCityId`, `homeDistrictId` | **Go together** (both or none): 400 `HOME_LOCATION_INCOMPLETE` if only one (or only the neighbourhood) is given. The city must exist (400 `UNKNOWN_CITY`); the district must belong to that city (400 `UNKNOWN_DISTRICT`) |
| `homeNeighborhoodId` | Optional. Must belong to that district (400 `UNKNOWN_NEIGHBORHOOD`) |
| all three home ids missing or `null` | Clears the home location |
| `email`, `birthDate`, `accountType`, `status`, `id`, `tokenVersion`… | **Not in the body**: sending them is 400 `INVALID_REQUEST` (nothing is silently ignored) |

- Any account type may set its phone and home location (a provider manager has them too); the home location is only *used* for users (search default, "a course near you" notifications, later steps).
- **Nothing security-related changes**: no token version bump, no session is revoked. Changing the name does not change tokens.
- The phone number is personal data: never logged. The activity log entry `ACCOUNT_PROFILE_UPDATED` (actor role `USER`, subject = the account) holds **field names only** (`{"fields": ["firstName", "phone"]}`), never values.

## Branch interests

`PUT` body: `{ "branchIds": [1, 5, 9] }`.

| Rule | Detail |
|---|---|
| Replaces the whole set | The list is the new complete set; an **empty list clears** it. Missing or `null` list: 400 `VALIDATION_FAILED` |
| At most **20** | More in the request: 400 `VALIDATION_FAILED`. Duplicates are ignored (the limit counts the request list) |
| Every id must be an existing **active** branch | Else 400 `UNKNOWN_BRANCH` and **nothing changes**. Sub-branches are not selectable (doc 03: branches only) |
| **USER accounts only** | Interests feed "a new volleyball course opened" notifications for users (doc 03). Provider-manager and admin accounts get 403 `INTERESTS_FOR_USERS_ONLY` on both `GET` and `PUT` (doc 03 is silent on managers, so the safe option was taken) |
| Guards | `GET`: self or admin. `PUT`: self only |

The list answer is sorted by branch id: `id, slug, nameTr, nameEn, type` (`type` is the course type, e.g. `SPORTS`). Activity log `ACCOUNT_INTERESTS_UPDATED` (only when the set changed) holds the count. The rows are deleted with the account (database cascade, doc 12 deletion map).

## Error codes (new in this step)

| Status | Codes |
|---|---|
| 400 | `VALIDATION_FAILED`, `INVALID_REQUEST`, `INVALID_PHONE`, `HOME_LOCATION_INCOMPLETE`, `UNKNOWN_CITY`, `UNKNOWN_DISTRICT`, `UNKNOWN_NEIGHBORHOOD`, `UNKNOWN_BRANCH` |
| 403 | `FORBIDDEN` (someone else's account, or an admin writing), `EMAIL_NOT_VERIFIED`, `INTERESTS_FOR_USERS_ONLY` |
| 404 | `NOT_FOUND` (an admin on a missing account) |

## IDOR protection

IDOR (insecure direct object reference) means: a caller puts somebody else's id into a URL or a body and gets, changes or deletes somebody else's data. The rule here has four parts, and **all four are required for every endpoint**:

1. **Every endpoint that takes an id is guarded with `@PreAuthorize` and the `@access` bean** (`AccessService`): `isSelf(#accountId)`, `isSelfOrAdmin(#accountId)`, `isProviderMember(#providerId)`, `isAdmin()`. Roles and memberships are read from the database on each request, never from the token. A foreign or random id gives **403 `FORBIDDEN`** to everyone (so ids cannot be probed); only an admin gets a 404.
2. **Every child lookup is scoped by its parent id.** A location, transit stop, invitation, member or course is always loaded together with the provider id of the path (`findOfProvider(locationId, providerId)`, `findByIdAndProvider_Id`, `findByIdAndLocation_Id`, `findByIdAndAccount_Id`, `new ProviderMemberId(providerId, accountId)`). Another parent's child is a **404**, exactly like a missing one. Never `findById(childId)` on its own.
3. **Ids inside a request body are checked against the same owner.** A course body's `locationId` is looked up in the course's own provider (400 `UNKNOWN_LOCATION` otherwise); the account of a branch-interest or profile request is the one in the path, never a body field (a body `accountId` or `providerId` is an unknown field, 400).
4. **The IDOR matrix test** (`security/IdorMatrixTest`) tries every route that takes an id, with two users and two providers, and fails when a status is wrong, an answer contains the other party's data, or the other party's rows changed. **A new endpoint with an id is not done until its route is added to the matrix** (the list of covered routes is in the comment at the top of the class).

What the matrix proves today (13 tests):

| Attack | Expected |
|---|---|
| User A on B's `accountId`, every `/accounts/{id}/**` route (profile, interests, identities, email verification, deletion code, delete, sessions, password, provider) | 403 `FORBIDDEN`, B unchanged, B can still log in |
| An admin on someone else's account | reads allowed (account, interests, provider), every write 403 |
| A deleting B's identity id through A's own URL | 404, B's identity still there |
| owner1, STAFF of P1 or a plain user on P2's `providerId`, every provider route (provider, members, invitations, service areas, locations, transit stops, courses and their actions); owner2 on P1 | 403 `FORBIDDEN`, P2 unchanged, no P2 name, address, invitee email or owner email in the answer |
| A random provider id | the same 403 |
| owner1 with **P1's id and P2's** location, stop, invitation, member or course id (17 routes) | 404, P2 unchanged |
| A stop of location 1 under location 2 of the same provider | 404 |
| P2's `locationId` in the body of a P1 course (create and update) | 400 `UNKNOWN_LOCATION`, nothing attached |
| STAFF of P1 on owner-only actions (edit or delete the provider, members, invitations, service areas write, locations write, stops write) | 403 `OWNER_ONLY`; the STAFF read routes still answer 200 |
| No token, every route (and `POST /providers`, `POST /provider-invitations/accept`, all reference data) | 401 `UNAUTHENTICATED` |

Result of the first run: **no hole found**, no service code had to change.

## Not done / deferred

- **Applicants and applications** (the application form, guardian data): API step 6, doc 05.
- **Notification preferences** (`notification_preference`) and **device tokens**: with the notification step.
- **Consent records** edit (marketing consent): with the notification step.
- Changing the **email** (needs re-verification) and the **birth date** (a support case): not editable through the API. Changing the email address is not planned yet.
- **Sub-branch interests** and interests for provider-manager accounts: not planned (doc 03 says branches, for users).
- **Optimistic locking** of the profile (no `version`): only the account owner edits it.
- "A course near you opened" and "new course in your branch" notifications use these fields later; nothing reads them yet.
- Profile photo: with the image step.
