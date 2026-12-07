package interface_adapter.compare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.compare.CompareOutputData;

/** Tests comparison output presentation and observable state updates. */
class ComparePresenterTest {

  @Test
  void presentStoresComparisonAndMessageInViewModel() {
    CompareViewModel viewModel = new CompareViewModel();
    ComparePresenter presenter = new ComparePresenter(viewModel);
    CompareOutputData output = new CompareOutputData(
        null, null, List.of(), false, false, false, "Summary", "Comparison ready.");

    presenter.present(output);

    assertEquals(output, viewModel.getState().getComparison());
    assertEquals("Comparison ready.", viewModel.getState().getMessage());
    assertFalse(viewModel.getState().hasError());
  }

  @Test
  void presentErrorStoresErrorState() {
    CompareViewModel viewModel = new CompareViewModel();
    ComparePresenter presenter = new ComparePresenter(viewModel);

    presenter.presentError("Choose two different buildings.");

    assertTrue(viewModel.getState().hasError());
    assertEquals("Choose two different buildings.", viewModel.getState().getMessage());
  }
}
