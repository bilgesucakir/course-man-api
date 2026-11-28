# 05: Applications

## Flow

```
User opens a course page
  → taps "Apply"
  → fills in the application form
  → submits
      → provider gets a notification: "New application"
      → user gets confirmation (in-app + email)
  → provider reviews (manually)
      → (tryout courses) invites to tryout → result
      → accepts → athlete gets access to the course space
      → rejects
  → user is notified (push + email) on every status change
```

Accepting is **always a manual decision by the provider**. No application fee: applying is free for users.

## Statuses (decided 2026-11-28)

| Status | Turkish (UI, draft) | Meaning | Set by |
|---|---|---|---|
| `SUBMITTED` | Henüz incelenmedi | Submitted, not looked at yet | system |
| `IN_REVIEW` | İnceleniyor | The provider is reviewing it | provider |
| `TRYOUT_PENDING` | Seçmeler bekleniyor | **Only for courses with tryouts.** Invited to the tryout, result pending. | provider |
| `ACCEPTED` | Kabul edildi | Accepted, so the athlete is registered. **No separate "registered" step.** | provider |
| `REJECTED` | Reddedildi | Not accepted (optional reason) | provider |
| `WITHDRAWN` | Geri çekildi | The user withdrew it **before a decision** | user |
| `LEFT` | Kurstan ayrıldı | The athlete **left the course** after being accepted | user |
| `REMOVED` | Kurstan çıkarıldı | The provider **removed the athlete** from the course after acceptance (optional reason) | provider |

### Courses without tryouts
```
SUBMITTED → IN_REVIEW → ACCEPTED → LEFT (user) / REMOVED (provider)
     │           └──→ REJECTED
     └──────────────→ REJECTED
```

### Courses with tryouts (seçmeler)
```
SUBMITTED → IN_REVIEW → TRYOUT_PENDING ──(tryout result)──→ ACCEPTED → LEFT / REMOVED
                │              └─────────────────────────→ REJECTED
                └──→ REJECTED (before the tryout, e.g. age doesn't fit)
```

**Rules enforced by the API:**
- `TRYOUT_PENDING` exists **only** for courses with "tryout required = yes". Otherwise the API rejects it, and the provider UI doesn't offer it.
- For tryout courses, `ACCEPTED` is only reachable from `TRYOUT_PENDING`, so nobody skips the tryout.
- `REJECTED` is possible at any step before acceptance. The reason is **optional**: the provider can pick a common one (didn't attend the tryout, age doesn't fit, tryout result, course full), write their own, or give none. Not attending the tryout = `REJECTED` with that reason.
- **Withdraw** (`WITHDRAWN`): only from `SUBMITTED`, `IN_REVIEW` or `TRYOUT_PENDING`.
- **Leave course** (`LEFT`, by the user) and **remove from course** (`REMOVED`, by the provider, optional reason): only from `ACCEPTED`. Both end access to the course space.
- **No waitlist.** When a course isn't accepting applications, the user can contact the provider directly.

## Tryout information shown to the user (decided 2026-11-28)

- Tryout details (date, time, place, what to bring) are **entered on the application** by the provider when moving it to `TRYOUT_PENDING`. The applicant is notified with them.
- They are shown to the user **only while the application is `TRYOUT_PENDING`**, in its detail view (Başvurularım), e.g. *"Seçmeler bekleniyor: 14 Dec, 10:00, Kadıköy Spor Salonu. Bring sports shoes."*
- They are **not** shown on the public course page, before applying, or after the application is accepted or rejected. The course page only shows the "Tryouts required" badge.

## User area (decided 2026-11-28)

The user's profile has separate tabs:
- **Profilim** (my profile): account details, notification settings, delete account
- **Başvurularım** (my applications): every application and its status. Withdraw is available while it's pending, and tryout details are shown while it's `TRYOUT_PENDING`.
- **Kurslarım** (my courses): courses where the application is `ACCEPTED`, with links to each course space, a "leave course" action, and a combined **Upcoming events** list across all these courses
- (more tabs later as needed)

## Rules

- One active application per applicant per course (no duplicates).
- The provider sees the full form data **only for applications to its own courses**.
- When the provider has switched "accepting applications" off, the Apply button is disabled.
- Capacity isn't counted automatically. The provider switches applications off by hand when the course is full.

## Notifications for applications

| Event | Who gets it | Channel |
|---|---|---|
| New application | Provider managers | push + email (+ web) |
| Status changed | Applying user | push + email |
| Invited to tryout (with date / place) | Applying user | push + email |
| Tryout reminder (e.g. the day before) | Applying user | push (suggestion) |
| Application withdrawn | Provider managers | push / in-app |
| Athlete left the course | Provider managers | push / in-app |
| Removed from the course | The user | push + email |
