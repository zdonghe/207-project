# Design

## Architectural overview

RentSafeTO Explorer follows Clean Architecture. Dependencies point inward, and the UI and data sources depend on the use-case layer rather than the other way around.

| Layer                  | Package                      | Responsibility                                                                       |
| ---------------------- | ---------------------------- | ------------------------------------------------------------------------------------ |
| Entities               | `entity`                     | Entity classes and enterprise rules. No Swing, data access, or API dependencies.     |
| Use Cases              | `use_case`                   | Application rules, input and output boundaries and data, and data access interfaces. |
| Interface Adapters     | `interface_adapter`          | Controllers, presenters, and view models.                                            |
| Frameworks and Drivers | `view`, `data_access`, `app` | Swing views, CKAN clients, JSON repository, bundled cache, and the composition root. |

The main use-case areas are:

- `use_case.search`: search, matching, ranking, and the building data source boundary.
- `use_case.view_history`: building history, registration lookup, and history output data.
- `use_case.save_favourite`, `use_case.load_favourites`, `use_case.remove_favourite`: favourites use cases and the favourites repository boundary.
- `use_case.compare`: comparison boundaries and data, the compare interactor, and the `EvaluationRepository` boundary.

`AppBuilder` is the composition root. It creates the live and cached data sources, the registration client, the search, history, and compare use cases, the favourites module, the presenters, the view models, and the screens. `FavouritesModule` wires the save, load, and remove favourites slices.

No entity or use-case class imports Swing, `data_access`, `view`, or `app`. Data access classes implement interfaces declared by the use-case layer, and the composition root supplies the concrete implementations.

### Dependency notes

`HistoryInteractor` and `SearchFavouriteBuildingLookup` both reuse `use_case.search.BuildingDataSource` and `BuildingSearchResult`. This is not an outward Dependency Rule violation: the interface and data live in the use-case layer, and the dependency stays within that layer. Reusing the interface avoids duplicating building lookup rules and keeps search, history, and favourites consistent. If the team wanted zero coupling between use cases, the next refactor would be to extract a shared `BuildingRepository` interface for all building lookups.

The favourites use cases share `use_case.save_favourite.FavouriteRepository`, so load and remove depend on an interface declared in another feature package. This is coupling inside the use-case layer, not an outward dependency, but it is not zero coupling. `FavouriteRepository` also declares checked `IOException`; a use-case-specific exception would remove that JDK I/O detail from the interactors. Both are candidates for a shared `use_case.favourites` package and a narrower repository interface.

![Architecture](diagrams/architecture.svg)

## Domain model

The Entity layer contains the program's model and enterprise rules. It has no dependency on Swing, data access, or the CKAN API. The implemented entities are:

- `Building`
- `Evaluation`
- `EvaluationItem`
- `EvaluationChange`
- `Severity`

Key rules:

- A building is identified by its RentSafeTO registration number (`rsn`).
- A building owns zero or more evaluations.
- An evaluation with the same year and completion date replaces an earlier record rather than creating a duplicate.
- Evaluations are ordered from oldest to newest when history is displayed. A missing completion date sorts after dated evaluations in that history.
- The latest-evaluation helper used by search and favourites treats a missing completion date as older than a dated evaluation. For two evaluations in the same year, search/favourites and history can therefore disagree about which record is newest.
- An evaluation item is applicable when its score is between 0 and 3.
- Items scored 0 or 1 are deficiencies. Severity maps 0 to `HIGH`, 1 to `MEDIUM`, 2 or 3 to `LOW`, and non-applicable items to `UNKNOWN`.
- Evaluation changes are computed only for items present in both evaluations.
- Favourites are persisted as building IDs. There is no separate `Favourite` entity in the current implementation.

![UML class diagram](diagrams/class-diagram.svg)

## Use case flows

### Search (implemented)

