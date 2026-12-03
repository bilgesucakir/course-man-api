# 20. API: course space, events, in-app notifications

Status: built (branch `feature/course-space`, API step 7). Requirements: [06-course-space-events-notifications.md](06-course-space-events-notifications.md), [05-applications.md](05-applications.md) (who is a member), [09-open-questions.md](09-open-questions.md) (Q48: group and one-to-one, every type). Schema: [12-data-model.md](12-data-model.md) sections 2, 8 and 11 (`announcement`, `course_event`, `notification`, `notification_preference`): **no migration was needed**, the tables already existed (V1). Code: `com.kursbul.api.coursespace` (`ProviderCourseSpaceController`, `AccountCourseSpaceController`, `CourseSpaceService`, `MemberSpaceService`, `CourseSpaceNotifier`, `dto`) and `com.kursbul.api.notification` (`NotificationController`, `NotificationService`, `NotificationPreferenceService`, `NotificationPreferences`, `dto`); `ApplicationNotifier` reads the preferences. Tests: `coursespace/CourseSpaceTest` and the routes in `security/IdorMatrixTest`.

Every endpoint needs a logged-in account with a **verified email** (doc 13). JSON only, unknown fields are 400 `INVALID_REQUEST`. No `/me`: the account id or the provider id is in the path and checked on the server (`@access`).

## Who is in a course space

- **Members** = accounts with an `ACCEPTED` application to the course. Nothing is stored: the check is a live query on every request (doc 12, section 8). A parent with two accepted children is **one** member: the content exists once and one notification is written per post.
- **Staff** = OWNER and STAFF of the course's provider (`@access.isProviderMember`). They are equal here. **Admins get 403 on the provider routes**, like on the application routes (doc 19: the member list holds students' names), and 403 on the account routes (self only).
- The space works the same for `GROUP` and `ONE_TO_ONE` courses and for all five types (Q48). Nothing in the code looks at the type or the lesson format.
- **Students and guardians are read only in v1.** No replies, comments or reactions on announcements (a `POST` on the member routes is 405). This is a **decision that can change**: chat comes in step 8, and replies under an announcement may come with it.

### When access ends

