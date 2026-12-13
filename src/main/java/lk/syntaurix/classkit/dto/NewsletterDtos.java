package lk.syntaurix.classkit.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class NewsletterDtos {
    private NewsletterDtos() { }
    public record Request(
            @NotBlank @Email @Size(max = 160) String email,
            @AssertTrue(message = "Consent is required for email updates") boolean consent) { }
}
