# 04: Search and Discovery

Filtering is the **most important part** of the user side. Users search **courses** (and can also browse providers), across all five course types (Spor, Sanat, Müzik, El İşi & Hobi, Eğitim).

> **Status: built (API step 5), see [doc 18](18-api-search.md)** for the endpoints, parameters, price normalisation, visibility and privacy rules. Everything in the filter table below is supported. Not built yet: images, reviews. The map view (below) is built, see [doc 18](18-api-search.md) "Courses on a map".

## Location

Two ways to search:

1. **Near me.** The user shares their device location and courses are sorted or filtered by distance ("within 5 km").
2. **Chosen place.** Without location permission, the user picks a city / district / neighbourhood from a list.

Courses with no physical location (**online**, or "to be arranged" for an individual teacher or PT) need a way to appear in results, e.g. a city-level match. Online (`location_mode = ONLINE`) is allowed for every type and every provider type (doc 16), so there is also an "Online" filter.

## Map view (decided 2026-12-05)

The same courses can be shown **as pins on a map**, with the same filters. Three ways to choose the area: around the user's point, in a district or city (the main use: "courses in my district", from the home district of the profile), or in the part of the map the user panned to (a bounding box). Size limits keep one request small, and one answer holds at most 300 pins / 1000 courses (it says when it was cut).

- **Only precise locations are on the map (decided 2026-12-05).** A pin is the venue's real point, and a course is on the map only if the provider chose to show the exact address (doc 02, Q61) and gave coordinates. Courses whose venue hides its address are **not on the map at all** (no approximate pin, no district centre); they are found in the normal list search, and the client shows them there.
- Online, "to be agreed", home-visit and outdoor courses have no point and are not on the map (they stay in the list search).
- Searching with the map is not recorded in the anonymous search statistics (doc 22): panning is not a search.

## Filters

**Any number of filters can be combined in one search** (decided 2026-11-28). Different filters combine with **AND** (branch = volleyball AND age 10 AND near me). Several values inside one multi-select combine with **OR** (branch = volleyball OR basketball).

| Filter | Type | Notes |
|---|---|---|
| **Course type** | multi-select | Spor, Sanat, Müzik, El İşi & Hobi, Eğitim. Narrows the category / branch lists. |
| **Lesson format** | choice | Birebir (one-to-one) / Grup. "Özel ders" is **not** a search alias: it is this filter (decided 2026-12-02). |
| Location / distance | near me (radius) or city / district | |
| **Online** | toggle | Courses with `location_mode = ONLINE` |
| Category | multi-select | Within the chosen type(s) |
| Branch | multi-select | Volleyball, basketball, piano, ebru, matematik, İngilizce, YKS… |
| Sub-branch | multi-select, depends on branch | Fencing → sabre / foil / épée |
| Applicant age | number | Shows courses whose age range includes this age. e.g. a parent searching for a 10-year-old. **Eğitim courses have no age range**, so they are matched by grade instead (next row). |
| **School grade** (Eğitim) | choice, 1.–12. sınıf / university | Shows Eğitim courses whose grade range includes it (or "all levels"). Age **OR** grade: a search uses whichever fits the course type (decided 2026-12-02). |
| Gender | all / male / female | **Sports only** (other types are always mixed). "Male" also shows "all genders" courses |
| Day of week | multi-select | |
| Time of day | range (e.g. after 17:00) | |
| Sessions or hours per week | range | |
| Free / paid | toggle | |
| Price range | min–max (+ billing period) | Prices with different billing periods are hard to compare. Normalise to a monthly figure? |
| Period type | all year / seasonal / fixed duration | e.g. "summer courses only" |
| Date range | | Courses running in a given period |
| Para / adapted sport | toggle | From the course's para flag (**sports only**) |
| Free trial session | toggle | |
| Applications open | toggle | |
| Tryout required | yes / no | **Sports only**: only offered when the type filter is Spor |
| Provider type | club / school / individual / municipality | |
| **Open to learners with disabilities** | toggle | Inclusive or disability-specific courses |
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
- Open: will paying providers get "featured" placement? It ties into the business model (`FEATURED_PLACEMENT` in doc 08).

## Result cards

Each result should show at a glance: course name, provider name, course type, branch / sub-branch, lesson format (birebir / grup), distance or district (or "Online"), age range (or grade range for Eğitim), gender (sports), schedule summary ("Mon/Wed 17:00"), price ("₺1,500 / month" or "Free"), "Capacity: 20" (or "No longer accepting applications"), and badges: **"Tryouts required"** (sports), **"Free trial"**, **"Inclusive"** / **"Para sport"**, **"Wheelchair accessible"**, **"Health warning"** (details on the course page).

## Technical note (for later phases)

Distance search needs geospatial queries. PostgreSQL + PostGIS (on Neon) handles this well. → Phase 2/3.
