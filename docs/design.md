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
- Compare: target use case, boundaries, and comparison data. Compare is in progress and is not part of the current build.

`AppBuilder` is the composition root. It creates the live and cached data sources, the registration client, the search and history use cases, the favourites module, the presenters, the view models, and the screens. `FavouritesModule` wires the save, load, and remove favourites slices.

No entity or use-case class imports Swing, `data_access`, `view`, or `app`. Data access classes implement interfaces declared by the use-case layer, and the composition root supplies the concrete implementations.

### Dependency notes

`HistoryInteractor` and `SearchFavouriteBuildingLookup` both reuse `use_case.search.BuildingDataSource` and `BuildingSearchResult`. This is not an outward Dependency Rule violation: the interface and data live in the use-case layer, and the dependency points inward. Reusing the interface avoids duplicating building lookup rules and keeps search, history, and favourites consistent. If the team wanted zero coupling between use cases, the next refactor would be to extract a shared `BuildingRepository` interface for all building lookups.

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
- Evaluations are ordered from oldest to newest when history is displayed.
- An evaluation item is applicable when its score is between 0 and 3.
- Items scored 0 or 1 are deficiencies. Severity maps 0 to `HIGH`, 1 to `MEDIUM`, 2 or 3 to `LOW`, and non-applicable items to `UNKNOWN`.
- Evaluation changes are computed only for items present in both evaluations.
- Favourites are persisted as building IDs. There is no separate `Favourite` entity in the current implementation.

![UML class diagram](diagrams/class-diagram.svg)

## Use case flows

### Search (implemented)

Search accepts an address, ward, or building ID. `SearchInteractor` validates the query, asks `FallbackBuildingDataSource` for buildings, converts them to result rows, ranks them with `BuildingMatcher`, and sends the result to the presenter.

`FallbackBuildingDataSource` tries the live `CkanApiClient` first. If the live request fails, it uses `CachedBuildingRepository`, which reads the bundled BALLIOL snapshot. The result carries two flags:

- `fromCache`: the live service was unavailable.
- `truncated`: CKAN returned more records than the 10,000-record request limit.

The interactor includes those flags in the status message. Search runs in a `SwingWorker`, and the view model publishes the result back to the view with `PropertyChangeSupport`.

`BuildingMatcher` delegates normalization to `SearchTextNormalizer`, an ordered Pipes and Filters pipeline. The filters trim and uppercase text, remove accents, remove unit suffixes, remove punctuation, expand street types, expand directions, and collapse whitespace. `AbstractNormalizationHandler` uses Template Method: it fixes the forwarding algorithm, and each filter supplies one transformation. All filters run, so this is intentionally not classic Chain of Responsibility. `BuildingMatcher` remains the public entry point, so callers do not depend on the pipeline structure.

`BuildingMatcher` matches RSN, address, ward number, and ward name. Ranking prefers exact RSN, exact address, address prefix, address substring, exact ward, then ward name.

![Query normalization pipeline](diagrams/normalization-pipeline.svg)

![Search sequence](diagrams/search-sequence.svg)

### View building history (implemented)

`HistoryView` calls `HistoryController` with a building ID from search, favourites, or the ID field. The controller creates `HistoryInputData`, and `HistoryInteractor` asks `BuildingDataSource` for matches, keeps only the exact RSN match, and builds the history output.

The interactor orders evaluations from oldest to newest, selects the latest and previous evaluations, computes the score delta, collects deficiencies, and computes changed items. If the building has no management company from the evaluation records, it asks `ManagementCompanyLookup`. `CkanRegistrationClient` implements that interface using the registration dataset. A registration failure is ignored so the history still loads and the company is shown as not recorded.

The history view also runs the request in a `SwingWorker` and renders the resulting `HistoryState` on the event dispatch thread. The offline notice is shown when the search data came from the bundled cache.

![Detail sequence](diagrams/detail-sequence.svg)

### Compare two buildings (in progress)

