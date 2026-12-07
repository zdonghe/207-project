# API

## Source

City of Toronto Open Data CKAN API.

- CKAN API guide: https://docs.ckan.org/en/latest/api/
- Evaluation dataset: https://open.toronto.ca/dataset/apartment-building-evaluation/
- Registration dataset: https://open.toronto.ca/dataset/apartment-building-registration/

## Resources

- Apartment Building Evaluation, 2023-current: `244f7a02-da5c-425b-b55f-fbdd133dd732`
  - 7,159 records
  - Dataset refreshed 2026-12-07
- Apartment Building Registration: `3ad76a8c-0518-4df2-b94e-8c747d62f8c1`
  - 3,611 records
  - Datastore resource last modified 2026-07-05
  - Dataset last refreshed 2026-11-24
- Bundled registration snapshot: `/data/balliol-registrations.json`, the 10 BALLIOL registration records used when the live registration request fails.

Both resources were queried successfully on 2026-12-07.

## Evaluation endpoint

`CkanApiClient` uses `datastore_search` on the evaluation resource. It searches by address, ward, or building ID. CKAN `q` is full-text, so the client filters the returned records locally to RSN, address, ward, and ward name. The match is recall-oriented: a numeric ward key is also tested as an address substring, so a ward query can return a building whose address contains that number even when the building is in another ward. Requests are capped at 10,000 records. If the live request fails, search falls back to the bundled BALLIOL snapshot. Live responses are not written to disk.

Example request:

```text
GET https://ckan0.cf.opendata.inter.prod-toronto.ca/api/3/action/datastore_search?resource_id=244f7a02-da5c-425b-b55f-fbdd133dd732&q=BALLIOL&limit=10000
```

Observed result:

- `success: true`
- `total: 20`
- 10 distinct buildings after grouping evaluation records by RSN
- Records include `RSN`, `SITE ADDRESS`, `WARD`, `WARDNAME`, `YEAR EVALUATED`, `CURRENT BUILDING EVAL SCORE`, and the evaluation item fields

Field mapping:

| CKAN field | Project field |
| --- | --- |
| `RSN` | `Building.rsn` |
| `SITE ADDRESS` | `Building.address` |
| `WARD` | `Building.ward` |
| `WARDNAME` | `Building.wardName` |
| `YEAR BUILT` | `Building.yearBuilt` |
| `CONFIRMED STOREYS` | `Building.storeys` |
| `CONFIRMED UNITS` | `Building.units` |
| `PROPERTY TYPE` | `Building.propertyType` |
| `LATITUDE` | `Building.latitude` |
| `LONGITUDE` | `Building.longitude` |
| `YEAR EVALUATED` | `Evaluation.year` |
| `EVALUATION COMPLETED ON` | `Evaluation.completedOn` |
| `CURRENT BUILDING EVAL SCORE` | `Evaluation.currentScore` |
| `PROACTIVE BUILDING SCORE` | `Evaluation.proactiveScore` |
| `CURRENT REACTIVE SCORE` | `Evaluation.reactiveScore` |

The mapper also accepts `PROP_MANAGEMENT_COMPANY_NAME` or `MANAGEMENT COMPANY` when either field is present in an evaluation record, using it as `Building.managementCompany`.

Each evaluation item column becomes an `EvaluationItem`. The mapper treats every field outside its non-item denylist as an item candidate and keeps only values from 0 to 3 or `N/A`. It does not populate category, weight, or description: every item has an empty category, weight `1.0`, and an empty description. The history output therefore groups all items under `Other`, and the history screen does not render category rows. The mapper ignores non-item fields such as registration year, `NO OF AREAS EVALUATED`, `NUMBERING OF PROPERTY`, grid coordinates, and record identifiers.

If the response is truncated because the datastore total is larger than the request limit, the search result is marked as truncated and the UI warns that only part of the data is shown. The current evaluation dataset has fewer than 10,000 records, so this warning cannot trigger against the live data today; the code path is covered by unit tests.

