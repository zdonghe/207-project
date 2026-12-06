package interface_adapter.save_favourite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import use_case.save_favourite.SaveFavouriteOutputData;

/** Unit tests for the Save Favourite presenter. */
class SaveFavouritePresenterTest {

  @Test
  void successUpdatesStateAndNotifiesListeners() {
    SaveFavouriteViewModel viewModel = new SaveFavouriteViewModel();
    SaveFavouritePresenter presenter = new SaveFavouritePresenter(viewModel);
    AtomicInteger events = new AtomicInteger();
    viewModel.addPropertyChangeListener(event -> events.incrementAndGet());

    presenter.prepareSuccessView(new SaveFavouriteOutputData("12345"));

    SaveFavouriteState state = viewModel.getState();
    assertTrue(state.isSuccess());
    assertEquals("12345", state.getRsn());
    assertEquals("Building saved successfully!", state.getMessage());
    assertEquals(1, events.get());
  }

  @Test
  void failureUpdatesStateAndNotifiesListeners() {
    SaveFavouriteViewModel viewModel = new SaveFavouriteViewModel();
    SaveFavouritePresenter presenter = new SaveFavouritePresenter(viewModel);
    AtomicInteger events = new AtomicInteger();
    viewModel.addPropertyChangeListener(event -> events.incrementAndGet());

    presenter.prepareFailView("Unable to save favourite.");

    SaveFavouriteState state = viewModel.getState();
    assertFalse(state.isSuccess());
    assertEquals("", state.getRsn());
    assertEquals("Unable to save favourite.", state.getMessage());
    assertEquals(1, events.get());
  }
}