Compare is in progress. The current build does not include the compare use case or a compare screen, so compare is not demonstrated end to end yet.

The target flow is:

1. The tenant selects two different building IDs.
2. `CompareInteractor` looks up both buildings through `EvaluationRepository.findByRsn`.
3. It looks up ward peers through `EvaluationRepository.findByWard` to calculate a ward benchmark.
4. It aligns evaluations by year, calculates score and item differences, and builds a summary.
5. `ComparePresenter` updates `CompareViewModel`.
6. A comparison view renders the table, benchmark, differences, and messages.

The compare diagram below is the target design. It should not be described as implemented until the view and the production repository implementation are wired into `AppBuilder`.

![Compare sequence](diagrams/compare-sequence.svg)

### Save, load, and remove favourites (implemented)

The favourites feature is split into three use cases because save, load, and remove have different inputs and failure modes. `FavouritesModule` wires them to a shared `JsonFavouriteRepository`.

**Save:** `SearchView` sends the selected RSN to `SaveFavouriteController`. `SaveFavouriteInteractor` rejects a blank selection, checks `FavouriteRepository.contains`, saves a new RSN, and presents success or a readable error.

**Load:** `FavouritesPanel` calls `LoadFavouritesController`. `LoadFavouritesInteractor` reads all saved RSNs from `FavouriteRepository`, resolves each one through `FavouriteBuildingLookup`, and presents the saved IDs together with any building details that could be resolved. `SearchFavouriteBuildingLookup` implements the lookup by reusing `BuildingDataSource`. A missing building keeps its saved ID and is shown with details unavailable.

**Remove:** `FavouritesPanel` sends the selected RSN to `RemoveFavouriteController`. `RemoveFavouriteInteractor` checks that the building is saved, removes it, and presents a confirmation. The panel refreshes the list after a successful removal.

The favourites file is a JSON array of building IDs. A missing file is treated as an empty list. A corrupt file is reported as a load error. Duplicate saves are prevented in both the interactor and the repository.

Save uses the same view-model feedback path as the rest of the UI. Load and remove run in `SwingWorker` tasks so the file read or write does not block the event dispatch thread. The favourites panel reads the final view-model state when its worker completes.

![Save a favourite sequence](diagrams/save-favourite-sequence.svg)

![Load favourites sequence](diagrams/load-favourites-sequence.svg)

![Remove a favourite sequence](diagrams/remove-favourite-sequence.svg)

## Design patterns

### Adapter

`CkanApiClient` implements `BuildingDataSource` and hides CKAN HTTP and JSON details from the search use case. `CkanRegistrationClient` implements `ManagementCompanyLookup`, and `SearchFavouriteBuildingLookup` implements `FavouriteBuildingLookup`. `JsonFavouriteRepository` implements `FavouriteRepository`. The use cases see only the interfaces.

### Repository

`CachedBuildingRepository` hides the bundled BALLIOL snapshot behind `BuildingDataSource`. `JsonFavouriteRepository` hides the favourites file behind `FavouriteRepository`. Changing the storage format does not require changing the interactors.

### Observer

View models use `PropertyChangeSupport`. `SearchView` observes search and save-favourite state, and `HistoryView` observes history state. This keeps presenters independent of Swing components.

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

`Building` and `Evaluation` hold domain rules. `CkanBuildingMapper` maps CKAN records. `SearchInteractor` applies search rules. `SearchView` renders search state. `JsonFavouriteRepository` handles only favourites persistence. Each class has one reason to change.

### Open/Closed Principle

`BuildingDataSource` is implemented by the live client, the cache repository, and the fallback source. New data sources can be added without changing `SearchInteractor`, `HistoryInteractor`, or their views. New normalization filters can be added to `SearchTextNormalizer` without changing `BuildingMatcher` or `SearchInteractor`. New `FavouriteRepository` implementations can replace the JSON file without changing the favourites interactors.

### Liskov Substitution Principle

