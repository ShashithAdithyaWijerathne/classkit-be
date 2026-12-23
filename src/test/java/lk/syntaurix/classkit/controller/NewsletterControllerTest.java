package lk.syntaurix.classkit.controller;

import lk.syntaurix.classkit.exceptions.GlobalExceptionHandler;
import lk.syntaurix.classkit.repo.ContactInquiryRepository;
import lk.syntaurix.classkit.service.CatalogService;
import lk.syntaurix.classkit.service.NewsletterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class NewsletterControllerTest {
    private NewsletterService service;
    private MockMvc mvc;
    @BeforeEach void setUp() {
        service = mock(NewsletterService.class);
        // Register both controllers so duplicate catalogue routes fail during setup.
        var catalog = new CatalogController(mock(CatalogService.class), mock(ContactInquiryRepository.class));
        mvc = MockMvcBuilders.standaloneSetup(catalog, new NewsletterController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }
    @Test void savesValidRequestWithoutExposingEmailOrClaimingMailWasSent() throws Exception {
        mvc.perform(post("/api/v1/catalog/newsletter").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"parent@example.test\",\"consent\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.statusCode").value("200"))
                .andExpect(jsonPath("$.statusDescription").value("Your request has been saved. Email confirmation is not yet enabled."))
                .andExpect(jsonPath("$.payload").doesNotExist());
        verify(service).requestUpdates("parent@example.test");
    }
    @Test void rejectsInvalidEmailMissingConsentAndOversizedAddressesBeforeService() throws Exception {
        for (String body : new String[]{"{\"email\":\"invalid\",\"consent\":true}",
                "{\"email\":\"parent@example.test\"}", "{\"email\":\"parent@example.test\",\"consent\":false}",
                "{\"email\":\"" + "a".repeat(150) + "@example.test\",\"consent\":true}"}) {
            mvc.perform(post("/api/v1/catalog/newsletter").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.statusCode").value("400"));
        }
        verifyNoInteractions(service);
    }
    @Test void rejectsMalformedJson() throws Exception {
        mvc.perform(post("/api/v1/catalog/newsletter").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}
