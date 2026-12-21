package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.NewsletterSubscriber;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NewsletterSubscriberRepository extends JpaRepository<NewsletterSubscriber, Long> {
    Optional<NewsletterSubscriber> findByEmailIgnoreCase(String email);
    Page<NewsletterSubscriber> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
