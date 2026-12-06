package interface_adapter.compare;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** Tests observer notifications from the comparison view model. */
class CompareViewModelTest {

  @Test
  void setStateNotifiesListenersAndCanRemoveThem() {
    CompareViewModel viewModel = new CompareViewModel();
    AtomicInteger notifications = new AtomicInteger();
    java.beans.PropertyChangeListener listener = event -> notifications.incrementAndGet();
    viewModel.addPropertyChangeListener(listener);

    CompareState state = new CompareState(null, "Ready", false);
    viewModel.setState(state);
    assertEquals(state, viewModel.getState());
    assertEquals(1, notifications.get());

    viewModel.removePropertyChangeListener(listener);
    viewModel.setState(new CompareState(null, "Failed", true));
    assertEquals(1, notifications.get());
  }
}
