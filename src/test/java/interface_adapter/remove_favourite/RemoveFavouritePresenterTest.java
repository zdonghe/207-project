package interface_adapter.remove_favourite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import use_case.remove_favourite.RemoveFavouriteOutputData;

/** Unit tests for the Remove Favourite presenter. */
class RemoveFavouritePresenterTest {

  @Test
  void successUpdatesStateAndNotifiesListeners() {
    RemoveFavouriteViewModel viewModel = new RemoveFavouriteViewModel();
    RemoveFavouritePresenter presenter = new RemoveFavouritePresenter(viewModel);
    AtomicInteger events = new AtomicInteger();
    viewModel.addPropertyChangeListener(event -> events.incrementAndGet());

    presenter.prepareSuccessView(new RemoveFavouriteOutputData("12345"));

    RemoveFavouriteState state = viewModel.getState();
    assertTrue(state.isSuccess());
    assertEquals("Building 12345 removed from favourites.", state.getMessage());
    assertEquals(1, events.get());
  }

  @Test
  void failureUpdatesStateAndNotifiesListeners() {
    RemoveFavouriteViewModel viewModel = new RemoveFavouriteViewModel();
    RemoveFavouritePresenter presenter = new RemoveFavouritePresenter(viewModel);
    AtomicInteger events = new AtomicInteger();
    viewModel.addPropertyChangeListener(event -> events.incrementAndGet());

    presenter.prepareFailView("Unable to remove favourite.");

    RemoveFavouriteState state = viewModel.getState();
    assertFalse(state.isSuccess());
    assertEquals("Unable to remove favourite.", state.getMessage());
    assertEquals(1, events.get());
  }
}