`CkanApiClient`, `CachedBuildingRepository`, and `FallbackBuildingDataSource` are interchangeable wherever `BuildingDataSource` is expected. `JsonFavouriteRepository` is interchangeable with any other `FavouriteRepository` implementation.

### Interface Segregation Principle

The project uses small interfaces instead of one large data-access interface: `BuildingDataSource`, `FavouriteRepository`, `FavouriteBuildingLookup`, and `ManagementCompanyLookup`. Each use case depends only on the operations it needs.

### Dependency Inversion Principle

High-level use cases depend on interfaces declared in the use-case layer. Low-level data access classes implement those interfaces. `AppBuilder` supplies the concrete implementations at runtime. For example, `HistoryInteractor` depends on `BuildingDataSource` and `ManagementCompanyLookup`, not on `CkanApiClient` or `CkanRegistrationClient`.

## Data and concurrency

- Search, history, load, and remove run in `SwingWorker` tasks.
- Results are rendered on the event dispatch thread.
- Live evaluation data is read-only. The app never writes to the CKAN API.
- The bundled BALLIOL snapshot is a read-only fallback for offline use and demos.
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
- Corrupt JSON: load error, no partial data shown.
- Remove missing building: error message, file unchanged.
- Write failure: error message. A partially written file is reported as corrupt on the next load.

## Testing and code quality

- JUnit 5 and Maven Surefire run 221 tests in the merged build.
- Tests cover entities, data access, use cases, interface adapters, integration flows, and view utilities.
- Checkstyle uses the Google checks with project suppressions. The current build has 0 violations, and the build fails on new violations.
- JaCoCo enforces 100 percent line coverage for every class in `entity` and `use_case`. The rule is configured with `element=CLASS`, so it checks each class, including subpackages, instead of the whole bundle.
- `mvn clean test` runs Checkstyle, tests, the coverage report, and the coverage check.
- GitHub Actions runs `mvn clean verify` on pushes to main and on pull requests.
- Pull requests are reviewed by at least two team members. The team contract requires the branch to compile, tests to pass, and Checkstyle to report no new errors before review.
- Representative PRs: [Checkstyle and documentation](https://github.com/zdonghe/207-project/pull/11), [search](https://github.com/zdonghe/207-project/pull/17), [save and load favourites](https://github.com/zdonghe/207-project/pull/19), [view history](https://github.com/zdonghe/207-project/pull/20), and [search normalization](https://github.com/zdonghe/207-project/pull/24).

## Known limitations

- Compare is not integrated in the current build.
- Offline history shows management company as not recorded because registration lookup is live-only.
- Evaluation item category names are not shown as a separate grouped view in the history screen yet.
- The bundled BALLIOL cache is a 10-building sample, not the full dataset.
- The evaluation dataset may be labelled Retired on the public page even though CKAN reports it as active.

## Design decisions and trade-offs

- **Live API with offline fallback:** the app stays useful when the network is unavailable, at the cost of showing a smaller BALLIOL sample while offline.
- **Read-only live data:** search and history do not write to CKAN. This keeps the app safe and avoids authentication and rate-limit problems.
- **JSON favourites file:** simple, inspectable, and sufficient for a single-user desktop app. A database would add complexity without improving the MVP.
- **Interfaces at layer boundaries:** more classes and wiring, but tests can substitute fakes and the dependency rule is easy to verify.
- **SwingWorker:** keeps the UI responsive during network and file operations for search, history, load, and remove, at the cost of extra state handling for loading and error paths.
- **Compare pending:** the use-case and presentation pieces can be developed independently, but compare must not be presented as complete until the view and repository implementation are integrated.

## Extensibility and future work

- Add the compare view and production `EvaluationRepository` implementation, then wire them in `AppBuilder`.
- Add more normalization filters and ranking rules for address formats.
- Add a separate favourite entity if notes, custom ordering, or timestamps are needed.
- Add more data sources or a larger cache without changing the use cases.
- Add automated CI if the team wants the same Maven checks enforced on every push.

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
