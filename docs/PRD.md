# PRD — Fuelwise (working name)

> Android vehicle running-cost tracker for India. Native Kotlin + Jetpack Compose.
> Feature set benchmarked against Fuelio (Sygic) free + Pro, extended for Indian vehicles and habits.
> **Owner:** Swastik · **Status:** Draft v1.2 · **Last updated:** 23 Oct 2026
> **v1.1 changes:** Added F-21 Location intelligence (station auto-detect, automatic trips, fill-up detection). Decisions D11–D13 recorded in §13.
> **v1.2 changes (23 Oct 2026, owner decision D15):** Release re-scope. Moved to R1: F-21.3 automatic trips, F-21.6 location privacy and retention, F-21.7 battery-saver guidance. Moved to R2: F-21.1–21.2 station auto-detect and offline station list, F-10.4 FASTag share parser, F-19 Pro and billing (with everything Pro: PDF reports, Pro widgets, Pro insight cards). Later the same day: F-21.4 fill-up detection and F-21.5 GPS odometer estimate also moved to R1, with the F-21.2 offline station list brought back into R1 (bundled in the APK) as F-21.4's station source (D16); the station chip F-21.1 stays R2. R1 shows Pro cards as "Coming soon".
> Companion files: `CLAUDE.md` (engineering rules), `docs/design.md` (UI brief for Claude Design).

"Fuelwise" is a placeholder. Run a trademark and Play Store name search before using any name. Never use "Fuelio", its icon, its screens or its copy anywhere in the product. The single exception is a factual compatibility label inside the import feature ("Import from Fuelio CSV").

---

## 0. How to read this document

- Every feature has an ID (`F-xx.yy`), a **tier** (`FREE` / `PRO`) and a **release** (`R1` launch, `R2`, `R3`, `Later`).
- "Fuelio parity" marks features Fuelio already has. "New" marks our additions.
- **Acceptance criteria (AC)** are written to be testable. Claude Code should implement against the AC and write tests for them.
- §13 lists the decisions still open. Do not silently resolve them in code.

---

## 1. Product summary

### 1.1 One-liner
Know exactly what your vehicle costs per kilometre — petrol, diesel, CNG or EV — and never miss a PUC, insurance or service date. Everything stays on your phone, backed up to your own Google Drive.

### 1.2 Why this exists (positioning)

| Competitor | What they own | Where they're weak, and our opening |
|---|---|---|
| **Fuelio** (5M+ downloads, 4.6★) | Mature fuel log, crowdsourced prices (Europe-strong), trip GPS log, Pro route planner | Global and generic. Weak Indian price data. Bi-fuel CNG handling is generic. Multi-device sync complaints. Users find it over-complex. |
| **Park+ / CarInfo** | India "vehicle admin" super-apps: challans, FASTag recharge, insurance sales, RC lookup | Monetised through insurance and recharge commissions. Not a running-cost tool. Ad- and upsell-heavy. |
| **Drivvo / Simply Auto** | Generic expense loggers | Generic, ad-supported, no Indian depth. |

**Wedge:** cost intelligence for Indian vehicles. Be the most accurate and the fastest at answering "what does my vehicle cost me?", for CNG, EV and two-wheelers too. Do **not** compete with Park+/CarInfo on challans, insurance selling or FASTag recharge. We remind; we don't sell.

### 1.3 Principles
1. **10-second logging.** If adding a fill-up takes longer than 10 seconds, it's a bug.
2. **Private by default.** User data never touches our servers. The only network calls are the user's own Google Drive, a public reference-data feed (fuel prices and station-list updates) and map tiles/routing APIs. Location history never leaves the device unless the user enables encrypted backups.
3. **Honest numbers.** Every metric shows how it was computed. Estimates are labelled "est.". Bi-fuel and EV numbers never pretend to be more precise than the inputs allow.
4. **Calm UI.** Minimal, numbers first. No ads, ever. No streak guilt.
5. **India-native.** ₹ with lakh grouping, kg for CNG, two-wheelers first-class, Hindi at launch, PUC/insurance/RC rules built in.

---

## 2. Users and jobs-to-be-done

| Persona | Vehicle | Primary jobs |
|---|---|---|
| **Commuter car owner** | Petrol/diesel hatch or SUV | "Am I getting the mileage I should?" "What did the car cost this month?" |
| **CNG owner** | Factory CNG + petrol (e.g., Ertiga, WagonR, Nexon iCNG) | "Is CNG actually saving me money?" "Track kg vs litres properly." |
| **EV owner** | Nexon EV, MG ZS EV, Ather, Ola | "Home vs public charging cost, km/kWh, real ₹/km vs petrol." |
| **Two-wheeler rider** | Scooter/motorcycle (~majority of Indian vehicles) | "Mileage, service every 3,000 km, PUC." |
| **Family fleet** | 2–3 vehicles | "One place for all vehicles, documents and renewal dates." |
| **Reimbursement driver** | Salaried employee or self-employed using own car for work | "Business km and cost report for claims." |

---

## 3. Engagement model (honest)

A fuel log is **not** a daily-use app. Indians fill fuel 3–8 times a month. Design for the real loops instead of faking daily engagement:

| Loop | Frequency | Hook |
|---|---|---|
| **Log** | Every fill-up/charge | 10-second entry, pump-meter scan, instant "this tank: 18.4 km/L ▲ 3%" reward |
| **Check** | Weekly | Optional weekly digest notification; home widget shows ₹/km and next due date |
| **Reflect** | Monthly | Monthly Recap card (shareable); yearly "Drive Wrapped" |
| **Protect** | Event-driven | PUC, insurance, service, document expiry reminders |
| **Plan** | Occasional | Trip cost estimate, trip split with friends (UPI link) |

**North-star metric:** % of monthly actives who log ≥2 fill-ups in the month. That is what makes the numbers accurate, and accurate numbers are the retention reason.
**Guardrail:** median fill-up entry time ≤10 s (measured from tapping + to tapping Save).

---

## 4. Fuelio feature inventory → our plan

This is the parity map from the research (Play Store listing, fuel.io, Pro release notes, changelogs, reviews).

| # | Fuelio feature | Fuelio tier | Our ID | Our tier | Release | Our take |
|---|---|---|---|---|---|---|
| 1 | Fill-up log (qty, price, total, odometer, full/partial, GPS location, station, notes, time) | Free | F-02 | FREE | R1 | Parity + price triangle + odometer prediction |
| 2 | Full-tank consumption algorithm, partial fills | Free | F-03 | FREE | R1 | Parity + missed fill-up handling, golden tests |
| 3 | Unlimited vehicles; car/moto/van/truck | Free | F-01 | FREE | R1 | Parity + scooter, auto-rickshaw |
| 4 | Fuel types: petrol, diesel, ethanol, LPG, CNG, EV; bi-fuel (2 tanks); flex | Free | F-01/F-03 | FREE | R1 | Parity + Indian fuel grades (E20, premium) |
| 5 | Units: km/mi; L, US/UK gal, kWh, kg, m³; many consumption units | Free | F-18 | FREE | R1 | Parity, India defaults (km, L, kg, kWh, km/L) |
| 6 | Change units during a fill-up; decimal odometer; discounts (%) | Free | F-02 | FREE | R1 | Parity |
| 7 | Cost module with custom categories (service, insurance, wash, parking, tolls…) | Free on Android | F-04 | FREE | R1 | Parity + Indian presets |
| 8 | Stats (totals, averages, fill-ups, costs, distance) | Free | F-06 | FREE | R1 | Parity |
| 9 | Charts: consumption, monthly costs, fuel price, fill-up cost, odometer, cost/km, categories, fuel vs other | Free | F-06 | FREE | R1 | Parity, redesigned |
| 10 | Timeline (fuel + costs in one list) | Free | F-05 | FREE | R1 | Parity: "Logbook" |
| 11 | Fill-ups on a map | Free | F-05 | FREE | R1 | Parity |
| 12 | Reminders (by date, by odometer) | Free on Android | F-11 | FREE | R1 | Parity + India presets (PUC by emission norm, insurance) |
| 13 | CSV import/export; import from other apps | Free | F-13 | FREE | R1 | Parity + one-tap "Import from Fuelio CSV" |
| 14 | Dropbox + Google Drive backup, auto-backup on change | Free | F-14 | FREE | R1 | Google Drive only (appDataFolder), scheduled; Dropbox dropped |
| 15 | Multi-device sync | Free (complained about) | F-14.6 | PRO | R2 | Do it properly: row-level merge |
| 16 | Reports (text/PDF), seller's report without prices | Free | F-13 | FREE basic / PRO PDF | R1 (PDF R2) | Parity + business mileage report |
| 17 | Crowdsourced fuel prices, station DB, ratings, facilities, add station | Free | — | — | Later | **Dropped from launch.** Needs a backend and a network effect we can't bootstrap. Replaced by city-level official prices (F-09). |
| 18 | Nearest gas stations | Free | F-09.4 | FREE | R1 | Hand-off to Google Maps search (zero API cost) |
| 19 | Trip log: manual or GPS; trip cost; map preview; GPX export; restore interrupted trip | Free | F-07 | FREE | R1 | Parity |
| 20 | Trip auto-start via vehicle Bluetooth | Free | F-21.3 | FREE | R1 | **Better than parity:** automatic trips from driving detection (works for two-wheelers too), with car Bluetooth as an extra signal. This is the app's one declared background-location feature. |
| 20a | — (new) Auto-detect the fuel station when logging | — | F-21.1 | FREE | R1 (D17) | New. Offline station list (OpenStreetMap) plus the user's own history. No Google Places. |
| 20b | — (new) Detect a likely fill-up from a stop at a station and prompt to log | — | F-21.4 | FREE | R1 | New. Attacks the #1 risk: users forgetting to log. |
| 21 | Post-trip odometer prompt; floating "smart bubble" | Free | F-07.6 | FREE | R1 | Prompt yes; floating overlay **no** (SYSTEM_ALERT_WINDOW is a review risk; use a notification action instead) |
| 22 | Trip weekly view | Pro | F-07.7 | FREE | R1 | Cheap to build, keep free |
| 23 | Widgets: quick actions, trip controls (free); dashboard, weekly trip, consumption (Pro) | Mixed | F-16 | Mixed | R1 (Pro widgets R2) | Parity |
| 24 | Light/dark themes | Free | F-18 | FREE | R1 | Parity + Material You optional |
| 25 | Currency conversion tool | Free | — | — | Later | Low value for an India-first app |
| 26 | Weather in fuel logs | Pro | — | — | Later | Low value; skip |
| 27 | Fuel receipt scanning (offline OCR) | Pro | F-15 | FREE | R1 | **Free** + pump-meter and odometer scan. This is our acquisition magic. |
| 28 | Route planner: stations on route, filters, average prices on route | Pro | F-08 | PRO | R3 | Parity, India-tuned (state price differences) |
| 29 | Route expense report: distance, ETA, fuel needed, cost, number of stops | Pro | F-08 | PRO | R3 | Parity + toll estimate (manual or best-effort) |
| 30 | Route settings: fastest/shortest/economical, avoid highways/tolls | Pro | F-08 | PRO | R3 | Parity |
| 31 | Refuel stop suggestions based on range | Pro | F-08 | PRO | R3 | Parity |
| 32 | Custom vehicle parameters (consumption, price, range, tank) | Pro | F-01.4 | FREE | R1 | Free; it's just a settings screen |
| 33 | Station name / fuel-type filter on map | Pro | F-08 | PRO | R3 | Within the planner only |
| 34 | Android Auto (POI: fuel prices) | Free | F-20 | — | Later | Needs station-level data first |
| 35 | No ads, no account, data local | Free | — | — | R1 | Same promise. It's table stakes for trust. |