## Registration endpoint

`CkanRegistrationClient` uses `datastore_search` on the registration resource. The history use case calls it when the evaluation data does not contain a management company. The client filters by exact RSN and reads `PROP_MANAGEMENT_COMPANY_NAME`. If the live request fails with an `IOException`, it reads `/data/balliol-registrations.json` instead.

Actual request shape:

```text
GET https://ckan0.cf.opendata.inter.prod-toronto.ca/api/3/action/datastore_search?resource_id=3ad76a8c-0518-4df2-b94e-8c747d62f8c1&filters=%7B%22RSN%22%3A%224244920%22%7D&limit=5
```

The `filters` value is URL-encoded JSON:

```json
{"RSN":"4244920"}
```

Observed result for RSN `4244920`:

- `success: true`
- `RSN`: `4244920` (JSON number, not a string)
- `SITE_ADDRESS`: `"118  BALLIOL ST "` (two spaces after `118` and a trailing space; the client trims the value)
- `PROP_MANAGEMENT_COMPANY_NAME`: `SHIPLAKE PROPERTIES LTD.`

The registration client uses `RSN` only as the lookup key. It does not create a `Building` or set `Building.managementCompany`.

Field mapping:

| CKAN field | Project field |
| --- | --- |
| `RSN` | Registration lookup key |
| `PROP_MANAGEMENT_COMPANY_NAME` | `HistoryOutputData.Profile.managementCompany` |

Behaviour:

- The registration lookup runs only when the evaluation record does not already have a management company.
- If the live registration request fails with an `IOException`, the client reads the bundled BALLIOL registration snapshot.
- If the RSN is not in the snapshot, or the snapshot cannot be read, the history still loads and the company is shown as not recorded.
- The client does not write to the registration dataset.
- The request limit is 5 records because RSN is expected to identify one building.

## Compare usage

`BuildingEvaluationRepository` uses `datastore_search` on the same evaluation resource. `findByRsn` queries by RSN, `findByWard` queries by ward, and both filter exact matches locally. If the live request fails, it reads the bundled BALLIOL evaluation snapshot. Ward benchmarks are calculated locally from the ward result. The compare client does not write to CKAN.

## Endpoints not used

`package_search`, `package_show`, `datastore/dump`, and CKAN field metadata are available on this instance, but the current client does not call them. `datastore_search_sql` returns 404 on this instance, so evaluation search filtering and grouping are done locally. Registration lookup filtering is sent to CKAN through the `filters` parameter, with a local exact-RSN check on the returned records. Compare uses the same evaluation resource and aggregates ward benchmarks locally.

## Data handling and cache

- The evaluation API response is read-only.
- The bundled evaluation cache contains 10 BALLIOL buildings. It is a development and demo sample, not the full dataset.
- The evaluation cache is used only when the live evaluation request fails. Search, history, and compare share it.
- The live registration lookup is not cached. On an `IOException`, the client falls back to the bundled BALLIOL registration snapshot.
- Offline history shows the management company for nine of the ten bundled BALLIOL registration records. RSN `4153770` has no company on record; buildings outside the sample show not recorded.
- If live evaluation search succeeds but the registration request uses the snapshot, the history screen does not show a separate snapshot notice.
- The app does not persist live API responses.

## Verification

The API clients are covered by `CkanApiClientTest` and `CkanRegistrationClientTest`. The mapper and fallback path are covered by `CkanBuildingMapperTest`, `CachedBuildingRepositoryTest`, and `FallbackBuildingDataSourceTest`. The compare repository is covered by `BuildingEvaluationRepositoryTest`.

## Notes

- The API is keyless.
- The public dataset page may render the evaluation dataset as "Retired," but the CKAN API reports `is_retired: false`, `state: active`, and `last_refreshed: 2026-12-07`. The API metadata is the source of truth for this project.
- Evaluation data may be incomplete, delayed, or revised. The 2023 evaluation process changed the categories and weights, so pre-2023 data is not directly comparable.
