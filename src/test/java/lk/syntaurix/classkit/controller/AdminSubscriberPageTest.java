package lk.syntaurix.classkit.controller;

import lk.syntaurix.classkit.entity.NewsletterSubscriber;
import lk.syntaurix.classkit.repo.NewsletterSubscriberRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminSubscriberPageTest {
    @Test
    void returnsLastPageWithStableOrderAndFullCount() {
        var repo = mock(NewsletterSubscriberRepository.class);
        var controller = new AdminController(null, null, null, null, repo);
        var request = PageRequest.of(1, 50, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        var rows = List.of(NewsletterSubscriber.builder().id(1L).build());
        when(repo.findAll(request)).thenReturn(new PageImpl<>(rows, request, 51));

        var response = controller.listNewsletter(1, 50);

        assertEquals(rows, response.getPayload());
        var meta = response.getPagination();
        assertEquals(1, meta.getPageNumber());
        assertEquals(50, meta.getPageSize());
        assertEquals(51, meta.getTotalRecords());
        assertEquals(2, meta.getPageCount());
    }
}