Search accepts an address, ward, or building ID. `SearchInteractor` validates the query and asks `FallbackBuildingDataSource` for buildings. The live client and the cache both apply `BuildingMatcher.matches` to candidate records before returning them. The interactor maps the matches to result rows, sorts them with `BuildingMatcher.rank`, builds the status message, and sends the result to the presenter.

`FallbackBuildingDataSource` tries the live `CkanApiClient` first. If the live request fails, it uses `CachedBuildingRepository`, which reads the bundled BALLIOL snapshot. The result carries two flags:

- `fromCache`: the live service was unavailable.
- `truncated`: CKAN returned more records than the 10,000-record request limit.

The interactor includes those flags in the status message. Search runs in a `SwingWorker`, and the view model publishes the result back to the view with `PropertyChangeSupport`.

`SearchView` also exposes a Copy building ID action through a button, the results context menu, and Ctrl+C. This is view-only and does not change the search use case.

`BuildingMatcher` delegates normalization to `SearchTextNormalizer`, an ordered Pipes and Filters pipeline. The filters trim and uppercase text, remove accents, remove unit suffixes, remove punctuation, expand street types, expand directions, and collapse whitespace. `AbstractNormalizationHandler` uses Template Method: it fixes the forwarding algorithm, and each filter supplies one transformation. All filters run, so this is intentionally not classic Chain of Responsibility. `BuildingMatcher` remains the public entry point, so callers do not depend on the pipeline structure.

`BuildingMatcher` matches RSN, address, ward number, and ward name. The match is recall-oriented: a numeric ward key is also tested as an address substring, so a query such as `Ward 12` can return an address containing `12` even when the building is in another ward. Ranking prefers exact RSN, exact address, address prefix, address substring, exact ward, then ward name.

![Query normalization pipeline](diagrams/normalization-pipeline.svg)

![Search sequence](diagrams/search-sequence.svg)

### View building history (implemented)

`HistoryView` calls `HistoryController` with a building ID from search, favourites, or the ID field. The controller creates `HistoryInputData`, and `HistoryInteractor` asks `BuildingDataSource` for matches, keeps only the exact RSN match, and builds the history output.

The interactor orders evaluations from oldest to newest, selects the latest and previous evaluations, computes the score delta, collects deficiencies, and computes changed items. If the building has no management company from the evaluation records, it asks `ManagementCompanyLookup`. `CkanRegistrationClient` implements that interface using the registration dataset. If the live registration request fails with an I/O error, it reads the bundled BALLIOL registration snapshot. If no company is found after the fallback, the history still loads and the company is shown as not recorded.

The history view also runs the request in a `SwingWorker` and renders the resulting `HistoryState` on the event dispatch thread. The offline notice is shown when the search data came from the bundled cache. `HistoryView` also exposes a Compare action that opens `CompareView` with the current building prefilled.

![Detail sequence](diagrams/detail-sequence.svg)

### Compare two buildings (implemented)

`CompareView` accepts two building IDs directly or is opened from `HistoryView` with the current building prefilled. `CompareController` creates `CompareInputData`, and `CompareInteractor` validates the two IDs, looks up both buildings through `EvaluationRepository.findByRsn`, looks up ward peers through `EvaluationRepository.findByWard` for each distinct ward, aligns evaluations by year, calculates overall, proactive, and reactive score differences, and builds a summary and ward benchmark. `BuildingEvaluationRepository` implements `EvaluationRepository` using the live evaluation dataset and the bundled BALLIOL snapshot. `ComparePresenter` updates `CompareViewModel`, and `CompareView` renders the table, chart, benchmark, and summary. Missing histories, non-overlapping years, truncated ward data, and unavailable ward data are handled.

The current compare scope covers overall, proactive, and reactive scores plus the ward benchmark. Item-level deficiency and category differences are not shown.

![Compare sequence](diagrams/compare-sequence.svg)

### Save, load, and remove favourites (implemented)