The member routes check `ACCEPTED` on every request, so access ends **at once** when the application becomes `LEFT` (the student leaves: `POST /accounts/{id}/applications/{id}/leave`), `REMOVED` (the staff removes the student: the application's `remove` action, doc 19) or anything else. A former member, an applicant who is not accepted yet (`SUBMITTED`, `IN_REVIEW`, `TRYOUT_PENDING`, `WITHDRAWN`, `REJECTED`) and a stranger all get **exactly the same 404 `COURSE_NOT_FOUND`** as for a course that does not exist (same body: no existence leak). Applying again and being accepted again brings the access back. Notifications already written stay in the inbox (they hold ids only).

### Course status

| Course | Space |
|---|---|
| `PUBLISHED` | read and write for staff, read for members |
| `DRAFT` | same as published. A draft that has members is a course that was **unpublished** after people were accepted (nothing forbids it in doc 16), and the members must not lose their space. A never-published draft has no accepted members, so nothing is visible except to staff |
| `ARCHIVED` | **read only for staff too**: create, update and delete answer 409 `COURSE_ARCHIVED` (the code the course API already uses). Members and staff can still read everything, and the member list stays |
| deleted | a course with any application cannot be deleted (409 `COURSE_HAS_APPLICATIONS`, doc 19), so a deleted course never has members. A course without applications is deleted with its announcements and events (database cascade) and nobody is affected |

A provider that was **deactivated** by an admin (`provider.active = false`) does not change the space (members keep reading; staff keep their access). Open: whether a suspended provider should freeze its spaces.

## Endpoints

### Provider side (`/api/v1/providers/{providerId}/courses/{courseId}`, OWNER and STAFF)

| Endpoint | Answer |
|---|---|
| `GET .../announcements?page=&size=` | 200 page, **pinned first, then newest** |
| `POST .../announcements` `{title, body, pinned?}` | 201 the announcement. Tells the members (below) |
| `GET .../announcements/{announcementId}` | 200 |
| `PUT .../announcements/{announcementId}` `{title, body, pinned?}` | 200, full replace (`pinned` missing = false). Tells nobody |
| `DELETE .../announcements/{announcementId}` | 204 |
| `GET .../events?past=false&page=&size=` | 200 page. **Upcoming by default, soonest first**; `past=true`: events that are over, newest first |
| `POST .../events` `{title, startsAt, endsAt?, place?, description?, linkUrl?}` | 201 the event. Tells the members |
| `GET .../events/{eventId}` | 200 |
| `PUT .../events/{eventId}` | 200, full replace. Tells nobody |
| `DELETE .../events/{eventId}` | 204 |
| `GET .../members?page=&size=` | 200 page of the accepted students: `{applicationId, applicantFirstName, applicantLastName, acceptedAt}`, ordered by first name |

Page size 1 to 100 (default 20), page from 0.

**Removing a member** is not a new endpoint: use the existing application action `POST /api/v1/providers/{providerId}/applications/{applicationId}/remove` `{version, note?}` (doc 19) with the `applicationId` of the member list. `ACCEPTED` becomes `REMOVED`, the student gets the usual application notification, and the space is closed to them at once. **Closing the space when the course ends** is archiving the course (`POST .../courses/{courseId}/archive`, doc 16).

### Member side (`/api/v1/accounts/{accountId}`, self only; an admin gets 403 as well)

| Endpoint | Answer |
|---|---|
| `GET /courses/{courseId}/announcements?page=&size=` | 200 page, pinned first, then newest |
| `GET /courses/{courseId}/announcements/{announcementId}` | 200 |
| `GET /courses/{courseId}/events?past=false&page=&size=` | 200 page, upcoming (soonest first) or past |
| `GET /courses/{courseId}/events/{eventId}` | 200 |
| `GET /events?from=&page=&size=` | 200 page: the **combined "Upcoming events"** of Kurslarım: events of **every course where the account has an `ACCEPTED` application**, soonest first, each with `courseId` and `courseName`. `from` (ISO time) defaults to now |

Leaving stays `POST /accounts/{accountId}/applications/{applicationId}/leave` (doc 19). The list of courses is `GET /accounts/{accountId}/courses` (Kurslarım, doc 19).

"Upcoming" means **not over yet**: the end time (or the start time, when there is no end) is not before the moment. An event that started an hour ago and ends in an hour is still upcoming; one that started an hour ago without an end time is past. A `courseName` is the course's current name.

### Inbox and preferences (`/api/v1/accounts/{accountId}`, any account, self only)

| Endpoint | Answer |
|---|---|
| `GET /notifications?unreadOnly=false&page=&size=` | 200 page, newest first. Row: `{id, type, payload, read, readAt, createdAt}` |
| `GET /notifications/unread-count` | 200 `{unread}` |
| `POST /notifications/{notificationId}/read` | 200 the row. Idempotent (the first `readAt` stays) |
| `POST /notifications/read-all` | 200 `{updated}` (only this account's) |
| `GET /notification-preferences` | 200 `{preferences: [{type, channel, enabled}]}`: all 7 types on `PUSH` and `EMAIL` (14 entries) |
| `PUT /notification-preferences` `{preferences: [{type, channel, enabled}]}` | 200 the full list. **Only the listed switches change**; 1 to 14 entries; the same type and channel twice is 400 `DUPLICATE_PREFERENCE` |

## Validation

| Field | Rule | Failure |
|---|---|---|
| announcement `title` | required, not blank, up to 150 (trimmed) | 400 `VALIDATION_FAILED` |
| announcement `body` | required, not blank, up to 5000 (trimmed, line breaks kept) | 400 `VALIDATION_FAILED` |
| announcement `pinned` | optional boolean | wrong type: 400 `INVALID_REQUEST` |
| event `title` | required, up to 150 | 400 `VALIDATION_FAILED` |
| event `startsAt` | required, ISO instant (`2027-06-12T10:00:00Z`). Past times are allowed (a result of last week can be posted) | 400 `VALIDATION_FAILED`; unreadable: 400 `INVALID_REQUEST` |
| event `endsAt` | optional, **not before `startsAt`** (equal is fine; the database also checks it) | 400 `EVENT_END_BEFORE_START` |
| event `place` | optional, up to 200 | 400 `VALIDATION_FAILED` |
| event `description` | optional, up to 2000 | 400 `VALIDATION_FAILED` |
| event `linkUrl` | optional, an absolute `http` or `https` address with a host, no credentials, no spaces, up to 300 (`ProviderRules.httpUrl`, the same check as the provider's links) | 400 `INVALID_URL` |
| bodies | unknown fields (`courseId`, `providerId`, `authorAccountId` ...) | 400 `INVALID_REQUEST` |

No registration for official events through Kursbul (doc 06): an event only informs and links out. There is **no optimistic locking** on announcements and events: the tables have no version column, so the last write wins (a small text edited by two managers; adding a column later is a migration).

## Notifications

Push does not exist yet. Each event writes **in-app `notification` rows** in the same transaction as the post (`CourseSpaceNotifier`):

| Event | Goes to | Type | Payload (ids only) | Email |
|---|---|---|---|---|
| New announcement | every member account (deduplicated per account, active accounts only) | `NEW_ANNOUNCEMENT` | `{courseId, announcementId}` | no (doc 06: push only) |
| New event | the same | `NEW_EVENT` | `{courseId, eventId}` | no |

- **Not backfilled:** someone who is accepted later does not get notifications for older posts (they read the list).
- Titles and bodies are **not** in the payload (they can be edited or deleted later; the client opens the announcement by id with `GET .../announcements/{announcementId}`). Adding the title is a small change if the inbox needs it.
- The staff are not told about their own posts.
- **In-app rows are written whatever the preferences say.** The preferences switch the *channels* (push later, email now).

### Preferences (`notification_preference`, doc 12)

Per account, notification type and channel (`PUSH`, `EMAIL`). **A missing row is the default: everything on, except `NEW_COURSE_MATCH`, which is opt-in and off** (doc 06). `PUT` stores a row for each switch it lists. Today the switches are read for exactly one thing:

- **Application emails respect the `EMAIL` switch** of their type (doc 19): `APPLICATION_STATUS` (confirmation, in review, accepted, rejected, removed), `TRYOUT_INVITE`, `NEW_APPLICATION` (the provider's managers). Off means the email is not sent; the in-app row is still written.
- **Security and account mail is never affected**: verification codes, password reset, the account and provider deletion codes and manager invitations do not look at the preferences at all (they are sent by `EmailSender.sendCode` / `sendProviderInvitation`, which never read the table).
- The `PUSH` switches and `NEW_ANNOUNCEMENT` / `NEW_EVENT` / `NEW_MESSAGE` are stored and returned, and wait for the push step.

## Activity log (doc 11)

`ANNOUNCEMENT_CREATED` / `_UPDATED` / `_DELETED` and `EVENT_CREATED` / `_UPDATED` / `_DELETED` (targets `ANNOUNCEMENT`, `COURSE_EVENT`; actor role `OWNER` or `STAFF`; provider scope = the course's provider). Details hold **ids, flags and counts only**: `{courseId, pinned?, notified?}`. Never a title, body, place or link. Reads and the member list are not logged.

## Rate limit

Posting is limited **per account: 60 new announcements and events per hour together** (`kursbul.rate-limit.course-space-posts-per-account-per-hour`, default 60; the in-memory limiter, so per instance like the auth limits, doc 13). The 61st answers 429 `TOO_MANY_REQUESTS` with `Retry-After`. Edits and deletes are not counted. The check runs after the course lookup and the archived check, so a refused request does not use up the quota.

## Privacy

- The **member list** holds the student's first and last name and the application id: **never the account's email, phone or id**, no guardian, health or application text. (A parent's own account data is never shown to staff.)
- Announcements and events do not show their author (`author_account_id` is stored for the log and set to null when the account is deleted).
- Everything in a space is visible only to its members and the provider's staff. Nothing is public and nothing appears in search.
- Account deletion: the notifications and preferences go with the account (cascade); the posts of a deleted staff account stay with no author.

## Error codes (new in this step)

| Status | Codes |
|---|---|
| 400 | `VALIDATION_FAILED`, `INVALID_REQUEST`, `INVALID_URL`, `EVENT_END_BEFORE_START`, `DUPLICATE_PREFERENCE` |
| 403 | `FORBIDDEN` (someone else's account or provider, an admin) |
| 404 | `COURSE_NOT_FOUND` (another provider's course, or not a member), `ANNOUNCEMENT_NOT_FOUND`, `EVENT_NOT_FOUND`, `NOTIFICATION_NOT_FOUND` |
| 409 | `COURSE_ARCHIVED` (a write on an archived course) |
| 429 | `TOO_MANY_REQUESTS` (60 posts per hour) |

## IDOR protection (doc 17 rules, applied)

1. Account routes: `@PreAuthorize("@access.isSelf(#accountId)")` (admins too: 403). Provider routes: `@PreAuthorize("@access.isProviderMember(#providerId)")`. A foreign or random id is **403 `FORBIDDEN`**.
2. Children are scoped by their parent: the staff side looks a course up with `findByIdAndProvider_Id`, an announcement or event with `findByIdAndCourse_IdAndCourse_Provider_Id`; the member side checks the account's `ACCEPTED` application to the course first and then `findByIdAndCourse_Id`; notifications use `findByIdAndAccount_Id`, `findByAccount_Id`, `countByAccount_IdAndReadAtIsNull` and an update scoped by `account.id`. A foreign id is **404**, the same as a missing one.
3. Bodies name no owner: `courseId`, `providerId`, `authorAccountId`, `accountId` are unknown fields (400). The author is the caller.
4. `IdorMatrixTest` covers every new route (11 provider routes, 11 account routes): user A on B's account id and admin 403; A's own account id with B's course id, announcement id, event id and notification id 404 (also random ids); owner1, STAFF of P1, a plain user, an admin and a member on P2's provider id 403 (and owner2 on P1); P1's id with P2's course id 404 and P1's course with P2's announcement or event id 404 (owner and STAFF); no token 401; every answer is searched for the other side's names, titles and places; the other side's announcements, events, notifications and preferences are compared before and after.

## Decisions where the docs were silent

- **Read only for students and guardians in v1** (can change, see above).
- **Admins** are refused on the provider routes and on the account routes (docs 19 rule).
- **STAFF = OWNER** in the space (both post, edit, delete, list members).
- **Archived course:** read only for staff too (409 `COURSE_ARCHIVED`), readable for members. **Unpublished (draft) course with members:** works as normal.
- **Updates** of an announcement or event are full replaces without a notification; **no version column**, last write wins.
- **`acceptedAt` of a member** is the application's `updated_at`: nothing changes an `ACCEPTED` application afterwards (the next change ends it), so it is the acceptance time. A dedicated column can come with a migration if that stops being true.
- **"Upcoming"** = not over yet (end, else start, not before now). Combined list: `from` parameter added (default now).
- **Notifications are not backfilled** and carry ids only.
- **Rate limit** 60 posts per account per hour, configurable.

## Not built

- **"New course in one of your interested branches / near you"** (`NEW_COURSE_MATCH`): nothing generates these notifications yet. The type exists in the inbox and the preference can be stored (off by default); the matching, the daily digest and the opt-in screen are for later.
- Push (APNs / FCM) and **device tokens** (the `device_token` table exists, no endpoints), so the `PUSH` switches change nothing today.
- Email for announcements and events (doc 06 says push only).
- Replies, comments and reactions (step 8 chat, or later).
- Deleting old notifications after 90 days (doc 12, needs the job step).
- Attachments and images in announcements.
