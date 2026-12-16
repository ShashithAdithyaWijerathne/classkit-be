package lk.syntaurix.classkit.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lk.syntaurix.classkit.dto.NewsletterDtos;
import lk.syntaurix.classkit.dto.response.StandardResponse;
import lk.syntaurix.classkit.service.NewsletterService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/catalog/newsletter")
@RequiredArgsConstructor
@Tag(name = "Newsletter requests")
public class NewsletterController {
    private final NewsletterService newsletterService;
    @PostMapping
    @Operation(summary = "Save an idempotent pending request for future email updates",
            description = "Requires explicit consent. Does not activate a subscription or send email. Repeated requests return the same generic result.")
    public StandardResponse<Void> request(@Valid @RequestBody NewsletterDtos.Request request) {
        newsletterService.requestUpdates(request.email());
        return StandardResponse.ok("Your request has been saved. Email confirmation is not yet enabled.", null);
    }
}
