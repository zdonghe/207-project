# Design

## Clean Architecture

The application follows Clean Architecture. Dependencies point inward.

| Layer                  | Package                      | Responsibility                                                                       |
| ---------------------- | ---------------------------- | ------------------------------------------------------------------------------------ |
| Entities               | `entity`                     | Entity classes and enterprise rules. No Swing, data access, or API dependencies.     |
| Use Cases              | `use_case`                   | Application rules, input and output boundaries and data, and data access interfaces. |
| Interface Adapters     | `interface_adapter`          | Controllers, presenters, and view models.                                            |
| Frameworks and Drivers | `view`, `data_access`, `app` | Swing views, CKAN client, bundled cache, and the composition root.                   |

Current implementation:

- Entity layer implemented and tested.
- Maven build with Java 11, Checkstyle, JUnit 5, and Surefire.
- Search use case, controller, presenter, view model, and search screen implemented.
- Search reads live CKAN data and falls back to a bundled BALLIOL snapshot.
- Search requests run off the event dispatch thread, and results render back on it.
- Search text normalization uses an ordered Pipes and Filters pipeline with Template Method filters.
- CKAN JSON is parsed with Gson 2.15.0 over the Java 11 `HttpClient`.
- Save/load favourites implemented with JSON persistence and a Swing screen.
- View building evaluation history implemented with a Swing detail screen.
- The Swing UI uses FlatLaf 3.8 with a custom theme and short screen fades.
- Compare planned.

![Architecture](diagrams/architecture.svg)

## Entity layer

The Entity layer holds the program's model and enterprise rules. It has no dependency on Swing, data access, or the CKAN API.

The implemented entities are:

- `Building`
- `Evaluation`
- `EvaluationItem`
- `EvaluationChange`
- `Severity`

`Score`, `ScoreType`, `RiskLevel`, and `Favourite` are planned. The current `Evaluation` stores its three scores as `Integer` fields rather than `Score` objects.

### UML class diagram

![UML class diagram](diagrams/class-diagram.svg)

The diagram shows the target entity model. The planned entities listed above are drawn with a `<<planned>>` stereotype and are not implemented yet.

## Use case flows

### Search (implemented)

![Search sequence](diagrams/search-sequence.svg)

Search uses `FallbackBuildingDataSource`. It calls `CkanApiClient` first, then
`CachedBuildingRepository` if the live request fails. The cache is a read-only
bundled BALLIOL snapshot; successful live results are not written to disk.
`BuildingMatcher` normalizes queries and filters live and cached results with the
same rules. CKAN requests are capped at 10,000 records, and the status message
warns when results are partial.

`BuildingMatcher` delegates normalization to `SearchTextNormalizer`, an ordered
Pipes and Filters pipeline. The filters trim and uppercase text, remove accents,
remove unit suffixes, remove punctuation, expand street types, expand directions,
and collapse whitespace. `AbstractNormalizationHandler` uses Template Method: it
fixes the forwarding algorithm, and each subclass supplies one transformation.
All filters run, so this is intentionally not classic Chain of Responsibility.
BuildingMatcher stays the public entry point, so callers do not depend on the
pipeline structure.

### Detail (implemented)

![Detail sequence](diagrams/detail-sequence.svg)

### Compare two buildings (planned)

![Compare sequence](diagrams/compare-sequence.svg)

### Save/load (implemented)

![Save/load sequence](diagrams/save-load-sequence.svg)

The compare diagram describes the target design. Its interactor, controller, presenter, and view are not implemented yet.

## Design patterns

Implemented:

- **Adapter:** `CkanApiClient` implements `BuildingDataSource`, hiding HTTP and JSON details from the search use case.
- **Repository:** `CachedBuildingRepository` hides the bundled snapshot behind `BuildingDataSource`.
- **Observer:** presenters update view models, and views observe those updates in the search, history, and favourites slices.
- **Pipes and Filters:** `SearchTextNormalizer` passes search text through ordered normalization filters.
- **Template Method:** `AbstractNormalizationHandler.handle` fixes the forwarding algorithm, and each filter supplies one transformation.

![Query normalization pipeline](diagrams/normalization-pipeline.svg)

Planned:

- **Strategy:** alternative ranking strategies.

The planned patterns are part of the target design. They should not be described as implemented until the code exists.

## Design principles

- **SRP:** entity rules, the API adapter, the cache repository, the record mapper, the query matcher, and each normalization filter have separate responsibilities.
- **DIP:** the search interactor depends on `BuildingDataSource`, not on HTTP or file APIs. Data access implements the interface.
- **ISP:** small interfaces keep each use case dependent only on the operations it needs.
- **OCP:** new normalization rules are added by implementing one filter and inserting it into `SearchTextNormalizer`; `BuildingMatcher` and `SearchInteractor` do not change. New ranking strategies remain planned.

## Diagram sources

The editable PlantUML sources are in `diagrams/`. Regenerate the SVG and PNG images with:

```bash
java -jar plantuml.jar -tsvg docs/diagrams/*.puml
java -jar plantuml.jar -tpng docs/diagrams/*.puml
```
