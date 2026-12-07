# RentSafeTO Explorer

## Overview

RentSafeTO Explorer helps Toronto renters check an apartment building before signing a lease. The City of Toronto publishes RentSafeTO registration and evaluation data, but it is split across datasets and difficult to search. Students and first-time renters are the most likely to miss it before signing a lease. This app puts the information in one place.

The domain is civic technology, housing, and open-data analysis. The application is a Java 11 Swing desktop application built with Clean Architecture. It reads the City of Toronto Open Data CKAN API and falls back to a bundled offline snapshot when the live service is unavailable.

**Current status:** search, building history, compare two buildings, and save/load/remove favourites are implemented.

## Quick start

You need Java 11 and Maven.

```bash
mvn clean test
mvn package
java -jar target/rentsafe-to-explorer.jar
```

Or open `src/main/java/app/Main.java` in IntelliJ and run it.

For terminal development without packaging:

```bash
mvn compile exec:java
```

## User interface

![Home screen](docs/images/home-screen.png)

![Search screen with BALLIOL results](docs/images/search-screen.png)

![Favourites screen](docs/images/favourites-screen.png)

![Building history screen](docs/images/history-screen.png)

![Compare buildings screen](docs/images/compare-screen.png)

The UI uses Java Swing with FlatLaf 3.8, a navy, blue, and grey theme, and the original teal and amber logo. Motion is limited to short screen fades, navigation transitions, and loading indicators. Search results expose the building ID through the Copy building ID button, the results context menu, and Ctrl+C. To capture deterministic screenshots, run with `-Drentsafe.animations=false`.

## Team

- Dong He
- Nicholas Cheng
- Belina Zhu
- Sophie Pigott

## User stories

| #   | Story                                                                                                                                                                  | Owner          |
| --- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------- |
| 1   | As a prospective tenant, I want to search for a rental building by address, ward, or building ID so that I can check its evaluation history before booking a viewing.  | Dong He        |
| 2   | As a prospective tenant, I want to view a building's evaluation scores, deficiencies, and score history so that I can understand its condition and enforcement record. | Belina Zhu     |
| 3   | As a prospective tenant, I want to compare two buildings side by side, including their scores and ward benchmark, so that I can choose between them.                   | Nicholas Cheng |
| 4   | As a prospective tenant, I want to save buildings to a favourites list and load that list later so that I can revisit my options.                                      | Sophie Pigott  |

## MVP

Each team member leads one use case. The MVP is complete when all four use cases are integrated end to end.

| Use case                         | Owner          | Status      |
| -------------------------------- | -------------- | ----------- |
| Search for a rental building     | Dong He        | Implemented |
| View building evaluation history | Belina Zhu     | Implemented |
| Compare two buildings            | Nicholas Cheng | Implemented |
| Save and load favourites         | Sophie Pigott  | Implemented |

## Use cases

### Use Case 1: Search for a Rental Building

| Field            | Value                                                                                                              |
| ---------------- | ------------------------------------------------------------------------------------------------------------------ |
| Primary actor    | Prospective tenant                                                                                                 |
| Supporting actor | City of Toronto Open Data service, when live data is used                                                          |
| Preconditions    | The application is running and building data is available.                                                         |
| Trigger          | The tenant enters a search term and asks to search.                                                                |
| Success outcome  | A ranked list of matching buildings is displayed with address, ward, latest evaluation score, and evaluation year. |

**Status:** Implemented.

**Main success scenario**

1. The tenant enters an address, ward, or building ID.
2. The system checks that the request is valid.
3. The system finds matching buildings.
4. The system extracts the building profile and evaluation history.
5. The system keeps the most recent evaluation for each building.
6. The system ranks the results and displays them.

<details>
<summary>Extensions</summary>

- **2a. The search request is empty or too long.** The system explains what is needed and does not search.
- **3a. Live data is unavailable.** The system uses its offline data and tells the tenant that the results may be out of date.
- **3b. No buildings match.** The system says so and suggests broadening the search.
- **4a. Some profile or evaluation fields are missing.** The system still shows the building and marks the missing values.

</details>

**Diagrams:** [Search sequence](docs/diagrams/search-sequence.svg), [Query normalization pipeline](docs/diagrams/normalization-pipeline.svg)

### Use Case 2: View Building Evaluation History

| Field            | Value                                                                                                                                  |
| ---------------- | -------------------------------------------------------------------------------------------------------------------------------------- |
| Primary actor    | Prospective tenant                                                                                                                     |
| Supporting actor | City of Toronto Open Data service, for management company information                                                                  |
| Preconditions    | The tenant has selected a building from the search results or favourites, or has entered a building ID.                               |
| Trigger          | The tenant opens the building's history view.                                                                                          |
| Success outcome  | The building profile, latest scores, history, deficiencies, and changes since the previous evaluation are displayed. |