The favourites feature is split into three use cases because save, load, and remove have different inputs and failure modes. `FavouritesModule` wires them to a shared `JsonFavouriteRepository`.

**Save:** `SearchView` sends the selected RSN to `SaveFavouriteController`. `SaveFavouriteInteractor` rejects a blank selection, checks `FavouriteRepository.contains`, saves a new RSN, and presents success or a readable error.

**Load:** `FavouritesPanel` calls `LoadFavouritesController`. `LoadFavouritesInteractor` reads all saved RSNs from `FavouriteRepository`, resolves each one through `FavouriteBuildingLookup`, and presents the saved IDs together with any building details that could be resolved. `SearchFavouriteBuildingLookup` implements the lookup by reusing `BuildingDataSource`. A missing building keeps its saved ID and is shown with details unavailable.

**Remove:** `FavouritesPanel` sends the selected RSN to `RemoveFavouriteController`. `RemoveFavouriteInteractor` checks that the building is saved, removes it, and presents a confirmation. The panel refreshes the list after a successful removal.

The favourites file is a JSON array of building IDs. A missing file, an empty file, and a JSON `null` are treated as an empty list. Invalid JSON is reported as a load error. Duplicate saves are prevented in both the interactor and the repository.

Save uses the same view-model feedback path as the rest of the UI, but save itself runs synchronously on the event dispatch thread, so the file read and write can briefly block the UI. Load and remove run in `SwingWorker` tasks so their file read or write does not block the event dispatch thread. The favourites panel reads the final view-model state when its worker completes.

![Save a favourite sequence](diagrams/save-favourite-sequence.svg)

![Load favourites sequence](diagrams/load-favourites-sequence.svg)

![Remove a favourite sequence](diagrams/remove-favourite-sequence.svg)

## Design patterns

### Adapter

`CkanApiClient` implements `BuildingDataSource` and hides CKAN HTTP and JSON details from the search use case. `CkanRegistrationClient` implements `ManagementCompanyLookup`, `SearchFavouriteBuildingLookup` implements `FavouriteBuildingLookup`, and `BuildingEvaluationRepository` implements `EvaluationRepository`. `JsonFavouriteRepository` implements `FavouriteRepository`. The use cases see only the interfaces.

### Repository

`CachedBuildingRepository` is a read-only cache adapter that hides the bundled BALLIOL snapshot behind `BuildingDataSource`; it is search-only and has no retrieval-by-ID or write operations, so it is not a classic Repository. `BuildingEvaluationRepository` hides the live and bundled evaluation data behind `EvaluationRepository` for compare, and `JsonFavouriteRepository` hides the favourites file behind `FavouriteRepository`. Changing the storage format does not require changing the compare or favourites interactors.

### Observer

View models use `PropertyChangeSupport`. `SearchView` observes search and save-favourite state, `HistoryView` observes history state, and `CompareView` observes compare state. This keeps presenters independent of Swing components.

### Pipes and Filters

`SearchTextNormalizer` passes search text through an ordered pipeline of seven normalization filters. Each filter has one transformation, and the order is explicit: trim/case, accents, units, punctuation, street types, directions, and whitespace. Adding a rule is one filter class plus one wiring line.

### Template Method

`AbstractNormalizationHandler.handle` fixes the normalize-then-forward algorithm, and each filter supplies one transformation. Template Method is a supporting implementation detail inside the Pipes and Filters pipeline.

### MVVM-style presentation

Controllers translate user actions into input data. Presenters convert use-case output into view-model state. Views render that state and do not contain business rules. This is a model-view-view-model style presentation layer built on the course's Clean Architecture structure.

### Composition root and dependency injection

`AppBuilder` and `FavouritesModule` construct the concrete data sources, repositories, interactors, presenters, view models, and views. Dependencies are passed through constructors, so tests can substitute fakes without a framework.

## SOLID principles

### Single Responsibility Principle

