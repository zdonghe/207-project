package use_case.remove_favourite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.save_favourite.FavouriteRepository;

/** Unit tests for the Remove Favourite interactor. */
class RemoveFavouriteInteractorTest {

  @Test
  void nullRsnIsRejected() {
    FakeRepository repository = new FakeRepository();
    FakeOutputBoundary output = new FakeOutputBoundary();
    RemoveFavouriteInteractor interactor =
        new RemoveFavouriteInteractor(repository, output);

    interactor.execute(null);

    assertEquals("Please select a favourite to remove.", output.failureMessage);
    assertNull(output.successData);
  }

  @Test
  void blankRsnIsRejected() {
    FakeRepository repository = new FakeRepository();
    FakeOutputBoundary output = new FakeOutputBoundary();
    RemoveFavouriteInteractor interactor =
        new RemoveFavouriteInteractor(repository, output);

    interactor.execute("   ");

    assertEquals("Please select a favourite to remove.", output.failureMessage);
    assertNull(output.successData);
  }

  @Test
  void missingFavouriteIsRejected() {
    FakeRepository repository = new FakeRepository();
    FakeOutputBoundary output = new FakeOutputBoundary();
    RemoveFavouriteInteractor interactor =
        new RemoveFavouriteInteractor(repository, output);

    interactor.execute("12345");

    assertEquals("Building is not in favourites.", output.failureMessage);
    assertNull(output.successData);
  }

  @Test
  void successfulRemovalTrimsTheRsn() {
    FakeRepository repository = new FakeRepository();
    repository.saved.add("12345");
    FakeOutputBoundary output = new FakeOutputBoundary();
    RemoveFavouriteInteractor interactor =
        new RemoveFavouriteInteractor(repository, output);

    interactor.execute(" 12345 ");

    assertNotNull(output.successData);
    assertEquals("12345", output.successData.getRsn());
    assertTrue(repository.saved.isEmpty());
    assertNull(output.failureMessage);
  }

  @Test
  void containsFailureIsReported() {
    FakeRepository repository = new FakeRepository();
    repository.failOnContains = true;
    FakeOutputBoundary output = new FakeOutputBoundary();
    RemoveFavouriteInteractor interactor =
        new RemoveFavouriteInteractor(repository, output);

    interactor.execute("12345");

    assertEquals("Unable to remove favourite.", output.failureMessage);
    assertNull(output.successData);
  }

  @Test
  void removeFailureIsReported() {
    FakeRepository repository = new FakeRepository();
    repository.saved.add("12345");
    repository.failOnRemove = true;
    FakeOutputBoundary output = new FakeOutputBoundary();
    RemoveFavouriteInteractor interactor =
        new RemoveFavouriteInteractor(repository, output);

    interactor.execute("12345");

    assertEquals("Unable to remove favourite.", output.failureMessage);
    assertNull(output.successData);
  }

  private static final class FakeRepository implements FavouriteRepository {
    private final List<String> saved = new ArrayList<>();
    private boolean failOnContains;
    private boolean failOnRemove;

    @Override
    public boolean contains(String rsn) throws IOException {
      if (failOnContains) {
        throw new IOException("Simulated contains failure");
      }
      return saved.contains(rsn);
    }

    @Override
    public void save(String rsn) {
      if (!saved.contains(rsn)) {
        saved.add(rsn);
      }
    }

    @Override
    public List<String> getAll() {
      return new ArrayList<>(saved);
    }

    @Override
    public void remove(String rsn) throws IOException {
      if (failOnRemove) {
        throw new IOException("Simulated remove failure");
      }
      saved.remove(rsn);
    }
  }

  private static final class FakeOutputBoundary
      implements RemoveFavouriteOutputBoundary {
    private RemoveFavouriteOutputData successData;
    private String failureMessage;

    @Override
    public void prepareSuccessView(RemoveFavouriteOutputData outputData) {
      successData = outputData;
    }

    @Override
    public void prepareFailView(String errorMessage) {
      failureMessage = errorMessage;
    }
  }
}
