package lk.syntaurix.classkit.repo;

import lk.syntaurix.classkit.entity.CmsContent;
import lk.syntaurix.classkit.enums.CmsContentType;
import lk.syntaurix.classkit.enums.ContentPublishStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CmsContentRepository extends JpaRepository<CmsContent, Long> {
    List<CmsContent> findByContentTypeAndPublishStatusOrderByDisplayOrderAscIdAsc(
            CmsContentType contentType, ContentPublishStatus status);
    List<CmsContent> findByPublishStatusOrderByContentTypeAscDisplayOrderAsc(ContentPublishStatus status);
    List<CmsContent> findAllByOrderByContentTypeAscDisplayOrderAscIdAsc();
    Optional<CmsContent> findByContentKey(String contentKey);
}