**Fuelio pricing for reference:** Pro launched June 2023 at about €9/year with a 3-day trial. App Store lists $2.99/month and $14.99/year. Third-party reviews cite roughly $2.19/month on Android. There's no lifetime option, which users notice. → See §11 for our pricing proposal.

**User pain points pulled from Fuelio reviews (design against these):**
- Sync across devices or Android Auto loses entries.
- "Over-complex"; the station finder doesn't default to the vehicle's fuel type and doesn't sort by price.
- No way to see all trips over a period on one map.
- Station price data sparse or wrong in many regions.

---

## 5. Feature specifications

### F-01 Vehicles (Garage) — FREE · R1

**F-01.1 Vehicle profile.** ✅ built (make/model/variant/year and purchase details ✅ 23 Oct 2026; photo ✅ 23 Oct 2026: system photo picker, shrunk to a 1280 px JPEG, kept as an encrypted attachment and backed up; shown on the Garage card and detail header; accent colour on hold: design.md keeps one accent colour) Fields:
- Name (required, e.g., "Safari")
- Type: car / motorcycle / scooter / auto-rickshaw / van / truck / other
- Make, model, variant, year (optional, free text in R1)
- Registration number (optional; format-validated for Indian plates, BH-series supported)
- Emission norm: BS-III / BS-IV / BS-VI (drives PUC defaults)
- Purchase date and purchase odometer
- Photo
- Colour accent (auto from photo or picked)
- Archived flag (sold vehicles stay in history)

**F-01.2 Energy setup.** ✅ built (hybrid tag and default petrol grade ✅ 23 Oct 2026; the first fill-up starts on the default grade, later ones follow the last fill-up)
- **Single fuel:** petrol, diesel, CNG, LPG, electric, ethanol/flex.
- **Bi-fuel:** two tanks, e.g., CNG (kg) + petrol (L). One is marked primary.
- **Hybrid (HEV):** treated as single-fuel petrol with a "hybrid" tag.
- **Per tank:** capacity (L, kg or usable kWh), default fuel grade (e.g., Petrol E20, Petrol premium/XP95, Diesel, CNG).

**F-01.3 Claimed efficiency.** ✅ built Optional ARAI/claimed figure (km/L, km/kg, km/kWh). Used for "your real vs claimed" comparisons.

**F-01.4 Custom parameters.** ✅ built 23 Oct 2026 (mileage, fuel price and full-tank range under "For estimates" on the vehicle form; vehicle detail shows them as manual, or "From your fill-ups"; tank capacity is the tank field) The user can override computed values used for estimates: consumption, fuel price, range and tank capacity. Mark them "manual" in the UI.

**F-01.5 Multiple vehicles.** ✅ built ("All vehicles" view arrives with stats, M5) Unlimited. A global vehicle switcher exists. "All vehicles" aggregate view is available for stats.

**AC**
- Creating a vehicle requires only name, type, fuel setup and current odometer. Everything else is optional.
- Archiving hides the vehicle from the switcher and keeps its data in exports and "All vehicles" history.
- Deleting a vehicle requires typing its name to confirm. It cascades and is undoable for 10 s via snackbar.

---

### F-02 Refuel and charge log — FREE · R1

**F-02.1 Fill-up entry fields:** ✅ built (photos ✅ 23 Oct 2026: up to 4 from the photo picker under More, kept in memory until save, then encrypted with the entry and shown on entry detail; GPS location ✅ 13 Nov 2026 with the F-21.1 station chip, D17; fill-up details show the station with a small still map and an edit button: "Change station" lists stations near the saved position, takes a typed name or removes the position, 13 Nov 2026)
- Vehicle, tank (bi-fuel only), date-time (default now)
- Odometer
- Quantity, price/unit and total (the **price triangle**)
- Filled to full? (default: last used value per vehicle)
- Missed previous fill-up? (hidden under "More")
- Fuel grade, station name/brand, payment method (UPI/card/cash/FASTag-wallet/fleet card), discount (₹ or %), location (auto, editable), notes, attachments (receipt/meter photos)

**F-02.2 Price triangle.** ✅ built (discount in ₹ or % ✅ 23 Oct 2026; a percentage is stored as rupees) The user enters any two of {quantity, price/unit, total}; the third is computed live.
- Last-edited two fields are "locked"; the third shows as computed (lighter text, "=" prefix).
- Rounding: quantity to 2 dp, price to 2 dp, total to 2 dp. Display ₹ with lakh grouping.
- Discount reduces **amount paid**, not price/unit. Both "pump price" and "paid" are stored.

**F-02.3 Smart defaults.** ✅ built (station auto-detect ✅ 13 Nov 2026 with F-21.1, D17)
- Price/unit = last price paid for that tank's grade. If a city price is available (F-09) and newer, use it and tag the source.
- Odometer field pre-filled with the **predicted** odometer (last odo + avg km/day × days since). Shown as a placeholder hint, not a value. The user must confirm or type it.
- Station = auto-detected from the current location when the sheet opens (F-21.1), if location permission is granted.

