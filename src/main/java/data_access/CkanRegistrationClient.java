package data_access;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import use_case.search.BuildingDataAccessException;
import use_case.view_history.ManagementCompanyLookup;

/** Reads a building's management company from the live City of Toronto registration dataset. */
public final class CkanRegistrationClient implements ManagementCompanyLookup {
  /** Registration resource in the CKAN datastore. */
  public static final String REGISTRATION_RESOURCE_ID = "3ad76a8c-0518-4df2-b94e-8c747d62f8c1";

  private static final String RSN_FIELD = "RSN";
  private static final String COMPANY_FIELD = "PROP_MANAGEMENT_COMPANY_NAME";
  private static final int RECORD_LIMIT = 5;

  private final URI endpoint;
  private final HttpTextFetcher fetcher;

  /** Creates a client for the live registration dataset. */
  public CkanRegistrationClient() {
    this(CkanApiClient.DEFAULT_ENDPOINT, new JdkHttpTextFetcher());
  }

  CkanRegistrationClient(URI endpoint, HttpTextFetcher fetcher) {
    this.endpoint = endpoint;
    this.fetcher = fetcher;
  }

  @Override
  public Optional<String> findManagementCompany(String rsn) {
    String trimmed = rsn == null ? "" : rsn.trim();
    if (trimmed.isEmpty()) {
      return Optional.empty();
    }
    String json;
    try {
      json = fetcher.get(buildUri(trimmed));
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      throw new BuildingDataAccessException("The registration request was interrupted.", ex);
    } catch (IOException ex) {
      throw new BuildingDataAccessException("Could not reach the registration service.", ex);
    }
    return firstCompany(records(json), trimmed);
  }

  private URI buildUri(String rsn) {
    JsonObject filters = new JsonObject();
    filters.addProperty(RSN_FIELD, rsn);
    String separator = endpoint.toString().contains("?") ? "&" : "?";
    return URI.create(endpoint
        + separator
        + "resource_id=" + REGISTRATION_RESOURCE_ID
        + "&filters=" + URLEncoder.encode(filters.toString(), StandardCharsets.UTF_8)
        + "&limit=" + RECORD_LIMIT);
  }

  private static JsonArray records(String json) {
    if (json == null || json.isBlank()) {
      throw new BuildingDataAccessException("Registration data is empty.");
    }
    try {
      JsonObject response = JsonParser.parseString(json).getAsJsonObject();
      JsonElement success = response.get("success");
      if (success != null && success.isJsonPrimitive() && !success.getAsBoolean()) {
        throw new BuildingDataAccessException("The registration request was not successful.");
      }
      return response.getAsJsonObject("result").getAsJsonArray("records");
    } catch (JsonParseException | IllegalStateException | NullPointerException
             | ClassCastException ex) {
      throw new BuildingDataAccessException("Registration data has an unexpected shape.", ex);
    }
  }

  private static Optional<String> firstCompany(JsonArray records, String rsn) {
    for (JsonElement element : records) {
      if (!element.isJsonObject()) {
        continue;
      }
      JsonObject record = element.getAsJsonObject();
      if (!rsn.equalsIgnoreCase(text(record, RSN_FIELD))) {
        continue;
      }
      String company = text(record, COMPANY_FIELD);
      if (!company.isEmpty()) {
        return Optional.of(company);
      }
    }
    return Optional.empty();
  }

  private static String text(JsonObject record, String field) {
    JsonElement value = record.get(field);
    if (value == null || !value.isJsonPrimitive()) {
      return "";
    }
    return value.getAsString().trim();
  }
}