`Building` and `Evaluation` hold domain rules. `CkanBuildingMapper` maps CKAN records. `SearchInteractor` applies search rules. `SearchView` renders search state. `JsonFavouriteRepository` handles only favourites persistence. These classes have focused responsibilities; the main views coordinate several actions and are the least single-purpose classes in the codebase.

### Open/Closed Principle

`BuildingDataSource` is implemented by the live client, the cache repository, and the fallback source. New data sources can be added without changing `SearchInteractor`, `HistoryInteractor`, or their views. New normalization filters can be added to `SearchTextNormalizer` without changing `BuildingMatcher` or `SearchInteractor`. New `FavouriteRepository` implementations can replace the JSON file without changing the favourites interactors.

### Liskov Substitution Principle

`CkanApiClient`, `CachedBuildingRepository`, and `FallbackBuildingDataSource` are interchangeable wherever `BuildingDataSource` is expected. `JsonFavouriteRepository` is interchangeable with any other `FavouriteRepository` implementation.

### Interface Segregation Principle

The project uses focused interfaces instead of one large data-access interface: `BuildingDataSource`, `FavouriteRepository`, `FavouriteBuildingLookup`, `ManagementCompanyLookup`, and `EvaluationRepository`. `BuildingDataSource`, the lookup interfaces, and `EvaluationRepository` expose only the operations their use cases need. `FavouriteRepository` is broader: load and remove both depend on its full read/write surface, so splitting it is future work rather than a completed ISP win.

### Dependency Inversion Principle

High-level use cases depend on interfaces declared in the use-case layer. Low-level data access classes implement those interfaces. `AppBuilder` supplies the concrete implementations at runtime. For example, `HistoryInteractor` depends on `BuildingDataSource` and `ManagementCompanyLookup`, not on `CkanApiClient` or `CkanRegistrationClient`, and `CompareInteractor` depends on `EvaluationRepository`, not on `BuildingEvaluationRepository`.

## Data and concurrency

- Search, history, compare, load, and remove run in `SwingWorker` tasks.
- Save favourite runs on the event dispatch thread, including its file read and write.
- Results are rendered on the event dispatch thread.
- Live evaluation data is read-only. Search, history, and compare never write to the CKAN API.
- The bundled BALLIOL evaluation and registration snapshots are read-only fallbacks for offline use and demos.
- The favourites file is the only data the app writes.
- User-facing errors are converted to readable messages instead of leaking exceptions into the UI.

## Persistence

Favourites are stored in `favourites.json` in the working directory. The file contains a JSON array of RSN strings, for example:

```json
["4244920", "4153763"]
```

Behaviour:

- Missing file: empty favourites list.
- Empty array: empty favourites list.
- Duplicate save: rejected, no duplicate written.
- Invalid JSON: load error, no partial data shown.
- Remove missing building: error message, file unchanged.
- Write failure: error message. The write is not atomic, so a partial write may load as an empty list or raise an invalid-JSON error on the next load.

## Testing and code quality

