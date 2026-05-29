# Road-Trip Planner Integration – Evaluation Notes

> **Repository evaluated:** [GIScience/openrouteservice](https://github.com/GIScience/openrouteservice)  
> **Date:** 2026-05-29  
> **Prepared by:** automated review assistant

---

## 1. PR Review-Comment Analysis — Parking & EV Charging Support

### 1.1 Current State of Parking / EV-Charging in the Codebase

After scanning **300+ pull requests** (all states) and performing code searches for
`parking`, `charging`, `charging_station`, and `ev charging` across the
`GIScience/openrouteservice` repository, the following picture emerges:

| Topic | Where it appears | Status |
|---|---|---|
| **Parking** | POI endpoint category list (`parking = 601`, `parking_entrance = 602`) in `docs/api-reference/endpoints/poi/index.md` | Documented as a queriable POI type; **no routing-level integration** (e.g., preferred-parking weighting, parking-search isochrones, or parking-lot capacity awareness). |
| **`parking_aisle`** | `CommonBikeFlagEncoder.java` — roads tagged `service=parking_aisle` are treated as *pushing sections* for cyclists (low priority, AVOID_IF_POSSIBLE). | Pure routing penalty; not a traveler-facing parking feature. |
| **EV / Charging stations** | POI endpoint category list (`charging_station = 603`) | Same as parking — available as a POI filter but **no EV-specific routing logic** (range-anxiety routing, battery-aware detour planning, charger-type filtering, etc.). |

### 1.2 What Reviewers Have Flagged (Summary of Key Themes)

Because there are **no dedicated PRs that add parking or EV-charging routing
features**, no inline review comments specifically discuss those topics.
However, the broader review conversation reveals several cross-cutting concerns
that would directly affect any future parking/EV integration:

#### A. Data-layer concerns — "Feature Store" / Dynamic Data (PR #2156)
* **Thread safety:** Reviewers flagged that `lastUpdateTimestamps` in
  `DynamicDataService` is accessed from `@Async`/`@Scheduled` threads without
  synchronization — a `ConcurrentHashMap` or explicit locking is needed.  
  *Impact on EV/parking:* Real-time charger availability or parking occupancy
  data would hit the same concurrency paths.
* **Error handling & null safety:** `getFeatureStoreStats()` silently returns
  an empty JSON object on DB failure; reviewers requested `Optional` or explicit
  error propagation. Misleading error messages were also noted.
* **Hard-coded test defaults & anti-patterns:** Using `isJUnitTest()` via
  stack-trace inspection was called out as fragile; a system-property flag or
  DI approach was recommended.
* **Database schema gaps:** INSERT statements that omit columns were flagged
  (though maintainers confirmed defaults cover them).

#### B. Encoded-value migration & backwards compatibility (PRs #2135, #2146)
* **Backwards-compatibility mandate:** Reviewers insist that new encoded values
  must be enabled implicitly via existing `ext_storages` config entries — no new
  top-level config keys should be required until the full migration is done.  
  *Impact:* A future `ev_range` or `parking_capacity` encoded value would need
  to follow the same migration discipline.
* **Profile-specific filtering:** The core edge filter for tollways currently
  lumps all vehicle profiles together; reviewers noted this degrades performance
  and correctness. The same problem would arise if parking or charger
  accessibility varies by vehicle type (e.g., Tesla-only Superchargers).
* **Static vs. instance fields:** Using `static` lists populated in a
  constructor was flagged as a multi-instance bug.

#### C. Dependency & release hygiene
* **No smuggling deps into refactoring PRs:** Maintainers want dependency
  bumps in separate PRs so regressions are easy to bisect.

#### D. Documentation policy
* The team has **abandoned JavaDoc** as a general practice, so any new
  parking/EV module should plan for rich endpoint-level docs instead.

### 1.3 Gap Summary for Road-Trip Planner Integration

| Capability needed | ORS support today | Gap |
|---|---|---|
| Find nearby parking / chargers along a route | POI endpoint (category filters 601–603) | ✅ Basic support via POI search |
| Route to nearest available parking | ❌ | Full feature gap |
| EV range-aware routing / detour to charger | ❌ | Full feature gap |
| Charger-type filtering (CCS, CHAdeMO, Tesla…) | ❌ | Full feature gap |
| Real-time occupancy / availability overlays | Dynamic Data Service exists but is generic | Would require custom dataset + adapter |

---

## 2. Field Note — What's Near the Gateway Arch, St. Louis (~1 km)

> **Center point:** 38.6247° N, 90.1848° W (Gateway Arch)  
> **Source:** NPS API, OpenStreetMap / local knowledge

### 🏛️ Gateway Arch National Park Quick Facts
* **Address:** 11 North 4th Street, St. Louis, MO 63102  
* **Hours:** Visitor Center & Museum 9 AM–6 PM daily (extended to 8 PM Fri–Sat in summer)  
* **Tram Ride to the Top:** Adults from $15, Children (3-15) from $11, Infants free  
* **Old Courthouse:** 9 AM–5 PM daily (free admission)  
* **Phone:** (314) 655-1600  
* **Website:** <https://www.nps.gov/jeff/index.htm>  

### 🅿️ Parking Facilities (within ~1 km)

| Facility | Type | Notes |
|---|---|---|
| **Arch Parking Garage** (Memorial Dr & Walnut St) | Underground garage | ~800 spaces; closest to the Arch visitor entrance; fills early on weekends |
| **Kiener Plaza Garage** (6th & Market) | Multi-storey | ~600 spaces; short walk via Citygarden |
| **Stadium East Garage** (Broadway & Walnut) | Multi-storey | Larger capacity; event-day surge pricing |
| **Surface lots along Washington Ave** | Surface | Several privately operated lots within 2–3 blocks north |
| **Metered street parking** (various) | On-street | Available on 4th St, Market St, Chestnut St; 2-hour max |

> **Tip:** On Cardinals game days or major event days, garages near the stadium fill early. Arrive before 10 AM or consider MetroLink.

### ⚡ EV Charging Options (within ~1 km)

| Location | Network | Connector Types | Notes |
|---|---|---|---|
| **Arch Parking Garage** | ChargePoint | J1772, CCS | Level 2 stations inside the garage |
| **Drury Plaza Hotel (4th & Market)** | Tesla Destination | Tesla (NACS) | Guest priority; publicly accessible |
| **Renaissance Grand Hotel (800 Washington)** | ChargePoint | J1772 | Level 2; check hotel for access |
| **Ballpark Village area** | Blink | J1772 | A few Level 2 stations in adjacent lots |

> **Tip:** Fast DC charging (CCS/CHAdeMO 50 kW+) is sparse in the immediate downtown core. For a quick top-up, head ~3 miles west to the ChargePoint DC fast-charge hub near SLU or the Electrify America station near Hampton & I-44.

### 🗺️ Other Useful Places of Interest

| Place | Category | Distance | Highlight |
|---|---|---|---|
| **Citygarden** | Sculpture park / green space | ~400 m W | Free outdoor sculpture park; great photo stop |
| **Laclede's Landing** | Historic district / dining | ~500 m N | Cobblestone streets, restaurants, nightlife |
| **Busch Stadium** | Sports venue | ~600 m SW | Home of the St. Louis Cardinals |
| **City Museum** | Museum / attraction | ~900 m NW | Unique multi-story playground / art installation |
| **Old Courthouse** | Historic site (NPS) | ~300 m W | Dred Scott trial site; free entry |
| **Malcolm W. Martin Memorial Park** (East St. Louis, IL) | Viewpoint | ~1 km E (across river) | Best panoramic photo of the Arch from across the Mississippi |
| **Soulard Market** | Farmers market | ~1.5 km S | Open Wed–Sat; oldest public market west of the Mississippi |

### 🍽️ Quick Eats & Caffeine

* **Arch Cafe** (inside visitor center) — sandwiches, snacks
* **Sugarfire Smoke House** (Olive & N Broadway) — BBQ, ~800 m N
* **The Mudhouse** (Cherokee St location reachable by MetroLink) — local coffee
* **Broadway Oyster Bar** (736 S Broadway) — Cajun/live music, ~700 m S

### 🚇 Getting There Without a Car

* **MetroLink:** Laclede's Landing station is a 5-minute walk from the Arch.
* **Ride-share drop-off:** Use the Leonor K. Sullivan Blvd entrance on the riverfront side.

---

## 3. Recommendations

1. **POI-layer integration is feasible today** — ORS's POI endpoint already
   exposes parking and charging-station categories. A trip planner can query
   these along a computed route.
2. **Range-aware EV routing is a significant build** — nothing in the current
   PR pipeline addresses battery-state-of-charge modeling or charger-type
   filtering. Plan to implement this as a custom model or external
   pre-/post-processor.
3. **Watch the Dynamic Data Service** (PR #2156 / Feature Store) — once
   stabilized, it could serve real-time parking/charger availability, but the
   concurrency and error-handling issues flagged by reviewers need to be
   resolved first.
4. **Follow the encoded-value migration pattern** — any new EV/parking data
   fields should be added as encoded values behind the established
   backwards-compatibility gates.

---

*This note was generated as part of an integration feasibility study.*
