# 02: Provider and Course

A **provider** has one public page. Under it sit several **course** pages. In Turkish "kurs" can mean either one, so the two are always kept separate in this project.

```
Provider (club / school / individual / municipality)
 ├── Location(s)
 ├── Course A: Volleyball, ages 8–12, girls, Mon/Wed 17:00–18:30
 ├── Course B: Volleyball, ages 13–17, girls, Tue/Thu 18:00–19:30
 └── Course C: Summer camp, mixed, 2 weeks in July
```

> These are **requirements** (what has to be captured), not a database schema.
> **Required** = enforced by the API. Everything else is optional.

### One course per age band / time slot (decided 2026-11-28)

The same activity for a different **age band, gender, time slot, price or fee** is a **separate course**. A "course + groups" model was considered and dropped: groups would end up carrying almost every course field (schedule, price, fees…), so a separate entity adds complexity for little gain.

To avoid retyping, the provider UI offers **"Duplicate course"**: copy an existing course, then change the age range, schedule and so on. (Suggestion.)

---

## Provider

| Field | Required | Notes |
|---|---|---|
| Name | ✅ | |
| Provider type | ✅ | **Club / school / individual instructor / municipality (*belediye*) or public centre**. "School" (`SCHOOL`) covers sports schools **and** music and art schools, course centres and *dershane*s (decided 2026-12-02: one type, not a new one per kind). The type decides some validation rules (see "Rules per provider type"). |
| Description / about | | Free text |
| Logo | optional | Asked for at sign-up, not enforced |
| Photos | optional | Gallery of the venue, training sessions… |
| Branches offered | | Can be several. Could also be derived from its courses. |
| Primary location | depends on type | Required for clubs, schools and municipalities. Optional for individuals. |
| Other locations | | A provider can have **several locations / venues** |
| Service area | depends on type | **Required for individuals without a venue:** city + one or more districts, so they still appear in location search (decided 2026-11-28) |
| Phone | ⚠️ **phone OR email required** | At least one has to be given. Both are allowed. |
| Email | ⚠️ **phone OR email required** | |
| Website | | |
| Social media links | | (suggestion) |
| Founders / key people | | Names and contact details, **optional**, only if they want to share them |
| General working hours | | e.g. 09:00–17:00. Separate from each course's own schedule. |
| Age range served | | General range for the provider, e.g. 6–18, or 18–90 for a PT. Each course has its own range as well. |
| Activities organised | | Free text or a list: sports camps, tournaments, trips… |
| Number of active athletes | | Self-reported number ("120 active athletes") |
| Works with athletes with disabilities | optional | See "Disability and accessibility" below |

**Contact is always the provider's** (decided 2026-11-28). Courses don't have their own contact details. The course page shows the provider's phone / email.

### Managers and permissions (decided 2026-11-28)

A provider can have several managers, with **two levels** (confirmed 2026-11-28):
- **Owner:** can edit **everything**: the provider page, locations, all courses, managers (add / remove / change level), and delete the provider.
- **Staff:** can **add, edit and delete courses**, and work with those courses' applications, course spaces and chats. Staff can't edit the provider page or locations, manage managers, or delete the provider.

### Disability and accessibility (provider level)

A **focus area** of the product: families of children with disabilities have an even harder time finding suitable courses. Everything at provider level is **optional**, but the UI should encourage filling it in.

| Field | Notes |
|---|---|
| Works with athletes with disabilities | Yes / no |
| Approach | **Inclusive**, **disability-specific**, or **both** (a provider can run both kinds of course) |
| Disability types supported | Multi-select from the fixed list (see "Disability types") |
| Staff experience | Free text, e.g. "Two coaches trained in adapted physical activity" |
| Notes | Free text |

### Rules per provider type (decided 2026-11-28)

Kept as a small, explicit **rule set per type**, so adding a type later only means adding a column.

| Rule | Club | Sports school | Municipality / public | Individual |
|---|---|---|---|---|
| Primary location (venue address) | ✅ required | ✅ required | ✅ required | optional |
| "Where it happens" options without an address | | | | ✅ allowed: **at the client's home / chosen place**, **outdoors (park, beach…)**, **online**, **to be agreed** |
| Service area (city + districts) | | | | ✅ required if no venue address |
| Phone or email (at least one) | ✅ | ✅ | ✅ | ✅ |
| Founders / key people | optional | optional | n/a | n/a (the provider *is* the person) |
| Active athlete count | optional | optional | optional | optional |

---

## Location