**Status:** Implemented.

**Main success scenario**

1. The tenant selects a building or enters its ID.
2. The system loads the building's profile and evaluation history.
3. The system displays the management company when it is available.
4. The system orders the evaluations from oldest to newest.
5. The system identifies the latest evaluation and any changes since the previous one.
6. The system displays the profile, score history, deficiencies, and changes.

<details>
<summary>Extensions</summary>

- **2a. The building ID is not found.** The system explains that no building matches the ID.
- **2b. No evaluation records exist for the ID.** The system explains that no evaluations are on record for this building.
- **2c. The management company cannot be loaded.** The history still loads and the company is shown as not recorded.
- **3a. Some scores are not applicable.** The system shows them as not applicable and leaves them out of comparisons.
- **4a. There is only one evaluation.** The system shows that there is no earlier evaluation to compare with and that no item scores changed.

</details>

**Diagram:** [View building history sequence](docs/diagrams/detail-sequence.svg)

### Use Case 3: Compare Two Buildings

| Field            | Value                                                                                                                                 |
| ---------------- | ------------------------------------------------------------------------------------------------------------------------------------- |
| Primary actor    | Prospective tenant                                                                                                                    |
| Supporting actor | City of Toronto Open Data service, when live data is used                                                                             |
| Preconditions    | The tenant has selected or entered two different building IDs.                                                                        |
| Trigger          | The tenant asks to compare the selected buildings.                                                                                    |
| Success outcome  | A side-by-side comparison of the two buildings is displayed, including scores, differences, a comparison chart, and a ward benchmark. |

**Status:** Implemented.

**Main success scenario**

1. The tenant selects or enters two buildings.
2. The system retrieves both evaluation histories.
3. The system aligns evaluations by year and calculates overall, proactive, and reactive score differences.
4. The system calculates a ward benchmark from evaluated buildings in the same ward.
5. The system displays the comparison table, chart, differences, benchmark, and summary.

<details>
<summary>Extensions</summary>

- **1a. The two selections are the same building.** The system asks the tenant to choose two different buildings.
- **2a. One building has no evaluation data.** The system marks it as having insufficient data and compares what is available.
- **3a. The evaluation years do not overlap.** The system compares the closest available years and labels the mismatch.
- **4a. The ward has too few evaluated buildings.** The system hides the benchmark and explains why.

</details>

**Diagram:** [Compare sequence](docs/diagrams/compare-sequence.svg)

### Use Case 4: Save, Load, and Remove Favourites

| Field           | Value                                                                                             |
| --------------- | ------------------------------------------------------------------------------------------------- |
| Primary actor   | Prospective tenant                                                                                |
| Preconditions   | The application is running.                                                                       |
| Trigger         | The tenant asks to save, load, or remove a favourite.                                             |
| Success outcome | The tenant can save, load, and remove favourites, and the changes persist between sessions.       |

**Status:** Implemented.

**Main success scenario: save a favourite**

1. The tenant selects a building.
2. The tenant asks to save it as a favourite.
3. The system checks that the building is not already saved.
4. The system saves the building to the tenant's favourites.
5. The system confirms the save and updates the favourites list.

**Alternate flow: load favourites**

1. The tenant opens the saved favourites list.
2. The system loads the saved favourites.
3. The system loads the details for each saved building.
4. The system displays the saved favourites.

**Additional operation: remove a favourite**

1. The tenant opens the saved favourites list.
2. The tenant selects a building to remove.
3. The tenant chooses Remove Favourite.
4. The system checks that the building is saved.
5. The system removes the building from the tenant's favourites.
6. The system refreshes the favourites list and confirms the removal.

<details>
<summary>Extensions</summary>

- **Save 1a. No building is selected.** The system explains that a selection is required and does not save.
- **Save 3a. The building is already saved.** The system explains that it is already a favourite and does not add a duplicate.
- **Save 4a. The system cannot save the favourite.** The system explains the problem and keeps the selection so the tenant can try again.
- **Load 2a. No saved favourites exist.** The system starts with an empty favourites list.
- **Load 2b. Saved favourites cannot be read.** The system explains that the saved favourites could not be loaded.
- **Load 3a. A saved building cannot be resolved.** The system keeps the saved ID and marks its details as unavailable.
- **Remove 2a. No building is selected.** The system asks the tenant to select a favourite.
- **Remove 4a. The building is not saved.** The system explains that the building is not in favourites.
- **Remove 5a. The system cannot update favourites.** The system displays an error and does not confirm the removal.

</details>

**Diagrams:** [Save a favourite](docs/diagrams/save-favourite-sequence.svg), [Load favourites](docs/diagrams/load-favourites-sequence.svg), [Remove a favourite](docs/diagrams/remove-favourite-sequence.svg)

## Entities

