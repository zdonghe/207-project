package use_case.save_favourite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit tests for the Save Favourite interactor. */
class SaveFavouriteInteractorTest {

  @Test
  void nullInputIsRejected() {
    FakeRepository repository = new FakeRepository();
    FakeOutputBoundary output = new FakeOutputBoundary();
    SaveFavouriteInteractor interactor =
        new SaveFavouriteInteractor(repository, output);

    interactor.execute(null);

    assertEquals("No building selected.", output.failureMessage);
    assertNull(output.successData);
    assertTrue(repository.saved.isEmpty());
  }

  @Test
  void blankRsnIsRejected() {
    FakeRepository repository = new FakeRepository();
    FakeOutputBoundary output = new FakeOutputBoundary();
    SaveFavouriteInteractor interactor =
        new SaveFavouriteInteractor(repository, output);

    interactor.execute(new SaveFavouriteInputData("   "));

    assertEquals("No building selected.", output.failureMessage);
    assertNull(output.successData);
    assertTrue(repository.saved.isEmpty());
  }

  @Test
  void duplicateFavouriteIsRejected() {
    FakeRepository repository = new FakeRepository();
    repository.saved.add("12345");
    FakeOutputBoundary output = new FakeOutputBoundary();
    SaveFavouriteInteractor interactor =
        new SaveFavouriteInteractor(repository, output);

    interactor.execute(new SaveFavouriteInputData("12345"));

    assertEquals("Building is already a favourite.", output.failureMessage);
    assertNull(output.successData);
    assertEquals(1, repository.saved.size());
  }

  @Test
  void successfulSaveTrimsTheRsn() {
    FakeRepository repository = new FakeRepository();
    FakeOutputBoundary output = new FakeOutputBoundary();
    SaveFavouriteInteractor interactor =
        new SaveFavouriteInteractor(repository, output);

    interactor.execute(new SaveFavouriteInputData(" 12345 "));

    assertNotNull(output.successData);
    assertEquals("12345", output.successData.getRsn());
    assertEquals(List.of("12345"), repository.saved);
    assertNull(output.failureMessage);
  }

  @Test
  void containsFailureIsReported() {
    FakeRepository repository = new FakeRepository();
    repository.failOnContains = true;
    FakeOutputBoundary output = new FakeOutputBoundary();
    SaveFavouriteInteractor interactor =
        new SaveFavouriteInteractor(repository, output);

    interactor.execute(new SaveFavouriteInputData("12345"));

    assertEquals("Unable to save favourite.", output.failureMessage);
    assertNull(output.successData);
    assertTrue(repository.saved.isEmpty());
  }

  @Test
  void saveFailureIsReported() {
    FakeRepository repository = new FakeRepository();
    repository.failOnSave = true;
    FakeOutputBoundary output = new FakeOutputBoundary();
    SaveFavouriteInteractor interactor =
        new SaveFavouriteInteractor(repository, output);

    interactor.execute(new SaveFavouriteInputData("12345"));

    assertEquals("Unable to save favourite.", output.failureMessage);
    assertNull(output.successData);
  }

  private static final class FakeRepository implements FavouriteRepository {
    private final List<String> saved = new ArrayList<>();
    private boolean failOnContains;
    private boolean failOnSave;

    @Override
    public boolean contains(String rsn) throws IOException {
      if (failOnContains) {
        throw new IOException("Simulated contains failure");
      }
      return saved.contains(rsn);
    }

    @Override
    public void save(String rsn) throws IOException {
      if (failOnSave) {
        throw new IOException("Simulated save failure");
      }
      if (!saved.contains(rsn)) {
        saved.add(rsn);
      }
    }

    @Override
    public List<String> getAll() {
      return new ArrayList<>(saved);
    }

    @Override
    public void remove(String rsn) {
      saved.remove(rsn);
    }
  }

  private static final class FakeOutputBoundary
      implements SaveFavouriteOutputBoundary {
    private SaveFavouriteOutputData successData;
    private String failureMessage;

    @Override
    public void prepareSuccessView(SaveFavouriteOutputData outputData) {
      successData = outputData;
    }

    @Override
    public void prepareFailView(String errorMessage) {
      failureMessage = errorMessage;
    }
  }
}
