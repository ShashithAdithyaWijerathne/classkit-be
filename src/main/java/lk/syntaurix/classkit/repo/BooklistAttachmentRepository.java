package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.BooklistAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BooklistAttachmentRepository extends JpaRepository<BooklistAttachment, Long> {
    Optional<BooklistAttachment> findByStorageKey(String storageKey);
}