The Entity layer contains the program's model and enterprise rules. It has no dependency on Swing, data access, or the CKAN API. A full UML class diagram is in [`docs/design.md`](docs/design.md).

| Entity             | Purpose                                              | Key instance variables                                                                                                                               | Relevant methods                                                                                                  |
| ------------------ | ---------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------- |
| `Building`         | A registered rental building and its evaluation history | `rsn`, `address`, `ward`, `wardName`, `yearBuilt`, `storeys`, `units`, `propertyType`, `managementCompany`, `latitude`, `longitude`, `evaluations` | `addEvaluation`, `getLatestEvaluation`, `getEvaluationHistory`, `getAddressKey`, `isRegistered`, `getDisplayName` |
| `Evaluation`       | One RentSafeTO evaluation of a building               | `rsn`, `year`, `completedOn`, `currentScore`, `proactiveScore`, `reactiveScore`, `items`                                                             | `getDeficiencies`, `getItem`, `getItemsInCategory`, `isImprovementOver`, `getChangedItems`, `getSummary`          |
| `EvaluationItem`   | One scored evaluation item                            | `name`, `category`, `score`, `weight`, `description`                                                                                                 | `isApplicable`, `isDeficiency`, `getSeverity`, `getNormalizedScore`                                               |
| `EvaluationChange` | A score change for one item between two evaluations   | `itemName`, `previousScore`, `currentScore`                                                                                                          | `getDelta`, `isImprovement`, `getDescription`                                                                     |
| `Severity`         | Severity bucket for an evaluation item                | Enum constants: `UNKNOWN`, `LOW`, `MEDIUM`, `HIGH`                                                                                                  | `values`, `valueOf`                                                                                               |

Relationships: a `Building` has zero or more `Evaluation` objects. An `Evaluation` contains zero or more `EvaluationItem` objects. `EvaluationChange` records the movement of one item between two evaluations. Favourites are persisted as building IDs; there is no separate `Favourite` entity in the current implementation.

## API

**API:** City of Toronto Open Data CKAN API.

**Documentation:**

- CKAN API guide: https://docs.ckan.org/en/latest/api/
- Evaluation dataset: https://open.toronto.ca/dataset/apartment-building-evaluation/
- Registration dataset: https://open.toronto.ca/dataset/apartment-building-registration/

**Resources:**

- Apartment Building Evaluation, 2023-current: `244f7a02-da5c-425b-b55f-fbdd133dd732`
- Apartment Building Registration: `3ad76a8c-0518-4df2-b94e-8c747d62f8c1`

**How it is used in the program:** The evaluation endpoint supplies building profiles and evaluation history for search, history, and compare. Compare uses `BuildingEvaluationRepository` with the same evaluation resource and the same bundled BALLIOL evaluation fallback. When the evaluation records do not include a management company, the registration endpoint supplies the company shown on the history screen. If the live registration request cannot be reached with an I/O failure, the client falls back to a bundled BALLIOL registration snapshot. Search falls back to a bundled BALLIOL evaluation snapshot when the live evaluation request fails. Live responses are read-only and are not written to disk.

**Successful calls:** Both endpoints were verified on 2026-12-07. The evaluation resource reports 7,159 records; a BALLIOL search returns 20 evaluation records for 10 buildings. The registration resource reports 3,611 records; RSN `4244920` returns `SHIPLAKE PROPERTIES LTD.`.

Example evaluation request:

```text
GET https://ckan0.cf.opendata.inter.prod-toronto.ca/api/3/action/datastore_search?resource_id=244f7a02-da5c-425b-b55f-fbdd133dd732&q=BALLIOL&limit=10000
```

Field mapping, request details, and observed responses are in [`docs/api.md`](docs/api.md).

## Data persistence

Favourites are stored in `favourites.json` in the working directory as a JSON array of RentSafeTO building IDs. The repository supports save, load, and remove operations, prevents duplicates, and treats a missing file, an empty file, or a JSON `null` as an empty list. Invalid JSON is reported as an error. Live API data is not persisted; the bundled BALLIOL evaluation and registration snapshots are read-only fallbacks used for offline development and demos.

## Clean Architecture

Dependencies point inward. The layers are:

| Layer                  | Package                      | Responsibility                                                                       |
| ---------------------- | ---------------------------- | ------------------------------------------------------------------------------------ |
| Entities               | `entity`                     | Entity classes and enterprise rules. No Swing, data access, or API dependencies.     |
| Use Cases              | `use_case`                   | Application rules, input and output boundaries and data, and data access interfaces. |
| Interface Adapters     | `interface_adapter`          | Controllers, presenters, and view models.                                            |
| Frameworks and Drivers | `view`, `data_access`, `app` | Swing views, CKAN clients, JSON repository, bundled cache, and the composition root. |

