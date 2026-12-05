package data_access;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import entity.Building;
import entity.Evaluation;
import entity.EvaluationItem;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import use_case.search.BuildingDataAccessException;

/** Maps CKAN datastore records into building entities. */
public final class CkanBuildingMapper {
  private static final Set<String> NON_ITEM_FIELDS = Set.of(
      "_id",
      "RSN",
      "YEAR REGISTERED",
      "YEAR BUILT",
      "YEAR EVALUATED",
      "PROPERTY TYPE",
      "WARD",
      "WARDNAME",
      "SITE ADDRESS",
      "CONFIRMED STOREYS",
      "CONFIRMED UNITS",
      "EVALUATION COMPLETED ON",
      "CURRENT BUILDING EVAL SCORE",
      "PROACTIVE BUILDING SCORE",
      "CURRENT REACTIVE SCORE",
      "NO OF AREAS EVALUATED",
      "NUMBERING OF PROPERTY",
      "GRID",
      "LATITUDE",
      "LONGITUDE",
      "X",
      "Y",
      "rank");

  /**
   * Maps a CKAN {@code datastore_search} response or a JSON array of records.
   *
   * <p>Records for the same RSN are grouped into one building with its evaluation history.
   *
   * @param json the response or record array
   * @return the mapped buildings, in first-seen order
   * @throws BuildingDataAccessException if the JSON is missing or malformed
   */
  public List<Building> map(String json) {
    return parse(json).getBuildings();
  }

  /**
   * Parses a CKAN response and keeps its total record count.
   *
   * @param json the response or record array
   * @return the mapped buildings and total record count
   * @throws BuildingDataAccessException if the JSON is missing or malformed
   */
  public CkanSearchPage parse(String json) {
    Records records = extractRecords(json);
    Map<String, Building> buildings = new LinkedHashMap<>();
    for (JsonElement element : records.values) {
      if (!element.isJsonObject()) {
        continue;
      }
      JsonObject record = element.getAsJsonObject();
      String rsn = text(record, "RSN");
      if (rsn.isBlank()) {
        continue;
      }
      Building building = buildings.computeIfAbsent(rsn, key -> createBuilding(record, key));
      Evaluation evaluation = createEvaluation(record, rsn);
      if (evaluation != null) {
        building.addEvaluation(evaluation);
      }
    }
    return new CkanSearchPage(new ArrayList<>(buildings.values()), records.total);
  }

  private static Records extractRecords(String json) {
    if (json == null || json.isBlank()) {
      throw new BuildingDataAccessException("Building data is empty.");
    }
    final JsonElement root;
    try {
      root = JsonParser.parseString(json);
    } catch (JsonParseException ex) {
      throw new BuildingDataAccessException("Building data is not valid JSON.", ex);
    }
    if (root.isJsonArray()) {
      JsonArray array = root.getAsJsonArray();
      return new Records(array, array.size());
    }
    if (!root.isJsonObject()) {
      throw new BuildingDataAccessException("Building data has an unexpected shape.");
    }
    JsonObject response = root.getAsJsonObject();
    JsonElement success = response.get("success");
    if (success != null && success.isJsonPrimitive()
        && success.getAsJsonPrimitive().isBoolean() && !success.getAsBoolean()) {
      throw new BuildingDataAccessException("The building data request was not successful.");
    }
    JsonElement result = response.get("result");
    if (result == null || !result.isJsonObject()) {
      throw new BuildingDataAccessException("Building data is missing its result.");
    }
    JsonElement records = result.getAsJsonObject().get("records");
    if (records == null || !records.isJsonArray()) {
      throw new BuildingDataAccessException("Building data is missing its records.");
    }
    JsonArray array = records.getAsJsonArray();
    JsonElement total = result.getAsJsonObject().get("total");
    int totalRecords = total != null && total.isJsonPrimitive()
        && total.getAsJsonPrimitive().isNumber() ? total.getAsInt() : array.size();
    return new Records(array, totalRecords);
  }

  private static Building createBuilding(JsonObject record, String rsn) {
    String managementCompany = text(record, "PROP_MANAGEMENT_COMPANY_NAME");
    if (managementCompany.isBlank()) {
      managementCompany = text(record, "MANAGEMENT COMPANY");
    }
    return new Building(
        rsn,
        text(record, "SITE ADDRESS"),
        text(record, "WARD"),
        text(record, "WARDNAME"),
        integer(record, "YEAR BUILT"),
        integer(record, "CONFIRMED STOREYS"),
        integer(record, "CONFIRMED UNITS"),
        text(record, "PROPERTY TYPE"),
        managementCompany,
        decimal(record, "LATITUDE"),
        decimal(record, "LONGITUDE"));
  }

  private static Evaluation createEvaluation(JsonObject record, String rsn) {
    Integer year = integer(record, "YEAR EVALUATED");
    if (year == null) {
      return null;
    }
    return new Evaluation(
        rsn,
        year,
        date(record, "EVALUATION COMPLETED ON"),
        integer(record, "CURRENT BUILDING EVAL SCORE"),
        integer(record, "PROACTIVE BUILDING SCORE"),
        integer(record, "CURRENT REACTIVE SCORE"),
        createItems(record));
  }

  private static List<EvaluationItem> createItems(JsonObject record) {
    List<EvaluationItem> items = new ArrayList<>();
    for (Map.Entry<String, JsonElement> entry : record.entrySet()) {
      if (NON_ITEM_FIELDS.contains(entry.getKey())) {
        continue;
      }
      String rawScore = text(entry.getValue());
      Integer score = parseScore(rawScore);
      if (score == null && !"N/A".equalsIgnoreCase(rawScore)) {
        continue;
      }
      items.add(new EvaluationItem(entry.getKey(), "", score, 1.0, ""));
    }
    return items;
  }

  private static Integer parseScore(String rawScore) {
    try {
      int score = Integer.parseInt(rawScore);
      return score >= 0 && score <= 3 ? score : null;
    } catch (NumberFormatException ex) {
      return null;
    }
  }

  private static String text(JsonObject object, String key) {
    JsonElement value = object.get(key);
    return text(value);
  }

  private static String text(JsonElement value) {
    if (value == null || value.isJsonNull()) {
      return "";
    }
    if (!value.isJsonPrimitive()) {
      throw new BuildingDataAccessException("Building data has an unexpected field type.");
    }
    return value.getAsString().trim();
  }

  private static Integer integer(JsonObject object, String key) {
    String value = text(object, key);
    if (value.isBlank()) {
      return null;
    }
    try {
      return Integer.valueOf(value);
    } catch (NumberFormatException ex) {
      return null;
    }
  }

  private static Double decimal(JsonObject object, String key) {
    String value = text(object, key);
    if (value.isBlank()) {
      return null;
    }
    try {
      return Double.valueOf(value);
    } catch (NumberFormatException ex) {
      return null;
    }
  }

  private static LocalDate date(JsonObject object, String key) {
    String value = text(object, key);
    if (value.isBlank()) {
      return null;
    }
    try {
      return LocalDate.parse(value);
    } catch (DateTimeParseException ex) {
      return null;
    }
  }

  private static final class Records {
    private final JsonArray values;
    private final int total;

    private Records(JsonArray values, int total) {
      this.values = values;
      this.total = total;
    }
  }
}
