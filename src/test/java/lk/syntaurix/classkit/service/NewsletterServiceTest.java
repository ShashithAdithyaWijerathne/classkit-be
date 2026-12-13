package lk.syntaurix.classkit.service;
import lk.syntaurix.classkit.repo.NewsletterRequestRepository;
import lk.syntaurix.classkit.service.impl.NewsletterServiceImpl;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class NewsletterServiceTest {
    @Test void normalizesCaseAndUsesAtomicRequestPersistence() {
        var repository = mock(NewsletterRequestRepository.class);
        var service = new NewsletterServiceImpl(repository);
        service.requestUpdates(" Parent@Example.Test ");
        verify(repository).requestUpdates(eq("parent@example.test"), any(Instant.class));
    }
    @Test void persistenceFailureIsPropagatedRatherThanClaimingSuccess() {
        var repository = mock(NewsletterRequestRepository.class);
        doThrow(new IllegalStateException("database unavailable")).when(repository).requestUpdates(anyString(),any());
        assertThrows(IllegalStateException.class, () -> new NewsletterServiceImpl(repository).requestUpdates("parent@example.test"));
    }
}