**F-02.4 Odometer input modes.** ✅ built 23 Oct 2026 (offered once the vehicle has a fill-up; the trip meter adds to the latest earlier fill on any tank, and the converted reading is what's checked and saved) "Odometer" (default) or "Trip meter since last fill" (converted to odometer). Decimal allowed.

**F-02.5 EV charge session fields:** ✅ built (Home AC charges start from the Settings home tariff; other chargers from the last tariff per charger type)
- Date-time, odometer
- Energy (kWh billed/metered), cost (₹) or tariff (₹/kWh), price triangle on kWh
- Start SoC %, end SoC %
- Charger: home AC / public AC / public DC fast; network/operator (free text)
- Duration (optional), location, notes, attachments
- Home charging tariff stored in settings (₹/kWh) so the cost auto-fills.

**F-02.6 Validation and guards (new, India-relevant):** ✅ built
- Odometer must be greater than the previous entry's odometer **by date order**. If not, show an inline error with the conflicting entry. Allow override for back-dated entries; re-sort on save.
- **Short-fill guard:** if quantity > tank capacity × 1.03, warn "That's more than your tank holds (45 L). Check the pump reading or your tank size."
- **Anomaly flag:** on a full fill, if the computed consumption deviates more than 25% from the rolling average of the last 5 valid intervals, show a soft info chip ("Unusual — tap to review"). It never blocks saving.

**F-02.7 Post-save reward.** ✅ built After saving a full fill that closes an interval, show a toast/sheet: "This tank: **16.8 km/L**, ▲ 4% vs your average. ₹5.92/km." Hold for 3 s, swipe to dismiss.

**AC**
- From the Home screen, a returning user can save a fill-up with 3 inputs (odometer, total, quantity or price) and 3 taps beyond typing.
- The triangle recomputes on every keystroke without jank (frame-time < 16 ms on a mid-range device).
- All entries are editable and deletable. Delete offers 10 s undo.
- Editing a historical entry triggers recomputation of all dependent intervals (F-03) within 200 ms for 2,000 entries.

---

### F-03 Consumption and cost engine — FREE · R1

A pure Kotlin module (`core:domain`), with no Android dependencies, 100% unit-tested. **This is the product's credibility, so treat it as such.**

**F-03.1 Full-tank algorithm (liquid/gas fuels):** ✅ built
1. Sort a tank's fill-ups by odometer, with date-time as tiebreaker.
2. An **interval** opens at a full fill-up `j` and closes at the next full fill-up `i`.
3. `distance = odo_i − odo_j`
4. `fuel = Σ quantity of fills in (j, i]` — partial fills between them are included.
5. If any fill in `(j, i]` has `missedPrevious = true`, the interval is **invalid**: no consumption is shown and the baseline resets at `i`.
6. The first full fill-up is a baseline only. Partial fills never show their own consumption.
7. Consumption is shown per interval on the closing fill-up.
8. The **average** is weighted: `Σ fuel(valid intervals) / Σ distance(valid intervals)`. Never use a mean of interval means.

**F-03.2 Units.** ✅ built Compute internally as L/100km, kg/100km or kWh/100km. Display in the user's chosen unit (km/L default in India).

**F-03.3 Bi-fuel.** ✅ built
- Run F-03.1 independently per tank.
- Per-fuel efficiency is **approximate**, because the distance in an interval is shared with the other fuel. Label it "est." with an info tooltip explaining why.
- The **hero metric for bi-fuel is combined cost/km**, which is exact.

**F-03.4 EV efficiency:** ✅ built
- **Primary method (SoC):** needs start/end SoC on sessions and the usable battery capacity.
  - `energy_used = (prev.endSoC − curr.startSoC) × capacity` over `distance = curr.odo − prev.odo`
  - `charging_efficiency = ((curr.endSoC − curr.startSoC) × capacity) / kWh_billed`
- **Fallback (full-charge method):** treat a session with endSoC ≥ 99% (or a "charged to full" toggle) as "full" and apply F-03.1 to kWh.
- Show "battery-to-wheel" efficiency (SoC method) and "wall-to-wheel" efficiency (billed kWh), labelled clearly.

**F-03.5 Cost metrics:** ✅ built (TCO ✅ 23 Oct 2026, owner decision: purchase price spread over 5 years by default, one setting for every vehicle (3, 5, 7 or 10), changed on the Insights "Cost of ownership" card. Running costs count every expense, EMI and insurance included; "Purchase" expenses stand in for a missing purchase price and are never counted twice. Owner decision 24 Oct 2026: a vehicle with any Loan EMI expense counts its EMI instead of the spread price, so the loan isn't paid for twice. Hidden when no vehicle has a price or a loan)
- **Cost/km (period)** = (fuel used + included expenses) / distance driven in the period. **Owner decision 12 Nov 2026 (user feedback): fuel used, not fuel paid** ✅ built, on Home, the Status widget, Insights (overview, monthly spend, cost/km trend, spend by category), the monthly recap and the weekly digest, so a month without a fill-up still has a cost per km.
  - **Home month cards (owner decision 12 Nov 2026, user feedback)** ✅ built: Home shows these numbers as a swipeable card per month (this month first, back to the first entry or trip, at most 10 years). Each card has cost/km with the change vs the month before, mileage (tanks closed that month, else the last tank, labelled est.), km driven, trips captured and total spent. The card opens Insights on that month; its trips open Trips filtered to it. They replace the "This month" hero, the four tiles and Home's "Start trip" tile (design.md screen 5).
  - Fuel used = km in the period × the vehicle's fuel cost per km at the time: for one liquid or gas fuel, the price of the latest fill-up ÷ km per unit (the user's own figure F-01.4, else the measured full-tank average, else the claimed figure), stepping at each fill-up; for bi-fuel and EV, everything paid across the odometer span ÷ that span. Labelled estimated. With no basis yet (a first fill-up), money paid.
  - Distance = odometer at the period's end − at its start, interpolated between readings (clamped to known data), wherever a reading was typed (fill-up, expense or trip): km driven without this phone count too. **Owner report 11 Dec 2026** ✅ fixed: a vehicle with no mileage yet, and reports, used max − min of the readings inside the period, so a post-trip odometer counted only the GPS km. Garage shows the odometer last typed. GPS and automatic trips after the last typed reading are added at their own start and end, scaled by the F-21.5 factor.
  - Money paid stays for: the Insights "Paid at the pump" line, price paid, fill-up count and average fill, "Did I pay fair?", the Logbook, reports and export, and the cost of ownership. The golden vectors (F-03.7) test the paid basis, unchanged.
  - The user can configure which expense categories are included. Default: all except "Purchase" and "Loan EMI".
- **Fuel-only cost/km**, **cost/day**, **monthly burn**.
- **Total cost of ownership:** optional. Includes purchase price amortised over N years plus EMI and insurance.

**F-03.6 Predictions:** ✅ built
- `avgKmPerDay` from the last 90 days. Falls back to all-time; needs a minimum of 2 entries spanning ≥7 days.
- Predicted odometer today; predicted date for odometer-based reminders; estimated range left (if last fill was full: `capacity × efficiency − distance since`).

**F-03.7 Golden test vectors** ✅ passing (must pass exactly, tolerance 0.001):

| # | Odo (km) | Qty (L) | Full | Missed prev | Expected interval result |
|---|---|---|---|---|---|
| 1 | 10000 | 30 | ✓ | | baseline |
| 2 | 10300 | 10 | ✗ | | — (partial) |
| 3 | 10500 | 25 | ✓ | | 500 km / 35 L → **14.286 km/L**, 7.000 L/100km |
| 4 | 10900 | 28 | ✓ | ✓ | invalid → baseline reset |
| 5 | 11350 | 30 | ✓ | | 450 km / 30 L → **15.000 km/L**, 6.667 L/100km |

Weighted average over the valid intervals = 950 km / 65 L = **14.615 km/L** (6.842 L/100km).

EV vector: usable capacity 30 kWh. Session A ends at 80% at odo 5000. Session B starts at 30% at odo 5150, ends at 90%, billed 20 kWh.
→ energy used 15 kWh over 150 km = **10.0 km/kWh** (10.0 kWh/100km); charging efficiency 18/20 = **90%**.

---

### F-04 Expenses — FREE · R1

**F-04.1 Expense entry fields:** ✅ built (trip link ✅ 23 Oct 2026: the vehicle's trips within 7 days of the entry, the one under way first; photos ✅ 23 Oct 2026, as F-02.1) vehicle, category, date, amount, odometer (optional), payment method, notes, attachments, link to trip (optional), toll plaza (toll category only).

**F-04.2 Categories.** ✅ built 23 Oct 2026 (presets; custom categories with name and icon, rename, hide, delete when unused; Settings → Expense categories. No per-category colour: design.md keeps categories neutral) System presets (renameable, hideable, not deletable if used):
- Service, Repair, Tyres, Battery, Insurance, PUC, Parking, Toll (FASTag), Toll (cash), Wash/Detailing, Accessories
- Fine/Challan, Road tax, Registration/RTO, Loan EMI, Purchase, Extended warranty, Other

Users can add custom categories (name, icon, colour).

**F-04.3 Recurring expenses.** ✅ built (M6) Repeats every N days/weeks/months/years (e.g., EMI, parking pass). Auto-creates entries on the due date, marked "auto" until the user confirms (one tap).

**F-04.4 Service line items.** ❌ dropped (owner decision, 12 Nov 2026: a service or repair expense doesn't need an itemised breakup). Was: an optional itemised breakdown for service/repair (part/labour, qty, amount), so "what did the last service include?" is answerable.

**AC:** Adding an expense from the "+" menu takes ≤3 taps plus typing the amount. A recurring entry never double-creates after a backup restore (idempotent by `recurrenceId + dueDate`).

---

### F-05 Logbook (timeline) — FREE · R1 ✅ built (entry card redesign ✅ 23 Nov 2026: one 88 dp shell with fuel and expense variants, km/L vs the tank average tinted at ±10%, ₹/km, km and days since the last fill or same-category expense, month headers summarised by type filter, also on Home; see design.md screen 12. M4: vehicle + type filters and search; category, date-range and payment filters ✅ 23 Oct 2026 in a Filters sheet; the 5,000-entry scroll benchmark is still open: it needs a device run); map mode ✅ M8 slice 3: list ⇄ map with energy-coloured pins under the same filters, tap for the entry. Entries get coordinates from station auto-detect, F-21.1, so the map stays empty until it ships in R2)

- Unified reverse-chronological list of fill-ups, charges, expenses, trips and reminder completions, grouped by month with a month total.
- Filters: vehicle, type, category, date range, payment method. Search on notes, station and plaza.
- Each row shows the key number (₹ total), a secondary line (qty · price/unit · odo) and, on closing fills, the interval efficiency chip.
- Map view toggle: all geotagged entries for the filtered range.
- Swipe: edit / delete (with undo).

**AC:** Smooth scrolling (no dropped frames) with 5,000 entries; paging via Room + Paging 3.

---

### F-06 Stats, charts and insights — FREE core · PRO advanced · R1 ✅ built (white, colourful look ✅ 11 Dec 2026 (owner choice, all screens): indigo hero with tiles, monthly spend card, Pro cards as one "More insights coming soon" line; see design.md §4.1 and screens 5, 12, 14. M5: periods, overview, six charts with data tables and formula sheets, free cards, Pro cards show "Coming soon" (✅ 23 Oct 2026, D15); custom date range ✅ 23 Oct 2026 (compared with the same number of days before). City-price overlay ✅ 20 Oct 2026: "Price paid" draws the home-city price in effect on each fill's day (same 7-day rule as F-09.3) as a thin second line and in the data table, from typed or feed prices)

**F-06.1 Period selector:** this month, last month, 3M, 6M, YTD, 12M, all time, custom.

**F-06.2 Overview metrics:**
- Total spend, fuel spend, other spend, distance
- Average efficiency, best/worst interval
- Cost/km, cost/day
- Fill-up count, average fill size, average price paid
- Per vehicle and "All vehicles"

**F-06.3 Charts (FREE):**
- Efficiency over time (per interval, with rolling average line)
- Monthly spend (stacked by category)
- Price paid per unit over time (overlaid with city price, if available)
- Cost/km trend
- Odometer growth
- Spend by category (horizontal bars — no pie charts)
- Fuel vs other

**F-06.4 Insights cards** (rules-based, on-device, no LLM in R1; in R1 the PRO cards show as "Coming soon" with no lock and no paywall, D15; they unlock with F-19 in R2):
- **FREE:** "Mileage drop" — the last 2 intervals average below the rolling baseline by more than 10%. Suggest checking tyre pressure, air filter and service.
- **FREE:** "Real vs claimed" — your efficiency as % of the claimed figure.
- **PRO:** "Fuel grade compare" — efficiency and cost/km by grade (E20 vs premium vs regular), once there are ≥3 intervals each.
- **PRO:** "CNG saving" (bi-fuel) — ₹ saved vs running only on petrol, computed from your own numbers.
- **PRO:** "EV vs petrol" — what the same km would have cost at your city petrol price and a user-set petrol km/L.
- **PRO:** "Home vs public charging" — cost per kWh and share of each.
- **PRO:** "Forecast" — projected spend this month and year.
- **PRO:** Vehicle comparison side-by-side.

**AC:** Every metric has an "i" explaining its formula and data used. Charts render 3 years of data in < 300 ms.

---

### F-07 Trips — FREE · R1 (automatic trips FREE · R1, see F-21.3)

**F-07.1 Manual trip:** ✅ built (M8 slice 1: odometers or distance, date, purpose, from/to places, notes; the fuel estimate is fixed at save from the vehicle's own km per unit × last price paid, or its history ₹/km for bi-fuel and EV; tolls and other costs link to the trip from its detail screen. Trip odometers don't feed predictions yet)
- Start/end odometer (or distance), date, purpose (Personal / Business / Commute / custom), note.
- Cost auto-estimated from average efficiency × current price. Linked tolls/parking are added.

**F-07.2 GPS trip:** ✅ built except widget and QS-tile starts (M11) and the map (slice 3) (M8 slice 2: `core:location` foreground service of type location, Fused Location at ~5 s / 25 m with 90 s batches, notification with distance, chronometer and Pause/Resume/Stop, live screen with a route trace; distance, recorded time, average and top speed and idle time from `core:domain` track maths; Douglas-Peucker at 5 m. Raw fixes are encrypted batches (Tink, the vault key) while recording, then only the simplified route is kept as an encrypted attachment. Trips under 50 m are discarded. Home also starts a trip in one tap, beside a tile with this month's trip count and km that opens Trips)
- Start from the app, widget or quick-settings tile.
- Runs a foreground service (`foregroundServiceType="location"`) with a persistent notification showing distance and elapsed time, plus Pause/Stop actions.
- Records a polyline (Douglas-Peucker simplified, ~5 m tolerance), distance, duration, average/max speed and idle time.

**F-07.3 Crash resilience.** ✅ built (every delivered batch is written at once, so at most the up-to-90 s batch Play services still holds is lost; Pause and Stop flush it first. The Trips screen offers Resume or Finish for a trip a crash, reboot or revoked permission cut short; Finish ends it at its last fix) Points are persisted every 15 s. On process death or reboot, the app offers to resume or finish the interrupted trip (Fuelio parity).

**F-07.4 Trip detail:** ✅ built (M8 slice 1: stats, costs, split with a UPI link; the UPI ID and name are typed once on first share, and Settings shows them in M11. Shares round to the whole rupee. M8 slice 3: map of the recorded route, none for manual trips)
- Map, stats, estimated cost, cost per person.
- **Split with friends:** N people → share text that includes a UPI "pay me" link (`upi://pay?pa=<user VPA>&pn=<name>&am=<share>&cu=INR&tn=<trip>`). The VPA is entered once in settings. The app never initiates payments.

**F-07.5 Automatic trips (FREE, R1).** Superseded by F-21.3. Trips start and stop on their own when the user drives.

**F-07.6 Post-trip odometer prompt.** ✅ built (M8 slice 4: after Stop, a notification "Trip saved · 23.4 km" with "Update odometer"; tapping either opens the trip with a single-field sheet whose prediction is a placeholder only. Without notifications, trip detail offers the same sheet. A reading below the last one known before the trip is refused. Finished trips' odometer readings now feed the predicted odometer on Home, the fill-up hint and odometer reminders) A notification action "Update odometer" opens a single-field sheet. **No floating overlay window.**

**F-07.7 Weekly view and combined map:** (route-first trip cards ✅ 24 Nov 2026, owner choice option B: the Logbook card shell with an offline route thumbnail, duration with average speed, estimated cost with ₹/km, and the Logbook month header; design.md screen 17. weekly list ✅ built in M8 slice 1, **by month with a date filter since 12 Nov 2026** (user feedback): month headers with km and est. cost, chips All · This month · Last month · 3 months · This year · Custom range; combined map ✅ built 12 Nov 2026, free in R1 (owner decision, user feedback): Trips → map icon shows every saved GPS and automatic route as a heatmap (android-maps-utils), places trips often start or end at, and fill-ups that have a place (logged from a fill-up prompt, which now keeps the station's position); 3 months, 12 months or all time. Trip rows show "From → To" first: GPS and automatic trips get their ends named, private places first, then Android Geocoder (CLAUDE.md rule 5 exception, §9))
- Week-by-week list with totals.
- "Show all trips on map" for any date range (a top Fuelio review request).

**F-07.8 GPX export** per trip or range. ✅ built (M8 slice 4: GPX 1.1 from `core:domain`, a track per trip and a segment per recorded stretch, from the saved simplified route; per trip from trip detail, by range from Trips (this week, this month, last 3 months, all time); saved through the system file picker, no storage permission. Route ends near private places are trimmed when the route is saved, F-21.6 ✅)

**F-07.9 Business mileage report** (PDF, PRO, R2; CSV free): ✅ built (free text/CSV version, see F-13.3; the ₹/km rate is remembered in preferences)
- Business trips in a period × reimbursement rate (₹/km, user-set).

**AC:**
- GPS trip distance is within ±3% of the vehicle odometer on a 20 km test drive (document test results).
- Recording continues with the screen off.
- Background location is requested only by automatic trips (F-21.3): opt-in, behind the feature flag (moved to R1 on 23 Oct 2026).

---

### F-08 Trip planner — PRO · R3

- **Inputs:** origin (current location default), destination, optional waypoints, vehicle, current fuel level (%), departure time.
- **Route options:** fastest / shortest / avoid tolls / avoid highways. Uses Google Routes API (paid per call; see §13).
- **Output report:**
  - Distance, ETA, fuel/energy needed
  - Estimated fuel cost, using state prices along the route where the feed has them, else the home-city price
  - Estimated tolls (manual entry or best-effort; no reliable public API)
  - Number of refuel/charge stops
- **Stop suggestions:**
  - Based on range = fuel level × capacity × efficiency, with a configurable buffer (default 15%).
  - Show fuel stations near each suggested stop from the offline station list (F-21.2), filtered by the vehicle's fuel type (CNG/EV handled). Sort by distance from the route. **No Google Places** (D12).
- **India add-on:** "Fill before the border" — when the route crosses a state boundary and the destination state's price is ≥₹1.5/L higher, suggest filling before crossing, with the ₹ saving estimate.
- Save a plan, then convert it to a trip when driving.

**AC:** One plan uses ≤ 1 Routes call; station lookups are offline. Results are cached for 24 h per origin/destination/options key.

---

### F-09 Fuel prices (India) — FREE · R1 ✅ built (F-09.1 typed city prices, F-09.3, F-09.4; F-09.2 feed client and F-09.5 alerts built but off: no price source or host yet, D2/D3, so no feed URL ships; format in docs/price-feed.md. Insights city-price overlay ✅ built 20 Oct 2026, see F-06)

**F-09.1 City prices.**
- Petrol, diesel and CNG (and premium petrol where available) for the user's home city, with day change and a 30-day sparkline.
- Pin up to 3 extra cities (travel/compare).

**F-09.2 Data feed:**
- The app downloads one compressed national JSON (all cities, all fuels, today plus 30-day history) at most once a day, after 06:30 IST (OMC revision time is 06:00).
- **No user location or identifier is sent** — the whole file is fetched and filtered locally.
- The feed is produced by a tiny serverless job (see §13 for source/licensing). The app works fully without it and falls back to the user's last paid price.

**F-09.3 "Did I pay fair?"** On fill-up save, if a city price exists for that date, show the delta ("₹0.42/L above city RSP").

**F-09.4 Nearby stations.** Button "Find a petrol pump" → Google Maps intent search filtered by fuel type ("CNG station near me"). Zero API cost.

**F-09.5 Price alerts (opt-in).** Notify when the home-city price changes by ≥₹1/L or kg.

**Note:** Metro prices have been largely flat for long stretches. The real value is **between states and cities**, and in CNG/EV tariffs. Don't over-invest in "daily" UI drama.

---

### F-10 FASTag and tolls — FREE · R1

- **F-10.1 FASTag account per vehicle (optional):** ✅ built (M6) issuer bank and tag ID (last 4 only).
- **F-10.2 Toll entry:** ✅ built (trip link ✅ 23 Oct 2026, as F-04.1) expense category "Toll (FASTag)" or "Toll (cash)", with plaza name, amount, date-time and trip link.
- **F-10.3 Recharges:** ✅ built (M6; low balance notifies on the day a toll takes it under the threshold, then weekly) logged separately. They are transfers, not vehicle expenses, so they're excluded from cost/km. **Estimated balance** = Σ recharges − Σ FASTag tolls since the user's "balance anchor" (the user enters the current balance once). Labelled "est." with low-balance reminder (threshold user-set, default ₹300).
- **F-10.4 Share-to-app parser (R2; moved 23 Oct 2026):**
  - The app registers as a share target for `text/plain`.
  - When the user shares a bank/FASTag SMS or text into the app, a parser extracts amount, plaza, date-time and vehicle reg, and pre-fills a toll or recharge entry for confirmation.
  - Ship parsers for the top issuers' formats (collect real samples first; see §13). Unknown formats fall back to amount-only extraction.
- **F-10.5 Statement import (R2):** CSV (and best-effort PDF) statement import from issuer portals, deduplicated by date + plaza + amount.

**Explicitly not allowed:**
- No `READ_SMS`/`RECEIVE_SMS`: Play restricts the SMS permission group to default SMS/Assistant handlers.
- No `NotificationListenerService` to read SMS notifications either: Play forbids using alternative methods to derive SMS data.

---

### F-11 Reminders — FREE · R1 ✅ built (M6: presets from assets/rules/india.json, date/odometer/both, daily WorkManager check around 09:30, Done/Snooze/Open actions, in-app banner without the notification permission; "Done" then offers "Add cost" ✅ 23 Oct 2026: the expense sheet opens on the matching category and the expense is linked to the completion)

**F-11.1 Trigger types:** by date, by odometer, or both (whichever first). Can recur (every N km and/or N months).

**F-11.2 Presets** (one-tap, editable):

| Preset | Default rule |
|---|---|
| Insurance renewal | From policy expiry date; notify at 30/15/7/1 days |
| PUC renewal | Validity from emission norm + vehicle age; user-editable |
| General service | Every 10,000 km or 12 months (car); 3,000 km or 6 months (2W); user-editable |
| Engine oil | — |
| Tyre rotation | — |
| Battery check | — |
| Coolant | — |
| Wiper blades | — |
| RC renewal | 15 years for private vehicles |
| Fitness certificate | Commercial vehicles |
| Driving licence renewal | — |
| Extended warranty expiry | — |
| FASTag low balance | — |

> PUC validity rules are in flux. MoRTH published a draft in July 2026 proposing 3-year validity for BS-VI private vehicles under 6 years old. **Never hard-code legal validity.** Ship defaults as data (remote-config JSON shipped in-app, updatable via the price feed file) and always let the user edit the date.

**F-11.3 Evaluation:**
- Date reminders are scheduled with WorkManager (inexact, delivered around the user's preferred time, default 09:30).
- Odo reminders are evaluated on every new odometer reading and once daily against the **predicted** odometer. Notify when within 300 km (car) or 150 km (2W), or on the predicted date.

**F-11.4 Actions from the notification:**
- "Done" → logs a completion and optionally creates the expense
- "Snooze 3 days"
- "Open"

**F-11.5 Documents auto-reminders.** Saving a document with an expiry (F-12) auto-creates its reminder.

**AC:** Reminders survive reboot, app update and backup restore without duplicates. They work with notifications permission denied (shown in-app with a banner).

---

### F-12 Documents vault — FREE · R1 ✅ built (M6: Tink AES-GCM with a Keystore key, photo picker and PDFs, quick view with DigiLocker/mParivahan; camera scan waits for M10, Drive backup of documents for M7)

- **Types:** RC, insurance policy, PUC certificate, driving licence, FASTag, extended warranty/protection plan, service invoice, loan papers, other.
- **Fields:**
  - Number, issuer, issue date, expiry date, notes, front/back photos or PDF.
  - Insurance extras: insurer, policy type (comprehensive / third-party / own-damage), IDV, NCB %, add-ons (free text).
- **Storage:** app-private storage, encrypted at rest (Jetpack Security / Tink AEAD with an Android Keystore key).
- **Quick view:** large card for showing at a checkpoint.
  - The UI must state that legally valid digital documents are those in **DigiLocker / mParivahan**. Ours is a personal reference copy.
  - Deep-link buttons to open those apps if installed.
- **Backup:** included in Drive backup only if "Encrypt backups" (F-14.5) is on. Otherwise documents stay device-only and the user is told so.
- **No selling.** Insurance renewal is a reminder only. Any future "renew now" lead-gen requires an IRDAI-registered intermediary partner (see §13).

---

### F-13 Reports, import and export — FREE (PDF reports PRO) · R1

**F-13.1 CSV export:** ✅ built (Garage → Export & reports: every vehicle or some, all time or a preset period; 11 CSV files zipped with java.util.zip and saved through the system file picker; fill-up and expense files re-import through F-13.2) all data or a filtered range, one file per entity, zipped. Schema documented in `docs/csv-schema.md`.

**F-13.2 CSV import:** ✅ built (Fuelio preset + generic mapper + Excel template; Drivvo and Simply Auto presets not yet, they wait for D9 samples)
- Generic CSV with a column mapper (remembers mappings).
- One-tap presets: **Fuelio CSV**, Drivvo CSV, Simply Auto CSV. Collect real sample exports before building (see §13).
  - *Decided 18 Oct 2026:* Fuelio is built from its documented export layout without a real sample. Columns are found by header name, and the generic mapper is the fallback. Drivvo and Simply Auto go through the generic mapper until samples exist.
- Dry-run preview: counts, conflicts and unit detection. Import is undoable (batch ID).
- **Single entry point:** one "Import data" screen (Garage, and onboarding "Bring your history") recognises the file: the Fuelwise template, a Fuelio CSV, or any other CSV/.xlsx (column mapper).
- **Bulk-entry Excel template (.xlsx):** written and read by the app itself, with no spreadsheet library. Fuel and Expenses sheets have dropdowns (the user's vehicles, fuels, all expense categories, payment methods, yes/no), a "How to fill" sheet and a hidden marker sheet. Headers and lists follow the app language; either language imports. Layout in `docs/import-template.md`.
- Duplicates are skipped: same vehicle and day, plus the same odometer and quantity for a fill-up, or the same category and amount for an expense. Unknown expense categories go under Other, with the original name kept in the notes. Up to 10,000 rows per file.

**F-13.3 PDF reports (PRO, R2 with F-19):**
- **Monthly/yearly vehicle report**
- **Seller's report:** service history, km and documents — prices hidden, Fuelio parity
- **Business mileage report** (F-07.9)

FREE users can generate a text/CSV version of each. ✅ built (free text/CSV versions: shared as text or saved as CSV from Export & reports; PDF waits for Pro, F-19)

**F-13.4 GPX export** (F-07.8).

---

### F-14 Backup and sync (Google Drive) — FREE backup R1 · PRO multi-device sync R2 ✅ built R1 scope (M7: Credential Manager + AuthorizationClient, Drive REST v3 app folder over OkHttp, gzip JSON snapshots with every table and tombstones, Argon2id + AES-256-GCM, content-addressed attachments with HMAC names, retention 10 + monthly, WorkManager schedules and constraints, local backup file. Restore is one Room transaction rather than a temp-file swap: same all-or-nothing result without restarting the app. "Export a visible copy to Drive" ✅ 13 Nov 2026: "Save a copy to My Drive" on the Backup screen asks for `drive.file` on first use and saves the backup snapshot (encrypted when backups are) as one file, `fuelwise-backup.json.gz`, in a "Fuelwise backups" folder, replaced on each save (owner choice); restored with "Restore from file". Multi-device sync is R2)

- **F-14.1 Storage location:**
  - The user's own Google Drive, **appDataFolder** (scope `drive.appdata`, classified non-sensitive by Google → basic OAuth verification only, no security assessment).
  - It's a hidden app folder; the user doesn't see the files in Drive. The settings screen says so, and offers "Export a copy to Drive (visible)" using `drive.file` (one tap, no picker; owner decision 13 Nov 2026) if the user wants a visible file. ✅ built
- **F-14.2 Sign-in:** Credential Manager "Sign in with Google" for identity, then `AuthorizationClient` to request the `drive.appdata` scope. No app account, no backend.
- **F-14.3 Frequency (user setting):**
  - After every change (debounced 2 min)
  - Daily (default)
  - Weekly
  - Manual only
  - Constraints: Wi-Fi only (default off), while charging (default off).
  - Implemented with WorkManager unique periodic + one-time work.
- **F-14.4 Snapshot format:**
  - `snapshot-<utc>-<deviceId>.json.gz`, schema-versioned: all entities plus settings, no derived data.
  - Attachments uploaded separately, content-addressed by SHA-256, so they upload only once.
  - Keep the last 10 snapshots plus monthly snapshots for 12 months.
- **F-14.5 Encrypt backups (optional):**
  - Passphrase-derived key (Argon2id) encrypts snapshots and attachments with AES-256-GCM.
  - Required to back up the documents vault.
  - **If the passphrase is lost, the backup is unrecoverable** — explicit warning, and the user confirms by re-typing.
- **F-14.6 Multi-device sync (PRO, R2):**
  - Every row has a UUIDv7 `id`, `updatedAt` (UTC ms), `deviceId` and `deletedAt` (tombstone).
  - Devices upload change-sets (`changes-<deviceId>-<seq>.json.gz`) and merge others' change-sets with **row-level last-writer-wins** (tie-break on deviceId).
  - Compaction: a full snapshot every 200 change-sets.
  - Conflicts are logged, not shown, unless a row is edited on two devices within 60 s.
- **F-14.7 Restore:**
  - On first run, after sign-in, detect existing backups and offer restore (latest or choose a date).
  - Restore is atomic: write to a temp DB, validate, swap.
- **F-14.8 Status UI:** last successful backup time, size, next scheduled run, error with a fix action (re-auth, storage full, offline).
- **F-14.9 Local backup:** "Save backup file" to any folder via SAF, for users who refuse Google sign-in.

**AC:**
- Kill the app mid-upload and the next run completes.
- Restore on a second device produces identical stats (golden check: totals, efficiency average, cost/km).
- 5 years of data for 3 vehicles (≈1,500 entries, 300 photos) backs up in < 60 s on 4G after the first run.

---

### F-15 Scanning (on-device OCR) — FREE · R1 ✅ built (pump meter, receipt and odometer scan with confirm step; photo attach. 13 Nov 2026 (owner field test): reading cropped to a dispenser-shaped guide, 1280×720 live frames with contrast and segment-gap clean-ups, and a "Snap" full-resolution photo fallback; see docs/scan-tuning.md. Open: the ≥85% AC on 50 real photos (D9) — parser tuned on text fixtures only, see docs/scan-tuning.md; ML Kit telemetry dependency to decide, PR notes)

- **Pump meter scan:**
  - Camera frame on the dispenser display.
  - ML Kit Text Recognition (on-device, offline) extracts the three numbers (amount ₹, volume L/kg, rate ₹/unit).
  - Validate with the price triangle (|q × p − t| ≤ ₹1) before auto-filling. Otherwise ask the user to confirm the fields individually.
- **Receipt scan:** extract date, total, quantity, rate and station name (Fuelio Pro parity, free here).
- **Odometer scan:** read the cluster's odometer digits; pick the longest digit run ≥4 digits near the "km" glyph; always confirm.
- The photo is attached to the entry (optional, setting).

**AC:** On a set of 50 real pump-display photos (collect before tuning), ≥85% auto-fill all three fields correctly. All processing is on-device, verified with network disabled.

---

### F-16 Widgets, shortcuts and notifications — R1 ✅ built (free part: Quick add, Status and Trip controls widgets, "Log fuel" and "Start trip" tiles, app shortcuts; Pro widgets come with billing F-19 in R2)

| Surface | Tier |
|---|---|
| Quick Add widget (2×1): Fuel / Charge / Expense / Trip ✅ built | FREE |
| Status widget (2×2): ₹/km this month, last efficiency, next due item ✅ built | FREE |
| Trip controls widget ✅ built | FREE |
| Dashboard widget (4×2): spend, efficiency trend sparkline, range left | PRO |
| Consumption widget | PRO |

Other surfaces:
- **Quick Settings tile:** "Log fuel", "Start trip".
- **App shortcuts** (long-press icon): Add fuel, Scan pump meter, Start trip, Documents.
- **Notification channels:** Reminders, Trip recording, Automatic trips (R1), Fill-up prompts (R1), Backup status, Price alerts, Weekly digest, Monthly recap. Each is individually toggleable.
- **Quick Settings tile (R1, with F-21.3):** "Pause automatic trips".

Built with Jetpack Glance.

---

### F-17 Recap, Wrapped and milestones — FREE · R1 (Wrapped in R2, timed for December) ✅ built (M5: recap card with share and save, milestones; the 1st-of-month recap notification arrives with notifications in M6)

- **Monthly Recap** (1st of month notification, opt-in): spend, km, ₹/km, best tank, change vs last month. Rendered as a shareable 9:16 image card. No personal data on the card by default; the vehicle name is optional.
- **Drive Wrapped** (yearly, December): 5–6 story cards with km driven, ₹ spent, best efficiency month, most visited station, longest trip, CO₂ estimate.
- **Milestones** (earned, not streaks): first 1,000 km logged, best-ever tank, 1 year of logging, 10,000 km. Shown once as a subtle sheet.

---

### F-18 Settings, units and localisation — R1 ✅ built (units: owner decision 20 Oct 2026, R1 shows km and litres everywhere and offers only km/L or L/100 km, with the kg and kWh variants, applied on Home, Logbook, Insights charts and cards, recap, reward, trips and the Status widget; entry fields stay in km and litres. Miles, gallons and mpg are kept in core:domain and the proto for later. Weekly digest ✅ 20 Oct 2026: Monday notification for the selected vehicle from the daily check. Location & trips settings (F-21.3/21.6) ✅ built with F-21, moved to Trips → gear on 12 Nov 2026 (user feedback; Settings keeps a "Trip settings" row); crash reports not shown)

- **Units:**
  - Defaults: km, L, kg (CNG), kWh, km/L, km/kg, km/kWh.
  - Alternatives: L/100km in R1; mi, gallons and mpg later (R1 decision, 20 Oct 2026).
  - Settable per vehicle.
- **Currency:** INR default. Currency stored per entry for future-proofing.
- **Number format:** Indian grouping (₹1,23,456.78). Dates `16 Oct 2026`. 12/24-hour follows the system.
- **Languages at launch:** English (India), Hindi. R2: Tamil, Telugu, Kannada, Marathi, Bengali.
- **Theme:** light / dark / system; optional Material You dynamic colour (off by default to preserve brand).
- **Privacy:**
  - App lock (BiometricPrompt).
  - Hide amounts on Home (privacy blur).
  - "Delete all data", with a sub-option to delete Drive backups too.
- **Home city** for prices; **home charging tariff**; **UPI VPA** for trip split.

---

### F-19 Pro and billing — R2 (moved from R1, 23 Oct 2026)

**R1 behaviour (D15):** no billing and no paywall. Pro features that already exist in the UI (the F-06.4 Pro insight cards) show as "Coming soon": no lock icon, no price, nothing tappable that leads to a purchase.

- Google Play Billing.
- **Products** (prices are a proposal, see §13):
  - Monthly ₹49
  - Yearly ₹299 with a 7-day free trial
  - Lifetime ₹999 (one-time)
- **Paywall rules:**
  - Shown only when the user taps a PRO feature, or from Settings → Pro.
  - Never at launch, never as an interstitial.
  - States what's free forever.
- Restore purchases; Pro status cached offline (grace 7 days); entitlements verified with Play Billing on device. No server; accepted risk.
- **No ads, ever.** It's a positioning commitment, so it's written into the store listing.

---

### F-20 Android Auto — Later
Point-of-interest category app (fuel stations with prices). Blocked on station-level data. Revisit after the crowdsourcing decision (§13).

---

### F-21 Location intelligence — FREE · R1 — re-scoped 23 Oct 2026 (D15); F-21.1 moved to R1 13 Nov 2026 (D17)

Decisions behind this section: D11 (free), D12 (OpenStreetMap + history only, no Google Places), D13 (automatic trips are the app's single declared background-location feature).

**F-21.1 Station auto-detect when logging (R1, D17)** ✅ built 13 Nov 2026 (single fix when a new fill-up or charge sheet opens; bundled list + the user's own past fill-ups with a name and position, ranked as below; chip row with "Other"; a "Detect station" chip asks for while-in-use location when it isn't allowed yet; the chosen station's position is saved, or the phone's when the name was typed, which is how corrections are learned (no separate store). Corrections can also be made later from fill-up details ("Change station", with "Station data © OpenStreetMap contributors"). Not yet: the back-dated trip-stop fallback (back-dated entries just skip detection), brand-aware premium-grade labels, and the 30-fill Bengaluru AC run. The monthly list feed stays R2)
- **Trigger:** the Add fill-up or Add charge sheet opens.
- **Location:** request a single current location (balanced priority, 10 s timeout, max age 2 min).
  - Needs while-in-use location only. No background permission.
  - If permission is denied or the fix times out, the station field stays empty and editable; logging is never blocked.
- **Matching:** within 150 m (widen to 300 m if nothing is found), rank candidates by:
  1. Stations the user has used before (strong boost)
  2. Distance
  3. Fuel-type fit: CNG vehicle → stations tagged with CNG; EV → charging points
- **UI:**
  - Pre-select the top candidate as a chip ("HP · Indiranagar").
  - Show up to 2 alternatives plus "Other / type name".
  - GPS in dense Indian streets can be 20–50 m off, and pumps often face each other across a road, so the alternatives are always shown.
- **Learning:** a user's correction is stored as a personal station record (name, brand, location). It wins over the station list for that spot next time.
- **Brand-aware defaults:** the station's brand pre-selects the premium-grade chip label (IOCL → XP95, BPCL → Speed, HPCL → Power). The default grade itself doesn't change.
- **Back-dated entries:** when the entry time is more than 30 minutes in the past, don't use the current location. If an automatic trip (F-21.3) has a stop near that time, use the stop's location; otherwise leave the field empty.

**AC (F-21.1)**
- The station chip appears within 2 s of the sheet opening on a mid-range device with a GPS fix available.
- The correct station is pre-selected in ≥80% of cases on a 30-fill test in Bengaluru, and is within the 3 shown options in ≥95%.
- Works with mobile data off (offline list).

**F-21.2 Offline station list (R1, bundled; D16)** ✅ built 23 Oct 2026 (19,956 stations, 297 KB gzip, from `tools:stations` via Overpass; in-memory grid lookup on the phone; ODbL attribution in Settings → About and `assets/licenses/`; D14 audit template in docs/osm-coverage.md, results still to record)
- **R1 scope:** the list ships inside the APK and is refreshed only with app updates. In R1 its only user is F-21.4 fill-up detection, offline, on the device. The feed refresh below waits for D3 and comes in R2, with the station chip (F-21.1).
- **Source:**
  - OpenStreetMap features tagged `amenity=fuel` and `amenity=charging_station` within India.
  - Fields kept: name, brand, operator, fuels (e.g., `fuel:cng`, `fuel:diesel`), location.
- **Packaging:**
  - Compact on-device file, bundled in the APK. R1: refreshed with each app update. R2: also refreshed monthly through the same static public feed as fuel prices (F-09.2).
  - The whole India file is downloaded, so no location is sent.
  - Target < 3 MB compressed. Measure before committing.
- **Licence:**
  - OpenStreetMap data is under ODbL. Show "© OpenStreetMap contributors" in Settings → About (R1) and in the station picker's info sheet (R2, with F-21.1).
  - Keep the attribution and licence text in `assets/licenses/`.
- **Coverage risk:** Indian coverage in OSM is uneven, so personal history (F-21.1) carries the weight early on.
  - Before build, audit Bengaluru: compare OSM stations against 30 known pumps and record the hit rate in `docs/osm-coverage.md`. Repeat for Delhi and Mumbai before launch.
  - The user can submit nothing back to OSM from the app in R1 or R2. Contributing fixes upstream is a Later item.

**F-21.3 Automatic trips (R1, FREE)** ✅ built 23 Oct 2026 (activity transitions + car Bluetooth via Companion Device Manager, setup with disclosure and one-tap fallback, pause from Home, Settings and a QS tile, "Not my drive" / "Change vehicle"; the battery-saver step arrives with F-21.7. Device runs for the AC still open)
- **Opt-in:** off by default. Enabled from a dedicated setup screen (design.md screen 32) that shows Play's required prominent disclosure **before** any permission prompt.
- **Start signals** (any one):
  1. Android activity detection reports the user started travelling in a vehicle.
  2. The phone connects to the vehicle's paired Bluetooth (cars), set per vehicle. Uses Companion Device Manager, which is allowed to start foreground services from the background. Note: starting the service is not the same as reading location — reading location while the app is in the background still needs `ACCESS_BACKGROUND_LOCATION`.
- **Starting the trip:** a start signal launches the trip recorder as a foreground service (`foregroundServiceType="location"`) with an ongoing notification.
  - Android allows this background start when triggered by an activity-recognition transition event.
- **During the trip:**
  - Location every ~5 s or ~25 m, high accuracy.
  - Delivered to the app in batches (max delay 60–120 s) so the CPU rarely wakes.
  - Points written to the database on every batch, which also gives crash resilience (F-07.3).
- **Stop signals:**
  - Leaving the vehicle (activity transition), or no movement > 50 m for 5 minutes, or Bluetooth disconnect.
  - Trips shorter than 500 m or 2 minutes are discarded.
- **Vehicle assignment:**
  - Bluetooth match → that vehicle.
  - Otherwise, the user's default vehicle for the time-of-day pattern (learned from history).
  - Otherwise, the default vehicle.
  - The user can re-assign from the trip card. Two-wheeler and car trips are told apart only by Bluetooth or user correction. Don't guess from speed.
- **Outside trips:** zero location requests.
- **Controls:**
  - A "Pause automatic trips" quick-settings tile and Home toggle: for 1 hour, until tomorrow, or until turned back on.
  - Trips recorded while the user was a passenger can be deleted or marked "Not my drive"; that feedback isn't used for anything else.
- **Phone-maker battery savers:** see F-21.7.

**AC (F-21.3)**
- On 10 test drives, ≥9 trips start within 2 minutes of departure and end within 3 minutes of arrival, on Pixel, Samsung, and one of Xiaomi/Realme/Vivo.
- Distance within ±3% of the odometer on a 20 km drive.
- No location request is active when no trip is recording (verified in `dumpsys location`).
- Battery: record drain per hour of driving and per day of no driving on 3 devices. Daily drain with no driving must be indistinguishable from the app being uninstalled. Log results in `docs/perf.md`.

**F-21.4 Fill-up detection prompt (R1, FREE)** ✅ built 23 Oct 2026 (stops of 2–15 min, or the trip end, within 40 m of a bundled-list station, CNG and EV fit; one prompt after the trip with "Log it" / "Not a fill-up"; ±2 h already-logged skip, 1 per vehicle per 6 h, 3 rejections silence a station; pre-fills station, time and vehicle, odometer stays the F-21.5 hint. Personal stations aren't learned yet: without the R2 station chip a prompt can only name a station already in the list. The 4-week dogfood AC is open)
- **Station source (D16):** the bundled F-21.2 OpenStreetMap list, matched on the device. No Google Places, no network lookup. Stations the user logged from a prompt or picked by hand add to it. Until F-21.1 ships in R2, those personal stations come only from fill-ups logged through a prompt.
- **Detection:** during an automatic trip (or at its end), a stop of 2–15 minutes within 40 m of a station from F-21.1/F-21.2 is a **likely fill-up**.
- **Prompt:** one notification after the trip ends: "Filled up at HP, Indiranagar? Tap to log." It opens the Add fill-up sheet pre-filled with:
  - Station, time and vehicle
  - The estimated odometer (F-21.5) as a hint, never as a value
- **Never auto-saves.** The notification is dismissable, with a "Not a fill-up" action.
- **Learning:**
  - "Not a fill-up" on the same station 3 times → stop prompting for that station.
  - Prompts are skipped when a fill-up was already logged for that vehicle within ±2 hours.
- **Rate limit:** at most 1 prompt per vehicle per 6 hours.

**AC (F-21.4)**
- On a 4-week internal dogfood, ≥70% of actual fill-ups get a prompt, and ≤1 false prompt per user per week.

**F-21.5 GPS odometer estimate (R1)** ✅ built 23 Oct 2026 (GPS and automatic trips since the latest reading, scaled by a per-vehicle factor learned from covered intervals between readings, clamped 0.9–1.2; derived each time rather than stored. Feeds the fill-up hint, odometer reminders and range left; falls back to km/day without recordings)
- Between two typed odometer readings, sum automatic-trip distances to estimate today's odometer.
- Calibrate against the next typed reading: store a per-vehicle correction factor (GPS km vs odometer km).
- Used for: the odometer hint in F-02.3, odometer-based reminders (F-11.3), range left.
- **A typed odometer always wins.** The estimate is never written as an entry.

**F-21.6 Location privacy and retention (R1)** ✅ built 23 Oct 2026 (raw points were already deleted at finish, so retention applies to the saved encrypted route; private places are stored Tink-encrypted and trim route ends at save; routes saved before a place was added aren't re-trimmed)
- **Storage:** raw trip points stay on the device and are encrypted at rest (same key scheme as F-12).
- **Retention:** default "keep raw routes for 90 days, then keep only trip summaries" (distance, duration, start/end area, cost). Options: 30 days / 90 days / 1 year / forever.
- **Backup:**
  - Trip summaries are backed up with everything else.
  - Raw routes are backed up only if "Encrypt backups" (F-14.5) is on.
- **Places that are never recorded (optional):** the user can mark home or other spots; points within 200 m are trimmed from route ends so the start/end of every trip doesn't reveal exact addresses in shared GPX/maps.
- **Delete:** "Delete all location history" in Settings, separate from "Delete all data".

**F-21.7 Phone-maker battery-saver guidance (R1)** ✅ built 23 Oct 2026 (steps for Xiaomi, Samsung, OPPO/realme/OnePlus, vivo/iQOO, Huawei/Honor and others; deep links with fallback to the system battery screen; "Done — test it" checks Unrestricted battery use and no background restriction, a maker's autostart switch can't be read; health check turns the Home pill amber)
- Many Android phones sold in India stop background apps aggressively, which kills automatic trips.
- **Guidance:** during automatic-trip setup, detect the manufacturer and show brand-specific steps (with a deep link to the battery-optimisation settings screen where one exists).
  - Use the system settings intent; do **not** declare `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` without first checking Play's acceptable-use policy for it.
- **Health check:** if activity detection hasn't delivered any event for 3 days while the user has logged fill-ups (so they're clearly driving), show a Home banner: "Automatic trips may be blocked by battery saver — fix it".

---

## 6. Free vs Pro summary (proposal)

**Free forever:**
- Unlimited vehicles; fuel/EV/CNG logs; expenses
- Consumption and cost engine; all core stats and charts
- Reminders; documents vault; Drive backup on schedule
- CSV import/export; GPS and manual trips; trip split; combined trips map (heatmap, R1)
- City fuel prices; FASTag log and parser (parser R2); OCR scanning
- Automatic trips, fill-up detection prompts and GPS odometer estimate (R1); station auto-detect (R2)
- Monthly recap; quick widgets; themes; app lock

**Pro (all R2, with F-19 billing):**
- Multi-device sync (R2)
- Trip planner with stop suggestions and border-price tips (R3)
- Advanced insights (fuel-grade, CNG saving, EV vs petrol, forecasts, vehicle compare)
- PDF reports (seller, business mileage, yearly)
- Dashboard and consumption widgets (the combined trips map moved to Free in R1, 12 Nov 2026)
- Custom accent colours and app icons

Rationale: never paywall the user's own data or safety (reminders, backup), or anything that makes logging happen (scan, station detect, fill-up prompts) — logging consistency is the North-star. Charge for intelligence, convenience, and anything with a per-call API cost.

---

## 7. Data model (Room)

All IDs are UUIDv7 strings. Money is `Long` in **paise**. Distances are `Double` km. Quantities are `Double` in the canonical unit (L, kg, kWh). Timestamps are `Long` epoch ms UTC plus a `zoneId` string. Every syncable table has `createdAt`, `updatedAt`, `deviceId` and `deletedAt?`.

| Entity | Key fields |
|---|---|
| `vehicle` | id, name, type, make, model, variant, year, regNo, emissionNorm, purchaseDate, purchaseOdo, purchasePricePaise, claimedEfficiency, photoAttachmentId, accentColor, archived, sortOrder |
| `tank` | id, vehicleId, fuelType, defaultGrade, capacity, unit, isPrimary, usableBatteryKwh (EV) |
| `refuel` | id, vehicleId, tankId, dateTime, zoneId, odometer, quantity, unitPricePaise, totalPaise, discountPaise, paidPaise, isFull, missedPrevious, grade, stationName, stationBrand, lat, lng, paymentMethod, priceSource, notes, socStart, socEnd, chargerType, chargeDurationMin, operator |
| `expense` | id, vehicleId, categoryId, date, odometer?, amountPaise, paymentMethod, notes, tripId?, tollPlaza?, recurrenceId?, isAutoCreated |
| `expense_item` | id, expenseId, label, kind (part/labour), qty, amountPaise |
| `category` | id, name, icon, color, isSystem, isHidden, includeInCostPerKm |
| `recurrence` | id, vehicleId, template (json), every, unit, nextDue, endDate? |
| `trip` | id, vehicleId, startTime, endTime, startOdo, endOdo, distanceKm, purpose, notes, polylineAttachmentId?, estCostPaise, status (recording/paused/done/interrupted) |
| `trip_point` | tripId, t, lat, lng, accuracy, speed (transient; compacted into polyline on finish; raw kept per F-21.6 retention) |
| `trip` (extra fields) | source (manual / gps / auto), startSignal (activity / bluetooth / user), notMyDrive |
| `trip_stop` | id, tripId, startTime, endTime, lat, lng, stationRef?, likelyFillUp, promptState (none / shown / logged / dismissed / notFillUp) |
| `station_osm` | osmId, name, brand, operator, fuels (bitset), lat, lng, datasetVersion (reference data, **not synced**; read-only bundled DB or file) |
| `station_user` | id, name, brand, lat, lng, fuels, osmIdOverride?, useCount, lastUsedAt, suppressFillUpPrompt (syncable) |
| `vehicle` (extra fields) | bluetoothDeviceAddress? (via Companion Device Manager association id), autoTripEnabled |
| `reminder` | id, vehicleId, type, title, dueDate?, dueOdo?, repeatEveryKm?, repeatEveryMonths?, notifyOffsets, lastDoneAt?, snoozedUntil?, documentId? |
| `document` | id, vehicleId?, type, number, issuer, issueDate, expiryDate, meta (json), encrypted attachment ids |
| `attachment` | id, ownerType, ownerId, mime, sha256, sizeBytes, localPath, uploaded |
| `fastag_account` | id, vehicleId, issuer, tagLast4, balanceAnchorPaise, anchorDate, lowBalanceThresholdPaise |
| `fastag_recharge` | id, fastagAccountId, date, amountPaise, notes |
| `fuel_price` (Room v7) | cityId, fuel, epochDay, pricePaise, origin (`Manual` typed by the user, or `Feed`), plus sync columns. **Synced and backed up**: typed prices are user data. A typed price for a day is never overwritten by the feed (docs/price-feed.md). |
| `sync_state` | deviceId, lastSnapshotAt, lastChangeSeq, remoteCursor (json) |

Settings live in DataStore (Proto), are included in the backup snapshot and excluded from sync merges except an allow-list.

---

## 8. Non-functional requirements

| Area | Requirement |
|---|---|
| Performance | Cold start < 1.5 s on a mid-range device (Snapdragon 6-series / Dimensity 7000-class, 6 GB RAM). Add-fill sheet opens < 150 ms. Baseline Profiles shipped. |
| Size | Download < 20 MB (ML Kit text model bundled for offline use is ~4 MB; prefer the bundled model for reliability). |
| Offline | 100% of logging, stats, reminders and documents work offline. Network is needed only for backup, prices, maps and planner. |
| Privacy | No analytics SDK that sends user content. Crash reporting is **opt-in** (see §13). Data safety form: no user content is collected; declare the ML Kit SDK diagnostics accepted on 20 Oct 2026 (§9) exactly as Google's current "ML Kit Play data disclosure" page lists them (check the page at release; don't guess the categories), the trip place-name lookups accepted on 12 Nov 2026 (§9: approximate location of trip ends, sent to Google through Android Geocoder while the setting is on), and crash logs only if crash reporting is ever turned on. |
| Security | Documents encrypted at rest; app lock; backups optionally encrypted; no secrets in the APK beyond restricted Maps SDK / Routes API keys (Android app restriction + API restriction). |
| Battery | Trips (manual or automatic): high accuracy at ~5 s / ~25 m with batched delivery (60–120 s). Zero location requests outside trips. Measure drain on 3 devices (incl. one Xiaomi/Realme/Vivo) per release and keep a log in `docs/perf.md`. |
| Accessibility | TalkBack labels on every interactive element; 48 dp targets; WCAG AA contrast; works at 200% font scale; charts have a data-table alternative. |
| Reliability | Crash-free sessions ≥ 99.5%. Zero data-loss bugs tolerated; every migration has a test. |
| Compatibility | minSdk 26 (Android 8.0). targetSdk = the current Google Play requirement at release. |

---

## 9. Play Store compliance checklist

| Item | Decision |
|---|---|
| `ACCESS_FINE/COARSE_LOCATION` | While-in-use: manual GPS trips via foreground service (R1); station auto-detect and fill-up tagging (R1 since 13 Nov 2026, D17), asked from the sheet's "Detect station" chip, never at app start |
| `ACCESS_BACKGROUND_LOCATION` | R1 (since 23 Oct 2026, D15), for **one declared feature: "Automatic trip log and fill-up detection"** (F-21.3/21.4, both R1; D13). Requires the Permissions Declaration Form, a ≤30 s demo video showing the disclosure, the permission prompt and the feature working in the background, and the disclosure in the store description. Off by default. Submit for review early with a closed-test build — expect a possible rejection round. Any new background-location use later needs a new declaration. |
| `ACTIVITY_RECOGNITION` (runtime, Android 10+) | R1, automatic trips only. Asked on the automatic-trip setup screen after the disclosure. |
| Foreground service type `location` + `FOREGROUND_SERVICE_LOCATION` | Declare in manifest and Play Console (Android 14+ FGS type declaration) |
| Companion Device Manager | R1, Bluetooth trip start. Declare `REQUEST_COMPANION_START_FOREGROUND_SERVICES_FROM_BACKGROUND` only if needed after testing; check policy first. |
| Battery optimisation | Open the system settings screen via intent. Don't declare `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` without checking Play's acceptable-use rules. |
| OpenStreetMap data (R1, bundled) | ODbL attribution in Settings → About (R1) and the station picker info sheet (R2) |
| `POST_NOTIFICATIONS` | Asked contextually when the first reminder is created |
| Exact alarms | **Not used.** WorkManager / inexact alarms only. |
| `CAMERA` | Asked on first scan |
| Photo access | Android Photo Picker. No broad storage permissions. |
| `BLUETOOTH_CONNECT` | R1, auto-trip only |
| SMS / call log / notification listener | **Never** |
| `SYSTEM_ALERT_WINDOW` | **Never** |
| Google OAuth | `drive.appdata` (non-sensitive) plus optional `drive.file`. `drive.file` is asked only when the user taps "Save a copy to My Drive" (F-14.1, built 13 Nov 2026); it creates one folder and one file, same `www.googleapis.com` Drive v3 endpoints. Brand verification only. |
| Network endpoints (M7) | `www.googleapis.com` Drive v3 only (`/drive/v3/files`, `/upload/drive/v3/files`), with the user's own token, app folder only. No other user-data endpoint. |
| New libraries (M7) | Credential Manager, Google ID, Play services auth (sign-in and the Drive scope, in the stack), OkHttp (in the stack), BouncyCastle `bcprov` for Argon2id passphrase derivation (the stack names Argon2id; Tink has no Argon2), Secrets Gradle Plugin (CLAUDE.md). |
| Network endpoints (M8) | ✅ Approved 19 Oct 2026: Google Maps SDK for Android tile and map data servers, for map display only, with the restricted `MAPS_API_KEY`. Wired in M8 slice 3 (manifest meta-data from `local.properties`). The user's own location layer is never shown. No coordinates go to any lookup API (no Places, no geocoding). Exception from 12 Nov 2026: trip place names, below. |
| New libraries (M8) | ✅ Approved 19 Oct 2026: `play-services-location` (Fused Location Provider, in the stack) for GPS trips; `maps-compose` (pulls in `play-services-maps`, in the stack) for trip and Logbook maps. Added in M8 slices 2 (`core:location`) and 3 (`core:ui`, maps-compose 8.6.0). |
| Permissions (M8) | ✅ Approved 19 Oct 2026: `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` (while-in-use, asked on Start trip), `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_LOCATION`. No background location in R1. Added in M8 slice 2 (declared in `core:location`). |
| New libraries and permissions (M10/M11) | ✅ Approved 19 Oct 2026: ML Kit Text Recognition with the **bundled** model (offline) and CameraX for F-15, with `CAMERA` asked on first scan; `androidx.biometric` for the F-18 app lock, with `USE_BIOMETRIC` (install-time); Jetpack Glance for the F-16 widgets. |
| Permissions (M13, automatic trips) | ✅ Approved 23 Oct 2026 (owner, all options): `ACCESS_BACKGROUND_LOCATION`, `ACTIVITY_RECOGNITION` (+ `com.google.android.gms.permission.ACTIVITY_RECOGNITION` up to Android 9), `BLUETOOTH_CONNECT` and the Companion Device Manager presence permissions for car-Bluetooth starts. Activity detection comes from `play-services-location`, already approved; no new library. `RECEIVE_BOOT_COMPLETED` (already merged in by WorkManager) re-registers detection after a reboot. Declared in `core:location`; F-21.3 slice 1 adds all but the Bluetooth ones. Car-Bluetooth slice (23 Oct 2026): `REQUEST_OBSERVE_COMPANION_DEVICE_PRESENCE` and `REQUEST_COMPANION_START_FOREGROUND_SERVICES_FROM_BACKGROUND` (normal permissions); `BLUETOOTH_CONNECT` turned out unnecessary (the system chooser and presence events give the car, the app never reads Bluetooth devices) and is not declared. |
| ML Kit usage logging (F-15) | ✅ Accepted 20 Oct 2026: `com.google.mlkit:text-recognition` pulls in Google's SDK usage logging (`com.google.android.datatransport` transport-runtime / backend-cct and Firebase encoders, through `mlkit:common`). It sends ML Kit API usage and performance diagnostics to Google. Recognition itself runs on the device: camera images and recognised text are not part of that logging (per Google's ML Kit documentation; recheck when upgrading ML Kit). This is the one exception to "no data leaves the device except the user's Drive" (CLAUDE.md rule 5): disclosed in the Data safety form (see §8 Privacy) and the privacy policy. No other SDK may add logging without a new approval. |
| Network endpoints (F-09) | None yet. D2/D3 are open: the price-feed client is built but switched off (`FeatureFlags.price_feed`) with no URL. The feed request must carry no location or identifiers; whole file, filtered on device. Approval of the feed host is still needed before any URL is added. |
| Trip place names (F-07.7) | ✅ Approved 12 Nov 2026 (owner): Android `Geocoder` reverse-geocodes a recorded trip's start and end so the list shows "From → To". On most phones this goes to Google. Only the two ends, rounded to ~110 m; an end within 400 m of a private place uses the place's name and is never sent; never the route. "Place names for trips" in Trip settings, on by default, off stops all lookups. No new permission or library (`android.location.Geocoder`). The one exception to CLAUDE.md rule 5; declare it in the Data safety form (approximate location, shared with Google for app functionality) and the privacy policy. |
| New libraries (F-07.7) | ✅ Approved 12 Nov 2026 (owner): `com.google.maps.android:maps-compose-utils` 8.6.0 (pulls in android-maps-utils) for heatmap tiles on the consolidated trips map, in `core:ui`. Drawing only, no network calls of its own beyond the Maps SDK tiles already approved. |
| Account deletion policy | No accounts, so it's not applicable. Still provide in-app "Delete all data, including Drive backups". |
| Target audience | 18+ (driving); not designed for children |
| Store listing | No competitor names in title or short description. "No ads. Your data stays with you." |

---

## 10. Release plan

| Release | Scope | Exit criteria |
|---|---|---|
| **R1 — Launch** | F-01–F-07, F-21.1–21.7 (station auto-detect (D17), bundled offline station list, automatic trips, fill-up detection, GPS odometer estimate, location privacy and retention, battery-saver guidance), F-09, F-10.1–10.3, F-11, F-12, F-13 (no PDF), F-14 (backup, restore, encrypt; no multi-device), F-15, F-16 (free surfaces), F-17 (monthly recap, milestones), F-18 (EN + HI). No billing; Pro cards show "Coming soon". | Golden tests green; closed test with 20+ real users for 14 days (Play requires a closed test for new personal developer accounts — verify current rule); median fill-up time ≤10 s in usability tests. **Play background-location approval received.** F-21.3 and F-21.4 ACs met. |
| **R2** | The monthly station-list feed refresh (F-21.2, with D3); F-10.4 FASTag share parser; F-19 Pro and billing (PDF reports, Pro widgets, Pro insight cards); F-14.6 multi-device sync; F-10.5 statement import; regional languages; Drive Wrapped (December) | Sync soak test: 3 devices × 2 weeks, zero lost rows. F-21.1 AC met. |
| **R3** | F-08 trip planner (Routes API; stations from the offline list), border-price tips | Routes API cost per Pro user/month within budget (§13) |
| **Later** | Station-level crowdsourced prices (needs backend + moderation), Android Auto POI app, OBD-II Bluetooth (fuel level, real odometer), on-device LLM Q&A over own data, iOS | Decided after R2 metrics |

---

## 11. Monetisation (proposal)
- Freemium with Pro subscription and lifetime; **no ads**.
- **India pricing proposal:** ₹49/month, ₹299/year (7-day trial), ₹999 lifetime. Fuelio has no lifetime option — the lifetime SKU is a deliberate differentiator for subscription-fatigued users.
- **Expected conversion is low** (utility apps typically convert low single-digit % of actives). Treat Pro as covering costs and signalling quality, not as a business on its own. The real upside, if any, is a later India-specific B2B2C play (fleet / reimbursement reports, OEM/insurer partnerships) — out of scope here.

---

## 12. Risks and the weakest assumptions

1. **"Users will log consistently."** This is the biggest risk; every number depends on it. Mitigations: OCR scan, price-triangle defaults, odometer prediction, the post-save reward, widgets, and reminders that pull users back. Measure the North-star (§3) from week 1 via an opt-in, on-device-aggregated metric only.
2. **City price data licensing.** A free, licensed, city-wide official feed may not exist. Third-party APIs have patchy coverage (one checked API showed only Delhi diesel populated). If no clean source exists, R1 ships with "your price" only plus a manual-entry city price, and F-09 moves to R2.
3. **OCR accuracy on Indian pump displays** (7-segment LEDs, glare). Mitigation: collect 50+ photos before building, and always offer a confirm step.
4. **Bi-fuel efficiency honesty.** Users want a precise CNG km/kg; the physics of shared distance won't give it. Keep cost/km as the hero metric.
5. **Park+/CarInfo add a cost tracker.** Plausible. Our defence is privacy (no account, no data harvest), speed, and accuracy, not feature count.
6. **Play rejects the background-location declaration.** Play's policy text singles out passive route tracking and start/stop-driving detection for close review. Mitigation: one clearly scoped declared feature (D13), a clean disclosure and video, early submission. Fallback if rejected: no background location at all. When the car's Bluetooth connects (or driving is detected), post a "Start trip?" notification; tapping it starts the recorder with while-in-use access (user interaction with a notification is an allowed start). Fill-up prompts then work only on trips started this way. Manual trips never depend on approval. Since automatic trips moved to R1 (D15), a rejection blocks launch unless R1 ships with this fallback.
7. **Phone-maker battery savers kill automatic trips** on popular Indian phones. Mitigation: F-21.7 guidance and health check; the AC requires testing on at least one such phone.
8. **OpenStreetMap station coverage in India is thin in places.** Mitigation: personal station history learns fast (most people use 2–4 pumps); coverage audit before build (F-21.2).
9. **Scope.** R1 as written is large for one builder. If time-boxed, cut in this order: F-17 → F-09. (F-10.4, F-19 with the Pro widgets, and F-21.1 already moved to R2 by D15.)

---

## 13. Open decisions (owner: Swastik)

| # | Decision | Options / recommendation |
|---|---|---|
| D1 | Product name and brand | Placeholder "Fuelwise". Needs name + trademark + Play search. |
| D2 | City fuel price source | (a) Licensed commercial API → our daily job → static JSON on a CDN. (b) PPAC public datasets (metros only). (c) Manual-only in R1. **Rec: evaluate (a) for coverage and terms; fall back to (c).** Do not scrape OMC sites without checking their terms. |
| D3 | Serverless host for the price feed | Cloudflare Worker + R2, or a Supabase Edge Function + Storage. Only public data passes through it. |
| D4 | Pricing | ₹49 / ₹299 / ₹999 proposed. Validate with 10 target users. |
| D5 | Multi-device sync: Free or Pro? | Rec: Pro. Single-device scheduled backup stays free. |
| D6 | OCR scanning: Free or Pro? | Rec: Free (it's the acquisition hook); Fuelio charges for it. |
| D7 | ✅ **Decided (17 Oct 2026):** crash reporting | **None in R1.** No crash SDK; the privacy-screen toggle is hidden until a provider is chosen. Revisit before the closed test. |
| D8 | Maps provider for trip/fill-up maps | Google Maps SDK (familiar, free map loads on Android SDK) vs MapLibre + OSM tiles. Rec: Google Maps SDK for map display; Routes API only for the R3 planner. Places is not used (D12). |
| D9 | Sample data collection | Fuelio/Drivvo/Simply Auto CSV exports; FASTag SMS formats from SBI, ICICI, HDFC, Axis, Airtel Payments Bank, Paytm (if still issuing), IDFC; 50 pump-display photos. Required before building F-13.2, F-10.4, F-15. |
| D10 | Insurance lead-gen in future | Out of scope. Any "renew" CTA requires an IRDAI-registered intermediary arrangement; keep reminder-only. |
| D11 | ✅ **Decided (16 Oct 2026):** location features tier | Free. Station auto-detect, automatic trips, fill-up prompts and GPS odometer estimate are all free. |
| D12 | ✅ **Decided (16 Oct 2026):** station data source | OpenStreetMap (offline, bundled) plus the user's own history. No Google Places anywhere in the app. |
| D13 | ✅ **Decided (16 Oct 2026):** background location scope | Automatic trips (with fill-up detection) are the app's single declared background-location feature. No other background-location use without a new declaration. |
| D14 | OSM coverage audit (action, owner: Swastik; needed before building F-21.2, now R1) | Check 30 known pumps each in Bengaluru, Delhi, Mumbai against OSM before building F-21.2. If hit rate < 60%, consider seeding personal history from the first 2 fill-ups only and lowering the F-21.1 AC. |
| D15 | ✅ **Decided (23 Oct 2026):** R1/R2 re-scope | R1 gains F-21.3 automatic trips, F-21.6 location privacy and retention, F-21.7 battery-saver guidance. R2 gains F-21.1–21.2 station auto-detect and offline station list, F-10.4 FASTag share parser, F-19 Pro and billing. Same day: F-21.4 fill-up detection and F-21.5 GPS odometer estimate moved to R1 too; R1 shows Pro cards as "Coming soon" (F-19). Consequence: R1 needs Play's background-location approval before launch (§9, §12.6). |
| D16 | ✅ **Decided (23 Oct 2026):** station source for F-21.4 in R1 | Option (b): the F-21.2 OpenStreetMap list comes into R1, bundled in the APK and refreshed with app updates; the station chip F-21.1 stays R2. Rejected: Google Places (sends stop coordinates to Google and is billed per call, against D12 and CLAUDE.md rule 5; the Maps SDK can't query its own POIs from code), personal history only (too slow to start), any-stop prompts (too many false prompts). |
| D17 | ✅ **Decided (13 Nov 2026, owner field test):** station auto-detect in R1 | F-21.1 moves from R2 to R1 so fill-ups record where they happened. UI: chip row (best match pre-selected, up to 2 alternatives, "Other"). No new permission (while-in-use location is already declared for trips), no endpoint, no library. The list feed refresh stays R2 with D3. |

---

## 14. Research notes (sources)

- Fuelio Play Store listing (feature list, "Pro features are free" legacy list, What's New: currency tool, smart bubble, widgets free/PRO, light theme, weather PRO, odometer prompt, receipt scanning), 5M+ downloads, 4.6★, updated Sep 2026 — https://play.google.com/store/apps/details?id=com.kajda.fuelio
- Fuelio site and FAQ (full-tank algorithm needs 2 full fills; bi-fuel; categories; permissions; prices) — https://fuel.io , https://fuel.io/faq.html , https://fuel.io/faq_fuel_consumption.html
- Fuelio Pro features (stations on route, route expense report, route settings, stop suggestions, custom vehicle values, station filter) — https://fuel.io/news_fuelio_pro_features.html
- Sygic press release, Pro launch June 2023, ~€9/yr, 3-day trial — https://www.sygic.com/press/fuelio-introduced-its-premium-cost-saving-features-for-planning-fill-ups-on-the-route-smarter
- App Store listing (units incl. kg/m³/kWh, Pro $2.99/mo, $14.99/yr) — https://apps.apple.com/app/id1487753318
- Trip Log changelog (GPS/manual, GPX, Bluetooth auto start, interrupted-trip restore, seller's report) — APKMirror changelogs
- Play SMS/Call Log permission policy (default-handler only; no alternative methods) — https://support.google.com/googleplay/android-developer/answer/16909972
- Drive API scopes (`drive.appdata` and `drive.file` non-sensitive) — https://developers.google.com/workspace/drive/api/guides/api-specific-auth
- MoRTH draft PUC validity changes (Jul 2026) — Autocar India, https://www.autocarindia.com/industry/govt-proposes-extending-pucc-validity-for-bs6-cars-from-1-to-3-years-440313
- Android for Cars supported categories (POI includes fuel) — https://developer.android.com/training/cars
- Park+ / CarInfo positioning — Play/App Store listings
- Starting foreground services from the background (activity recognition and geofence events exempt; background location access needs `ACCESS_BACKGROUND_LOCATION`) — https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start
- Activity Recognition Transition API — https://developer.android.com/guide/topics/location/transitions
- Location batching and background limits — https://developer.android.com/develop/sensors-and-location/location/battery/optimize
- Play background location policy (prominent disclosure wording, one declared feature, video) — https://support.google.com/googleplay/android-developer/answer/9799150
- OSM fuel stations: https://wiki.openstreetmap.org/Tag:amenity=fuel ; planned HP station import — https://wiki.openstreetmap.org/wiki/HP_fuel_station_import
