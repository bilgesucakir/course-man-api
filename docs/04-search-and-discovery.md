# 04: Search and Discovery

Filtering is the **most important part** of the user side. Users search **courses** (and can also browse providers).

## Location

Two ways to search:

1. **Near me.** The user shares their device location and courses are sorted or filtered by distance ("within 5 km").
2. **Chosen place.** Without location permission, the user picks a city / district / neighbourhood from a list.

Courses with no physical location (online, or "to be arranged" for an individual PT) need a way to appear in results, e.g. a city-level match.

## Filters

**Any number of filters can be combined in one search** (decided 2026-11-28). Different filters combine with **AND** (branch = volleyball AND age 10 AND near me). Several values inside one multi-select combine with **OR** (branch = volleyball OR basketball).

| Filter | Type | Notes |
|---|---|---|
| Location / distance | near me (radius) or city / district | |
| Branch | multi-select | Volleyball, basketball, fencing… |
| Sub-branch | multi-select, depends on branch | Fencing → sabre / foil / épée |
| Applicant age | number | Shows courses whose age range includes this age. e.g. a parent searching for a 10-year-old. |
| Gender | all / male / female | "Male" also shows "all genders" courses |
| Day of week | multi-select | |
| Time of day | range (e.g. after 17:00) | |
| Sessions or hours per week | range | |
| Free / paid | toggle | |
| Price range | min–max (+ billing period) | Prices with different billing periods are hard to compare. Normalise to a monthly figure? |
| Period type | all year / seasonal / fixed duration | e.g. "summer courses only" |
| Date range | | Courses running in a given period |
| Para / adapted sport | toggle | From the course's para flag |
| Free trial session | toggle | |
| Applications open | toggle | |
| Tryout required | yes / no | |
| Provider type | club / school / individual | |
| **Open to athletes with disabilities** | toggle | Inclusive or disability-specific courses |
| **Disability type** | multi-select | Physical / mobility (wheelchair), visual, hearing, intellectual, autism spectrum… |
| **Disability approach** | choice | Standard / Inclusive / Disability-specific (required on every course, so this filter is complete) |
| **Wheelchair-accessible venue** | toggle | From the location's accessibility features |
| **Venue accessibility** | multi-select | Step-free access, lift, accessible toilet, accessible changing room, accessible parking. Reliable because answering is required. |
| **Equipment** | choice | No equipment needed / provided by the course / rental available |
| **No extra fees** | toggle | Only courses with no fees besides the price |
| Text search | free text | Course name, provider name |

## Sorting

- Distance (when location is shared)
- Price
- Newest
- Relevance (text search)
- Open: will paying providers get "featured" placement? It ties into the business model.

## Result cards

Each result should show at a glance: course name, provider name, branch / sub-branch, distance or district, age range, gender, schedule summary ("Mon/Wed 17:00"), price ("₺1,500 / month" or "Free"), "Capacity: 20" (or "No longer accepting applications"), and badges: **"Tryouts required"**, **"Free trial"**, **"Inclusive"** / **"Para sport"**, **"Wheelchair accessible"**, **"Health warning"** (details on the course page).

## Technical note (for later phases)

Distance search needs geospatial queries. PostgreSQL + PostGIS (available on Supabase) handles this well. → Phase 2/3.