A provider can have several. Each course takes place at one of them (or, for individuals, at one of the "no address" options).

| Field | Required | Notes |
|---|---|---|
| Name / label | | e.g. "Kadıköy branch", "X Sports Hall" |
| Address | ✅ | |
| City / district | ✅ | Needed for search without GPS |
| Coordinates (lat/lng) | ✅ (for "near me") | Picked on a map or geocoded from the address |
| Is primary | | One location can be marked primary |
| **Accessibility features** | ✅ **answering is required** | See "Venue accessibility" below |
| **Nearby public transport** | | e.g. "M4 Kozyatağı (350 m) · 500T bus (120 m) · Vapur Kadıköy pier (800 m)", with a wheelchair flag per stop where known. Suggested automatically (OpenStreetMap + city transit feeds), then confirmed or edited by the provider. See [research/public-transport-data.md](research/public-transport-data.md). Approved for the first release. |

### Venue accessibility (decided 2026-11-28)

**Having** a feature is not required. **Answering** about every feature is required, so families never see "unknown". This applies to every physical location. It doesn't apply to "at your home / outdoors / online / to be agreed".

| Question (each: **Yes / No**, required) | Notes |
|---|---|
| Step-free entrance / wheelchair access | Ramp or level entrance |
| Lift (or "everything on one floor") | Training area reachable without stairs |
| Accessible toilet | |
| Accessible changing room / shower | |
| Accessible parking | Reserved spaces near the entrance |
| Other accessibility measures | Optional free text, e.g. "tactile paths", "hearing loop", "quiet room" |

The list can grow. Each new item follows the same rule: answering is required, having it is not.

---

## Branches

- **Mainly a fixed list** managed by us (branch → sub-branches, e.g. Fencing → sabre, foil, épée), so filtering stays reliable. **Exceptions (decided 2026-11-28):** if a branch is missing, the provider picks **"Other"** and **types the branch name by hand**. It's used straight away (no approval, consistent with no moderation). Hand-entered branches are found by **text search**. The admin can later add a frequently used one to the fixed list.
- **Para sports use a "para / adapted" flag** on the course, not separate branches (decided 2026-11-28). Wheelchair basketball = branch *Basketball* + para flag. This keeps the branch list short and lets search show "Basketball" courses with or without para.

## Disability types

A fixed list (**enum**), fine-tuned later (decided 2026-11-28). Draft:
- Physical / mobility (incl. wheelchair users)
- Visual
- Hearing
- Intellectual
- Autism spectrum
- Other (free text)

---

## Course

One concrete offering (see "One course per age band" above).

### Basic info

| Field | Required | Notes |
|---|---|---|
| Name / title | ✅ | |
| Description | | |
| Branch | ✅ | From the branch list |
| Sub-branch(es) | | Can be several |
| Para / adapted sport | ✅ (yes/no) | The para flag. Yes e.g. for wheelchair basketball, sitting volleyball, goalball. |
| Location | ✅ | One of the provider's locations, or a "no address" option (individuals) |
| Number of instructors | | |
| Instructor names | | (suggestion) |

### Audience

| Field | Required | Notes |
|---|---|---|
| Gender | ✅ | All / male / female. Many sports have separate leagues by gender. |
| Age range | ✅ | **Min and max**, e.g. 8–12 and 13–17. The max can be left open ("18+"). Age bands matter: an 8-year-old and a 15-year-old can't train at the same level, and many branches have age-based leagues. |
| Level | | (suggestion) beginner / intermediate / advanced |
| Tryout / selection required | ✅ | Yes / no. Tryout courses show a "Tryouts required" badge and use the `TRYOUT_PENDING` status (doc 05). **Tryout details (date, time, place) are entered per application**, not on the course, and only the applicant sees them while waiting for the tryout. |
| Free trial session | | Yes / no (decided 2026-11-28). Shows a "Free trial" badge. Especially helpful for families of children with disabilities who want to visit first. |

### Disability, health and suitability

| Field | Required | Notes |
|---|---|---|
| **Disability approach** | ✅ **pick one of 3** | **Standard** (not adapted) / **Inclusive** (mixed groups) / **Disability-specific** (only for athletes with disabilities) |
| Disability types supported | ✅ **if Inclusive or Disability-specific** | **Multiple choice** from the disability types list. At least one. |
| Adaptations / equipment | | Free text, e.g. "Sports wheelchairs available", "Sign language instructor" |
| Companion allowed | | Can a parent or carer attend the sessions? |
| **Health warnings / exclusions** | optional, **shown prominently** | e.g. "Not suitable for people with heart conditions". Shown on the course page **and on the application form**. |
| Health report required | | Yes / no. **Information only:** Courseman never asks for, uploads or stores the report. The provider and the family handle it outside the app. |

