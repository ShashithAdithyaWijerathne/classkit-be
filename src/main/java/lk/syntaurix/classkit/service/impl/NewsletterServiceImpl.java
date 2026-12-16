package lk.syntaurix.classkit.service.impl;

import lk.syntaurix.classkit.repo.NewsletterRequestRepository;
import lk.syntaurix.classkit.service.NewsletterService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class NewsletterServiceImpl implements NewsletterService {
    private final NewsletterRequestRepository repository;
    @Override
    @Transactional
    public void requestUpdates(String email) {
        repository.requestUpdates(email.strip().toLowerCase(Locale.ROOT), Instant.now());
    }
}