- JUnit 5 and Maven Surefire run 264 tests in the current build.
- Tests cover entities, data access, use cases, interface adapters, integration flows, and view utilities.
- Checkstyle uses the Google checks with project suppressions. The current build has 0 violations. The suppressions cover `PackageName` for the underscore-named `use_case`, `data_access`, and `interface_adapter` packages; without them Checkstyle reports 72 `PackageName` violations. The build fails on new unsuppressed violations.
- JaCoCo enforces 100 percent line coverage for every class in `entity` and `use_case`. The rule is configured with `element=CLASS`, so it checks each class, including subpackages, instead of the whole bundle.
- `mvn clean test` runs Checkstyle, tests, the coverage report, and the coverage check.
- GitHub Actions runs `mvn clean verify` on pushes to main and on pull requests.
- The team contract sets a target of at least two reviewers per pull request, and requires the branch to compile, tests to pass, and Checkstyle to report no new errors before review. Review coverage varied across the term; several earlier PRs recorded fewer formal approvals.
- Representative PRs: [Checkstyle and documentation](https://github.com/zdonghe/207-project/pull/11), [search](https://github.com/zdonghe/207-project/pull/17), [save and load favourites](https://github.com/zdonghe/207-project/pull/19), [view history](https://github.com/zdonghe/207-project/pull/20), [CI workflow](https://github.com/zdonghe/207-project/pull/22), [search normalization](https://github.com/zdonghe/207-project/pull/24), [UI polish](https://github.com/zdonghe/207-project/pull/26), [offline registration fallback](https://github.com/zdonghe/207-project/pull/29), and [compare](https://github.com/zdonghe/207-project/pull/32).

## Known limitations

- Compare covers overall, proactive, and reactive scores plus the ward benchmark. It does not show item-level deficiency or category differences.
- Offline history uses a bundled BALLIOL registration snapshot. Nine of the ten sample buildings have a company; 44 BALLIOL ST (RSN `4153770`) and buildings outside the sample show not recorded.
- When live evaluation search succeeds but the registration request uses the snapshot, the history screen does not show a separate snapshot notice.
- Evaluation item category, weight, and description values are not populated by the CKAN mapper. Items are grouped under `Other`, and the screen does not render a separate grouped category view.
- The bundled BALLIOL cache is a 10-building sample, not the full dataset.
- For evaluations in the same year, a missing completion date can make the latest evaluation shown in search/favourites differ from the final row in the history view.
- The evaluation dataset may be labelled Retired on the public page even though CKAN reports it as active.

## Design decisions and trade-offs

- **Live API with offline fallback:** the app stays useful when the network is unavailable, at the cost of showing a smaller BALLIOL sample while offline.
- **Read-only live data:** search and history do not write to CKAN. This keeps the app safe and avoids authentication and rate-limit problems.
- **JSON favourites file:** simple, inspectable, and sufficient for a single-user desktop app. A database would add complexity without improving the MVP.
- **Interfaces at layer boundaries:** more classes and wiring, but tests can substitute fakes and the dependency rule is easy to verify.
- **SwingWorker:** keeps the UI responsive during network and file operations for search, history, load, and remove, at the cost of extra state handling for loading and error paths. Save favourite remains synchronous and can briefly block the EDT.
- **Compare scope:** compare covers overall, proactive, and reactive scores plus the ward benchmark. Item-level deficiency and category comparison was left out because category and description values are not populated by the CKAN mapper.

## Extensibility and future work

- Add item-level deficiency and category comparison if the evaluation data supports it.
- Add more normalization filters and ranking rules for address formats.
- Add a separate favourite entity if notes, custom ordering, or timestamps are needed.
- Add more data sources or a larger cache without changing the use cases.
- Extend CI to every branch if the team wants the same Maven checks enforced before a pull request.

## Diagram sources

The editable PlantUML sources are in `diagrams/`. Regenerate the SVG and PNG images with:

```bash
java -jar plantuml.jar -Playout=smetana -tsvg docs/diagrams/architecture.puml docs/diagrams/class-diagram.puml docs/diagrams/normalization-pipeline.puml
java -jar plantuml.jar -tsvg docs/diagrams/*-sequence.puml
java -jar plantuml.jar -Playout=smetana -tpng docs/diagrams/architecture.puml docs/diagrams/class-diagram.puml docs/diagrams/normalization-pipeline.puml
java -jar plantuml.jar -tpng docs/diagrams/*-sequence.puml
```

The diagrams used by this document are:

- `architecture.svg`
- `class-diagram.svg`
- `search-sequence.svg`
- `normalization-pipeline.svg`
- `detail-sequence.svg`
- `compare-sequence.svg`
- `save-favourite-sequence.svg`
- `load-favourites-sequence.svg`
- `remove-favourite-sequence.svg`
