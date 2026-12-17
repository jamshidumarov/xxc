package dzamsheed.uz.xxcback.dto.request;

import dzamsheed.uz.xxcback.domain.enums.ContactType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ContactRequest(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Pattern(regexp = "^\\+?[0-9\\s\\-()]{7,20}$") String phone,
        @Email @Size(max = 200) String email,
        @NotNull ContactType type,
        @Size(max = 5000) String message,
        /** Honeypot: odam ko'rmaydigan maydon. To'ldirilgan bo'lsa — bu bot. */
        String website
) {}
