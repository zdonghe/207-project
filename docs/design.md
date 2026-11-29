# Design

## Clean Architecture

The application follows Clean Architecture. Dependencies point inward.

| Layer                  | Package                      | Responsibility                                                                       |
| ---------------------- | ---------------------------- | ------------------------------------------------------------------------------------ |
| Entities               | `entity`                     | Entity classes and enterprise rules. No Swing, data access, or API dependencies.     |
| Use Cases              | `use_case`                   | Application rules, input and output boundaries and data, and data access interfaces. |
| Interface Adapters     | `interface_adapter`          | Controllers, presenters, and view models.                                            |
| Frameworks and Drivers | `view`, `data_access`, `app` | Swing views, CKAN client, local cache, and the composition root.                     |

Current implementation:

- Entity layer implemented and tested.
- Maven build with Java 11, Checkstyle, JUnit 5, and Surefire.
- Search use case, controller, presenter, view model, and search screen implemented with an in-memory data source.
- Live CKAN data access and the offline cache are next.
- Detail, compare, and save/load planned.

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

### Search (implemented with sample data)

![Search sequence](diagrams/search-sequence.svg)

### Detail (planned)

![Detail sequence](diagrams/detail-sequence.svg)

### Compare two buildings (planned)

![Compare sequence](diagrams/compare-sequence.svg)

### Save/load (planned)

![Save/load sequence](diagrams/save-load-sequence.svg)

The detail, compare, and save/load diagrams describe the target design. Their interactors, controllers, presenters, and views are not implemented yet.

## Design patterns

Implemented or in progress:

- **Adapter:** `CkanApiClient` will implement `BuildingDataSource`, hiding HTTP and JSON details from the search use case.
- **Repository:** `CachedBuildingRepository` hides local cache access behind `BuildingDataSource`.
- **Observer:** presenters update view models, and views observe those updates in the search slice.

Planned:

- **Strategy:** address normalization rules and ranking strategies.
- **Chain of Responsibility:** address normalization handlers.

The planned patterns are part of the target design. They should not be described as implemented until the code exists.

## Design principles

- **SRP:** entity rules, the API adapter, the cache repository, and the record mapper have separate responsibilities.
- **DIP:** the search interactor depends on `BuildingDataSource`, not on HTTP or file APIs. Data access implements the interface.
- **ISP:** small interfaces keep each use case dependent only on the operations it needs.
- **OCP:** new normalization rules and ranking strategies can be added without changing interactors. This is a design goal for later use cases.

## Diagram sources

The editable PlantUML sources are in `diagrams/`. Regenerate the SVG and PNG images with:

```bash
java -jar plantuml.jar -tsvg docs/diagrams/*.puml
java -jar plantuml.jar -tpng docs/diagrams/*.puml
```
