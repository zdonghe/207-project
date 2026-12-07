package interface_adapter.compare;

import use_case.compare.CompareOutputBoundary;
import use_case.compare.CompareOutputData;

/** Converts comparison use-case output into observable view state. */
public final class ComparePresenter implements CompareOutputBoundary {
  private final CompareViewModel viewModel;

  /** Creates the presenter. */
  public ComparePresenter(CompareViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void present(CompareOutputData outputData) {
    viewModel.setState(new CompareState(
        outputData, outputData.getMessage(), false));
  }

  @Override
  public void presentError(String message) {
    viewModel.setState(new CompareState(null, message, true));
  }
}