Health warnings are **informational**. Courseman doesn't verify them or check the applicant's health.

### Time and schedule

| Field | Required | Notes |
|---|---|---|
| Period type | ✅ | All year / seasonal (e.g. summer) / fixed duration (e.g. 2 weeks) |
| Start / end dates | | Needed for seasonal and fixed-duration courses |
| Weekly schedule | ✅ | **Schedule table**: day of week + start time + end time, one row per session |
| Sessions per week | | Derived from the schedule |
| Hours per week | | Derived from the schedule |

The provider's working hours and the course's hours are **separate**.

### Price

| Field | Required | Notes |
|---|---|---|
| Free? | ✅ | |
| Amount | if not free | |
| Currency | | Default TRY |
| Billing period | if not free | One-time / per month / per term / per year / per session |
| Price notes | | e.g. "Sibling discount" |

### Equipment (all required)

| Question | Required | Answers |
|---|---|---|
| Is equipment needed? | ✅ | **No extra equipment needed** / **Yes** |
| If yes, how is it provided? | ✅ if yes | **Provided by the course** / **Athlete must buy it** / **Athlete can rent it** (more than one allowed) |
| What equipment | ✅ if buy or rent | e.g. "Fencing mask, glove, foil" |
| Approx. cost to buy / rent | optional | e.g. "≈ ₺3,000 to buy" |

### Other fees

| Question | Required | Answers |
|---|---|---|
| Are there fees besides the course price? | ✅ | **No** / **Yes** |
| If yes, list them | ✅ if yes | **Names only, no amounts.** e.g. registration, licence (*lisans*), insurance, uniform / kit, exam / belt fees, tournament / travel fees |

The course page shows the price and, under it, "Other fees: registration, licence, insurance".

### Capacity and applications (decided 2026-11-28)

We can't know every enrolment (many athletes join outside the app), so **places are not counted automatically**.

| Field | Required | Notes |
|---|---|---|
| Capacity | | Total places, shown as **"Capacity: 20"**. No "remaining" number is shown. |
| Accepting applications | ✅ | On / off, set **by hand by the provider**. When the course is full (or the season has started), the provider switches it off and the page shows **"No longer accepting applications"**. |

### Reviews and ratings (decided 2026-11-28)

Users are asked for reviews.
- **Who can review:** only users whose application to the course was **accepted** (or who left the course afterwards). This stops fake reviews.
- **When:** the app asks after some time in the course (e.g. 1 month after acceptance) and when a user leaves the course.
- **What:** 1–5 stars plus an optional comment. One review per user per course, which they can edit later.
- Shown on the course page and as an average on the provider page.
- **The provider can reply** publicly, once per review (suggestion).
- **Report:** a provider or user can report a review to the admin. There's no approval step before reviews appear, consistent with no moderation for listings.
- KVKK: the reviewer's display name is shown as first name + initial (e.g. "Ayşe K.").

### Course page

- Shows all of the above.
- Has an **Apply** button (disabled when not accepting applications). See doc 05.
- Has **Contact** buttons with the provider's phone / email.
- Links back to the provider page.

---

## Field placement summary

| Information | Provider | Course |
|---|---|---|
| Name, description | ✅ | ✅ |
| Contact (phone/email) | ✅ required (one of them) | (always the provider's) |
| Website, social links | ✅ | |
| Founders / key people | ✅ | |
| Managers (owner / staff) | ✅ | |
| Locations, venue accessibility, transport | ✅ (list) | ✅ (picks one) |
| Service area (individuals without a venue) | ✅ | |
| Branches | ✅ (overall) | ✅ (branch + sub-branches + para flag) |
| Age range | ✅ (general) | ✅ (specific, required) |
| Hours | ✅ working hours | ✅ weekly schedule table |
| Gender | | ✅ |
| Price, equipment, other fees | | ✅ |
| Capacity, accepting applications | | ✅ |
| Period (summer / 2 weeks / all year) | | ✅ |
| Tryout required, free trial | | ✅ |
| Instructor count | | ✅ |
| Disability approach + types | ✅ (general, optional) | ✅ (**required**) |
| Health warnings, health report required | | ✅ |
| Activities organised, active athlete count | ✅ | |
