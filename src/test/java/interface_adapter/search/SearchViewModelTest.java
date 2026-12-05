package interface_adapter.search;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

/**
 * Tests the search view model's single-state notification behavior.
 */
class SearchViewModelTest {

  @Test
  void setStateFiresOneStateEvent() {
    SearchViewModel viewModel = new SearchViewModel();
    AtomicInteger stateEvents = new AtomicInteger();
    PropertyChangeListener listener = event -> {
      if ("state".equals(event.getPropertyName())) {
        stateEvents.incrementAndGet();
      }
    };
    viewModel.addPropertyChangeListener(listener);

    viewModel.setState(new SearchState(List.of(row()), "Found 1 building."));

    assertEquals(1, stateEvents.get());
    assertEquals(1, viewModel.getState().getRows().size());
    assertEquals("Found 1 building.", viewModel.getState().getMessage());
  }

  @Test
  void removePropertyChangeListenerStopsNotifications() {
    SearchViewModel viewModel = new SearchViewModel();
    AtomicInteger events = new AtomicInteger();
    PropertyChangeListener listener = event -> events.incrementAndGet();
    viewModel.addPropertyChangeListener(listener);
    viewModel.removePropertyChangeListener(listener);

    viewModel.setState(new SearchState(List.of(), "No matches."));

    assertEquals(0, events.get());
  }

  private static SearchRow row() {
    return new SearchRow(
        "1",
        "1 FIRST ST - Ward 12",
        "1 FIRST ST",
        "12",
        "Toronto-St. Paul's",
        80,
        2024,
        1);
  }
}
