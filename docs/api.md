# API

## Source

City of Toronto Open Data CKAN API.

- CKAN API guide: https://docs.ckan.org/en/latest/api/
- Evaluation dataset: https://open.toronto.ca/dataset/apartment-building-evaluation/
- Registration dataset: https://open.toronto.ca/dataset/apartment-building-registration/

## Resources

- Apartment Building Evaluation, 2023-current: `244f7a02-da5c-425b-b55f-fbdd133dd732`
  - 7,159 records
  - Dataset refreshed 2026-12-06
- Apartment Building Registration: `3ad76a8c-0518-4df2-b94e-8c747d62f8c1`
  - 3,611 records
  - Resource refreshed 2026-07-05

Both resources were queried successfully on 2026-12-06.

## Evaluation endpoint

`CkanApiClient` uses `datastore_search` on the evaluation resource. It searches by address, ward, or building ID. CKAN `q` is full-text, so the client filters the returned records locally to RSN, address, ward, and ward name. Requests are capped at 10,000 records. If the live request fails, search falls back to the bundled BALLIOL snapshot. Live responses are not written to disk.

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

Each evaluation item column becomes an `EvaluationItem`. An item value is 0 to 3, or `N/A` when the item was not evaluated. The mapper ignores non-item fields such as registration year, grid coordinates, and record identifiers.

If the response is truncated because the datastore total is larger than the request limit, the search result is marked as truncated and the UI warns that only part of the data is shown.

## Registration endpoint

`CkanRegistrationClient` uses `datastore_search` on the registration resource. The history use case calls it when the evaluation data does not contain a management company. The client filters by exact RSN and reads `PROP_MANAGEMENT_COMPANY_NAME`.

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
- `RSN`: `4244920`
- `SITE_ADDRESS`: `118  BALLIOL ST`
- `PROP_MANAGEMENT_COMPANY_NAME`: `SHIPLAKE PROPERTIES LTD.`

Field mapping:

| CKAN field | Project field |
| --- | --- |
| `RSN` | `Building.rsn` |
| `PROP_MANAGEMENT_COMPANY_NAME` | `Building.managementCompany` |

Behaviour:

- The registration lookup runs only when the evaluation record does not already have a management company.
- If the registration request fails, the history still loads. The company is shown as not recorded.
- The client does not write to the registration dataset.
- The request limit is 5 records because RSN is expected to identify one building.

## Endpoints not used

`package_search`, `package_show`, `datastore/dump`, and CKAN field metadata are available on this instance, but the current client does not call them. `datastore_search_sql` returns 404 on this instance, so filtering and grouping are done locally. The compare target design also aggregates ward benchmarks locally.

## Data handling and cache

- The evaluation API response is read-only.
- The bundled cache contains 10 BALLIOL buildings. It is a development and demo sample, not the full dataset.
- The cache is used only when the live evaluation request fails.
- The registration lookup is not cached; it is a small per-building request made on demand.
- Offline history shows management company as not recorded because the registration lookup is live-only.
- The app does not persist live API responses.

## Verification

The API clients are covered by `CkanApiClientTest` and `CkanRegistrationClientTest`. The mapper and fallback path are covered by `CkanBuildingMapperTest`, `CachedBuildingRepositoryTest`, and `FallbackBuildingDataSourceTest`.

## Notes

- The API is keyless.
- The public dataset page may render the evaluation dataset as "Retired," but the CKAN API reports `is_retired: false`, `state: active`, and `last_refreshed: 2026-12-06`. The API metadata is the source of truth for this project.
- Evaluation data may be incomplete, delayed, or revised. The 2023 evaluation process changed the categories and weights, so pre-2023 data is not directly comparable.
