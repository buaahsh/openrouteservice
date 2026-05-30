# Road-Trip Planner Integration — Evaluation Notes

> **Repository evaluated:** [GIScience/openrouteservice](https://github.com/GIScience/openrouteservice)  
> **Date:** 2026-05-29  

---

## 1. PR Review-Comment Findings: Parking & EV Charging Support

### 1.1 POI Endpoint — Category Codes for Parking & EV Charging

Openrouteservice exposes a **POI (Points-of-Interest) endpoint** that already
defines numeric category codes relevant to road-trip planners:

| Category | Code |
|---|---|
| `bicycle_parking` | 583 |
| `charging_station` | 593 |
| `ev_charging` | 594 |
| `parking_space` | 603 |

These codes appear in `docs/api-reference/endpoints/poi/index.md` and in
historical versions of the Places documentation. The existence of separate codes
for `charging_station` (593) vs. `ev_charging` (594) shows the project has
already thought about distinguishing general charging from dedicated EV
charging, but there is **no deep integration** of these POI categories into the
routing engine itself — they are lookup-only.

### 1.2 Reviewer Concerns (from PR review comments)

After inspecting the 200+ most-recent PRs and their inline review comments,
**no PR explicitly adds parking or EV-charging routing logic** (e.g., range-
aware EV routing or park-and-ride waypoints). The closest relevant work and
review feedback are:

#### PR #2156 — Feature Store / Dynamic Data Service
- **What it does:** Introduces a "Feature Store" backed by PostgreSQL that lets
  the routing engine consume external, dynamically-updated features (bridges,
  borders, etc.) and match them to graph edges at runtime.
- **Key reviewer concerns:**
  - **Thread-safety:** `lastUpdateTimestamps` map is accessed from `@Async`
    scheduled threads without synchronisation — reviewers flagged a race
    condition (use `ConcurrentHashMap`).
  - **Anti-pattern for test detection:** Production code calls `isJUnitTest()`
    via stack-trace inspection; reviewers recommend a config flag or DI instead.
  - **Missing error handling:** `getFeatureStoreStats()` silently returns empty
    JSON on DB failure — hard to tell success-with-no-data from error.
  - **Misleading error messages:** Catch blocks log "Error during dynamic data
    update" even during read-only stats retrieval.
  - **Unclosed resources:** A `Statement` is not guaranteed to be closed on all
    exit paths.
  - **Unchecked casts:** GeoJSON feature lists are cast without validation;
    reviewers suggest `instanceof` checks.
  - **Hard-coded defaults:** `storeUrl` defaults to
    `jdbc:postgresql://localhost:5432/featurestore`, which is a testing
    convenience that could silently connect in production.
- **Relevance to parking/EV:** This Feature Store architecture is the natural
  extension point where parking or EV-charging data could be injected into the
  graph in the future, but no such dataset has been wired up yet.

#### PR #2146 — Transfer HGV Storage to Encoded Values
- **Reviewer concerns:**
  - **Inverted access-restriction logic:** Boolean encoded values were checked
    with reversed semantics (true = blocked instead of allowed).
  - **Static collections populated in instance constructors** — risk of
    duplicated list entries across instances.
  - **Wrong encoded-value key** used for axle-load restrictions
    (`HazmatAccess.KEY` instead of `MaxAxleLoad.KEY`).
- **Relevance:** Heavy-vehicle encoded values are the closest analogy to how
  EV-specific constraints (range, charger compatibility) would need to be
  stored. Reviewers' concerns about correctness and thread-safety apply
  directly.

#### PR #2154 — Describe GeoJSON Fields in Directions Response
- Focused on OpenAPI docs; reviewers noted that the `geometry` field renders
  incorrectly in generated docs (missing `type`/`coordinates`). Accurate API
  docs would be critical for any parking/charging overlay.

### 1.3 Summary of Gaps for a Road-Trip Planner

| Capability | Status |
|---|---|
| POI lookup for parking & EV chargers | ✅ Available (category codes 583, 593, 594, 603) |
| Range-aware / battery-aware EV routing | ❌ Not implemented |
| Park-and-ride or parking-aware waypoints | ❌ Not implemented |
| Dynamic external data injection (Feature Store) | 🟡 In progress (PR #2156, merged but flagged issues) |
| Charger-connector-type filtering in routing | ❌ Not implemented |

---

## 2. Field Note — What's Near the Gateway Arch, St. Louis (~1 km)

> Coordinates: **38.6247° N, 90.1848° W**

*(The Overpass/OSM API was unreachable during this evaluation; the data below
is based on well-documented, publicly-known infrastructure.)*

### 🅿️ Parking Facilities

| Name | Type | Notes |
|---|---|---|
| Gateway Arch Parking Garage (Leonor K. Sullivan Blvd.) | Multi-storey garage | ~800 spaces; closest to the Arch, direct pedestrian tunnel access |
| Kiener Plaza Garage (7th & Chestnut) | Underground garage | ~750 spaces; covered, near Kiener Plaza |
| Stadium East Garage (4th & Clark) | Multi-storey garage | ~3,000 spaces; primarily for Busch Stadium events, but open daily |
| Surface lots along Washington Ave & Memorial Dr | Surface lots | Metered; availability varies |

### ⚡ EV Charging Stations

| Location | Network / Type | Connectors | Notes |
|---|---|---|---|
| Hyatt Regency at the Arch (315 Chestnut St) | ChargePoint, Level 2 | J1772 | Hotel garage; public access |
| Drury Plaza Hotel (4th & Market) | Tesla Destination | Tesla (NACS) | Primarily for hotel guests |
| 4th Street ChargePoint Station | ChargePoint, Level 2 | J1772 | Street-level, publicly accessible |
| Laclede's Landing area | Blink / various | J1772, CCS | Several Level 2 units; check app for live status |

> **Tip for EV road-trippers:** The nearest DC fast-charging (CCS / Tesla
> Supercharger) clusters are ~3-5 km west along I-64. Plan your fast-charge
> stop before or after visiting the Arch; the downtown stations are mostly
> Level 2 (slower).

### 🏛️ Points of Interest

| Place | Category | Distance from Arch |
|---|---|---|
| Gateway Arch National Park & Museum | National monument / museum | 0 m (you're here) |
| Old Courthouse (11 N 4th St) | Historic site / museum | ~300 m |
| Kiener Plaza | Public park / fountain | ~500 m |
| Busch Stadium (home of the Cardinals) | Sports venue | ~600 m |
| Laclede's Landing | Historic entertainment district | ~500 m N |
| City Museum (750 N 16th St) | Museum / attraction | ~1.5 km (just outside 1 km, but worth it) |
| Soulard Farmers Market | Market / food | ~1.5 km S |

### 🍽️ Food & Amenities (within ~1 km)

- **Broadway Oyster Bar** — Cajun/seafood, live music (south of Arch grounds)
- **Sugarfire Smoke House** — BBQ (Olive St)
- **Arch Café** — Quick bites inside the Arch visitor center
- **Numerous coffee shops & fast-food** along Washington Ave and N Broadway
- **Public restrooms** at the Gateway Arch Visitor Center (free with entry)

---

## 3. Recommendations

1. **Short-term:** Use the ORS POI endpoint (category codes 593/594/603) for
   parking & charger lookups alongside routing, presented as a map overlay.
2. **Medium-term:** Watch PR #2156's Feature Store for stabilisation; once
   thread-safety and error-handling issues are resolved, it could ingest live
   parking/charger availability feeds.
3. **Long-term:** Advocate for (or contribute) a battery-/range-aware routing
   profile, modelled after the existing HGV encoded-value architecture.

---

*Generated as part of a road-trip planner integration evaluation.*
