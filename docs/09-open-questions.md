# 09: Open Questions

Decisions still to make. Each question has a **fixed id (Q1, Q2…)** that never changes, so answers can refer to it safely. Bullets, not numbered lists, because Markdown viewers renumber those. ✅ = decided, ⏸ = deferred. All dates are 2026-11-28 unless noted.

## Still open

- **Organizations (maybe later, noted 2026-12-03):** the owner may add "organizations". Not designed yet. To clarify: a group above several providers (e.g. a federation or a chain with several branches, each its own provider), or a new provider type (association / foundation, *dernek / vakıf*)? Today one manager account = one provider (Q-DM1), so an organization layer would need its own table and permissions.

### Provider membership (üyelik), open points (noted 2026-12-03)

Decisions so far are under "Decided in this round" (Q50–Q53, Q55). Still open:

- **Q54. Plan split:** the proposed Bireysel / Kurum feature table (Q53) is a draft. Confirm the limits (e.g. 5 active courses for Bireysel) and what is included vs a paid extra (featured placement).
- **Q56. Free period:** how long (e.g. 3 months), for whom (every new provider, or the first N "founding" providers), and what happens when it ends without payment (courses go unpublished, data kept).
- **Q57. Municipalities:** free, or a contract plan switched on by an admin (they can't buy through app stores).
- **Q58. Owner change:** the membership belongs to the provider but is paid by one person's store account. What happens when ownership is handed over or the payer leaves.
- **Q59. Apple's organisation exception:** Apple allows outside payment for software sold directly to organisations (guideline 3.1.3(c)). Kurum memberships *might* qualify; Apple decides at review. Check before relying on it.

### Open since the five course types (noted 2026-12-03)

Written for sports first; these were **not decided** for the other types, so the docs keep the sports rule and this list asks.

- **Q45. Disability approach for Eğitim:** today every course must pick Standard / Inclusive / Disability-specific (doc 02, built in doc 16), the same for all types. Should this stay required for *Eğitim* (school lessons, exam prep), and does the filter make sense there?
- **Q46. Applicant grade for Eğitim:** an Eğitim course has a grade range instead of an age range. How does the application form get the applicant's grade (a field on the form, or computed), and is a mismatch a hard block like age (Q20)? Docs 03 and 04.
- **Q47. Reviews and one-to-one lessons:** the review rules (doc 02, "accepted users only", asked after 1 month) were written for sports groups. Do they stay the same for *birebir* lessons and the other types (e.g. a provider with a single student)?
- **Q48. Course space and one-to-one lessons:** announcements and events (doc 06) were written for groups. Do they apply to *birebir* courses and to the non-sport types, or only to `GROUP` courses?
- **Q49. Health report required, non-sport:** "sports only" is the working rule and the API enforces it, but the owner said "to confirm" ([research/course-types.md](research/course-types.md)).

## Decided in this round

- ✅ **Q60. Provider contact on public pages (decided 2026-12-03):** the provider's own `phone` and `email` are **public** on the provider page and in the provider block of the course page (cards carry none). Never a manager's or user's account data. The UI labels them as public contact details. Built in API step 5 (V12 follow-up, doc 18).
- ✅ **Q61. Venue address and map (decided 2026-12-03):** the venue's place down to the **neighbourhood is mandatory**; street address and coordinates are **optional** (coordinates fall back to the district centre). A per-venue **`show_exact_address`** switch (default off; needs an address, else `ADDRESS_REQUIRED`) decides whether label, address and coordinates appear in public outputs. Distance stays rounded to 0.1 km. V12, docs 15 and 18.
- ✅ **Q62. Provider status (decided 2026-12-03):** a `provider.active` boolean (default true) is ANDed with "has an ACTIVE manager" in public visibility; admins set it later (step 9), providers see it read-only. A richer status (pending / suspended) can replace it if needed. V12.
- ✅ **Product name (decided 2026-12-03):** Kursbul. Domain `kursbul.app` (Cloudflare Registrar).
- ✅ **Q50. Free period (decided 2026-12-03):** providers start with a free period, so supply can grow before users arrive. Length and rules: Q56.
- ✅ **Q51. Web for everyone (decided 2026-12-03):** the web app serves users too, not only providers: at least public course / provider pages and search, so Google finds courses and links shared on WhatsApp open without an app.
- ✅ **Q52. Web for all providers (decided 2026-12-03):** every provider can use the web panel, whatever the plan. Plans differ by **features and limits** (checked on the server through `plan_entitlement`), never by platform: the server cannot reliably tell a web request from an app request, so "web only for the expensive plan" could not be enforced.
- ✅ **Q53. Two paid plans, draft (2026-12-03):** **Bireysel** (individual tutor / coach) and **Kurum** (club, school, dershane, studio); default by provider type (`INDIVIDUAL` → Bireysel, `CLUB` / `SCHOOL` → Kurum), upgrade possible. Draft split:

  | Feature (key) | Bireysel | Kurum |
  |---|---|---|
  | Provider page, courses, applications, chat | ✅ | ✅ |
  | `MAX_COURSES` (active) | limited, e.g. 5 | unlimited |
  | `MAX_MANAGERS` | 1 (owner) | owner + staff, e.g. 10 |
  | Locations | 1 venue + service areas | several branches |
  | Announcements | ✅ | ✅ |
  | `COURSE_SPACE_EVENTS` | – or limited | ✅ |
  | Basic stats (views, applications) | ✅ | ✅ |
  | `STATS_FUNNEL`, `STATS_DEMAND_INSIGHTS` | – | ✅ |
  | `EXPORT_EXCEL`, `REPORT_PDF` | – | ✅ |
  | `FEATURED_PLACEMENT` | paid extra | included or paid extra |

  **Paywall rule:** a provider can sign up, build the provider page and prepare courses as drafts for free; **publishing** (and receiving applications) needs an active membership or the free period. On the web this is a screen "To publish, get your membership" with App Store / Google Play buttons (and a QR code on desktop). Users never see it: users never pay.
- ✅ **Q55. Where the membership is sold:** **only in the app** (App Store + Google Play, decided 2026-12-03); the web shows "get your membership in the app". Reason: the owner plans to use the GVK mükerrer 20/B income tax exemption for mobile app developers, which covers earnings through app stores (exemption certificate from the tax office, a separate bank account, 15% withholding as final tax; 2026 limit reported as 5.3 million TL). Web sales through a payment provider are most likely **outside** that exemption and would need a registered business; confirm with an accountant before adding them. No web sales.

- ✅ **Q6b. Events:** a combined "Upcoming events" list in Kurslarım, across all the user's courses.
- ✅ **Q4b. Manager levels:** the owner edits everything. Staff can add, edit and delete courses (and handle their applications, spaces and chats).
- ✅ **Q5b. Chat:** a provider can start a chat only with users who applied to its courses.
- ✅ **Q13b. Missing branch:** "Other" + typed by hand, used immediately, found by text search.
- ✅ **Q25b. Retention:** 2 years (see Q25c).
- ✅ **Q25c. Rejected / withdrawn applications** stay visible to the user, then are **deleted 2 years after their final status** (confirmed 2026-11-30; nightly job).
- ✅ **Q28. Android:** Kotlin + Jetpack Compose.

## Product

- ⏸ **Q2. Provider pricing / payments:** prices still deferred. Direction decided 2026-12-03 (Q50–Q53): free period first, then Bireysel / Kurum memberships bought in the App Store / Google Play (only in the app: Q55). Feature gating per plan is built in from the start (doc 08).
- ✅ **Q1. Mobile apps:** one app per platform. The account type decides the experience.
- ✅ **Q3. Guests:** no. Search and all pages need login. (⚠️ Risks: App Store guideline 5.1.1, and no Google indexing.)
- ✅ **Q4. Roles:** one account is either a user or a provider manager. A provider can have several managers (levels: see Q4b).
- ✅ **Q5. In-app chat:** in the first release (doc 06).
- ✅ **Q6. Events:** a tab inside each course space, with no public events page.
- ✅ **Q7. Interested branches:** used for notifications, plus "a course near you opened".
- ✅ **Q8. Name:** Kursbul (domain `kursbul.app`).
- ✅ **Q9. Moderation:** none. Providers and courses publish immediately, and the admin handles reports.
- ✅ **Q10. Reviews / ratings:** yes, asked from users who were accepted to the course (doc 02).
- ✅ **Q35. Scope:** **one first release, no MVP / v1.1 split.** Only billing / prices are deferred (doc 08).
- ✅ **Q40. Report format:** Excel for data, PDF for the summary, no Word.
- ✅ **Q41. Provider stats:** course-level numbers plus funnel and demand insights, all in the first release (doc 10).
- ✅ **Q42. Stats and pricing:** every provider pays, users never pay. Plans come later.
- ✅ **Q43. Activity log retention:** 2 years. (Interpreted from your answer "15: 2 year can be ok". Tell me if that was meant for something else.)

## Provider and course

- ✅ **Q11. Age bands / time slots:** separate courses, no groups. "Duplicate course" in the UI.
- ✅ **Q12. Capacity:** only the total is shown. The provider closes applications by hand.
- ✅ **Q13. Branch list:** mainly fixed, with exceptions (see Q13b). Five course types: type → category → branch → sub-branch (decided 2026-12-02, [research/course-types.md](research/course-types.md)).
- ✅ **Q50. Non-sport type rules (decided 2026-12-02):** height / weight, tryout and gender are sports only; health warnings optional for all; Eğitim uses grade ranges; online allowed for all. Lesson format `ONE_TO_ONE` / `GROUP` for every type. Built in doc 16.
- ✅ **Q14. Course contact:** always the provider's.
- ✅ **Q15. Locations:** required for clubs, schools and municipalities. Individuals without a venue give a service area.
- ✅ **Q31. Para sports:** a "para / adapted" flag on the course.
- ✅ **Q32. Disability types:** a fixed enum, fine-tuned later.
- ✅ **Q36. Disability approach (course level):** Standard / Inclusive / Disability-specific, with "both" only at provider level.
- ✅ **Q37. Extra accessibility ideas:** **none added** (photos of accessible features, sensory info, contact preference, discounts, federation links, report-wrong-info button: all no). Kept: free trial flag, municipality provider type.
- ✅ **Q34. Public transport:** approach approved (OpenStreetMap + city feeds, confirmed by the provider), in the first release.

## Applications

- ✅ **Q16. Statuses:** `SUBMITTED → IN_REVIEW → (TRYOUT_PENDING, sports only) → ACCEPTED / REJECTED`, plus `WITHDRAWN`, `LEFT`, `REMOVED`.
- ✅ **Q17.** No withdrawing after acceptance. Instead: leave the course (`LEFT`), or be removed by the provider (`REMOVED`).
- ✅ **Q18.** No waitlist.
- ✅ **Q19. Custom questions:** no. Use the notes field.
- ✅ **Q20.** Age and gender mismatches block the application (gender only matters for sports; Eğitim uses grade, see Q46).
- ✅ **Q21.** No saved applicant profiles.
- ✅ **Q33. Support needs:** a yes/no question with a text box, plus a separate notes field.
- ✅ **Q38.** Rejecting before the tryout is allowed. The reason is optional. No-show = rejected with a reason.

## Privacy and data

- ✅ **Q22. Height and weight:** on the form for **SPORTS courses only** (always for sports, decided 2026-11-28; not asked for the other four types, decided 2026-12-02). ⚠️ KVKK legal check needed.
- ✅ **Q23. Provider deleted:** its courses' applications are deleted too, and users are notified.
- ✅ **Q24. Minimum account age:** 18+.
- ✅ **Q25. Old applications:** rejected / withdrawn applications are auto-deleted (period: Q25b).

## Technical

- ✅ **Q26. Database:** PostgreSQL + PostGIS on **Neon** (Free for test, Launch for prod), decided 2026-11-29. Replaces the earlier Supabase choice (doc 08 has the cost comparison).
- ✅ **Q27. Auth:** Spring Security + JWT; email + password, Google, Apple.
- ✅ **Q29. First client after the API:** the provider web app.
- ✅ **Q30. Pilot clubs:** none yet.
- ✅ **Q39. Environments:** local + test now, prod before real users.
- ✅ **Q44. Image storage:** Cloudflare R2, with separate Kursbul buckets.