The composition roots, `AppBuilder` and `FavouritesModule`, construct the data sources, use cases, presenters, view models, and views. Data access classes implement the interfaces declared by the use-case layer. See [`docs/design.md`](docs/design.md) for the full architecture, patterns, and SOLID discussion.

## Design diagrams

**Architecture**

![Clean Architecture](docs/diagrams/architecture.svg)

**UML class diagram**

![UML class diagram](docs/diagrams/class-diagram.svg)

**Sequence diagrams**

- [Search](docs/diagrams/search-sequence.svg)
- [Query normalization pipeline](docs/diagrams/normalization-pipeline.svg)
- [View building history](docs/diagrams/detail-sequence.svg)
- [Save a favourite](docs/diagrams/save-favourite-sequence.svg)
- [Load favourites](docs/diagrams/load-favourites-sequence.svg)
- [Remove a favourite](docs/diagrams/remove-favourite-sequence.svg)
- [Compare two buildings](docs/diagrams/compare-sequence.svg)

The editable PlantUML sources are in `docs/diagrams/`.

## Testing and code quality

- `mvn clean test` runs 264 JUnit 5 tests. The current build has 0 failures and 0 errors.
- Checkstyle uses the Google checks and reports 0 violations with the project suppressions. The suppressions cover `PackageName` for the underscore-named `use_case`, `data_access`, and `interface_adapter` packages. The build fails on new unsuppressed violations.
- JaCoCo enforces 100 percent line coverage for every class in `entity` and `use_case`. The rule uses `element=CLASS`, so it checks each class and subpackage rather than the whole bundle.
- GitHub Actions runs `mvn clean verify` on pushes to main and on pull requests.
- Tests cover entities, data access, use cases, interface adapters, integration flows, and view utilities.
- Work is developed through pull requests. The team contract sets a target of at least two reviewers, and requires tests and Checkstyle to pass before review; review coverage varied across the term and several earlier PRs recorded fewer formal approvals. Representative PRs include [Checkstyle and documentation](https://github.com/zdonghe/207-project/pull/11), [search](https://github.com/zdonghe/207-project/pull/17), [save and load favourites](https://github.com/zdonghe/207-project/pull/19), [view history](https://github.com/zdonghe/207-project/pull/20), [CI workflow](https://github.com/zdonghe/207-project/pull/22), [search normalization](https://github.com/zdonghe/207-project/pull/24), [UI polish](https://github.com/zdonghe/207-project/pull/26), [offline registration fallback](https://github.com/zdonghe/207-project/pull/29), and [compare](https://github.com/zdonghe/207-project/pull/32).

## Demo walkthrough

1. Start the app with `java -jar target/rentsafe-to-explorer.jar`.
2. From Home, search for `BALLIOL`. The search screen shows 10 matching buildings.
3. Select `118 BALLIOL ST` (RSN `4244920`) and choose View full history. The history screen shows the profile, latest score, evaluation timeline, deficiencies, and changes. You can also copy the ID from Search or use the Compare field on the history screen.
4. Save two favourites: RSN `4244920` and RSN `4153763`. Close the app, reopen it, and open Favourites to show that both were loaded from disk. Then remove one favourite.
5. For an offline demo, disable the network before searching. Search still works from the bundled BALLIOL snapshot and shows the offline notice. Management company comes from the bundled registration snapshot for 9 of the 10 BALLIOL buildings. 44 BALLIOL ST (RSN `4153770`) has no company on record, and buildings outside the sample show not recorded.
6. From Building history, open the comparison for RSN `4244920` with RSN `4153763`, or open Compare and enter both IDs. Show the score table, chart, differences, and ward benchmark.

## Known limitations

- Compare covers overall, proactive, and reactive scores plus the ward benchmark. It does not show item-level deficiency or category differences.
- Offline history uses a bundled BALLIOL registration snapshot. Nine of the ten sample buildings have a company; 44 BALLIOL ST (RSN `4153770`) and buildings outside the sample show not recorded.
- When live evaluation search succeeds but the registration request uses the snapshot, the history screen does not show a separate snapshot notice.
- The bundled BALLIOL cache contains 10 buildings, not the full dataset.
- Evaluation item category, weight, and description values are not populated by the CKAN mapper. The history data groups every item under `Other`, and the screen does not render a separate grouped category view.
- The public dataset page may label the evaluation dataset as Retired; the app relies on CKAN API metadata.

## Future work

- Add item-level deficiency and category comparison if the evaluation data supports it.
- Extend the Pipes and Filters normalization pipeline and add more ranking rules for search.
- Add a separate favourite entity if notes or custom ordering are needed.

## Data and licence

This project uses City of Toronto open data under the Open Government Licence - Toronto. RentSafeTO Explorer is an independent student project, not affiliated with or endorsed by the City of Toronto. It is for information only and is not legal, rental, or safety advice.

The user interface uses FlatLaf, licensed under the Apache License 2.0.
