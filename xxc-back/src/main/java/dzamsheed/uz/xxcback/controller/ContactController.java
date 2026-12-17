package dzamsheed.uz.xxcback.controller;

import dzamsheed.uz.xxcback.dto.request.ContactRequest;
import dzamsheed.uz.xxcback.exception.TooManyRequestsException;
import dzamsheed.uz.xxcback.service.ContactRateLimiter;
import dzamsheed.uz.xxcback.service.ContactService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/contacts")
@RequiredArgsConstructor
public class ContactController {

    private final ContactService contactService;
    private final ContactRateLimiter rateLimiter;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> submit(
            @Valid @RequestPart("data") ContactRequest request,
            @RequestPart(value = "files", required = false) List<MultipartFile> files,
            HttpServletRequest httpRequest
    ) {
        // IP — nginx orqali kelganda server.forward-headers-strategy=native tufayli haqiqiy mijoz IP'si
        if (!rateLimiter.tryAcquire(httpRequest.getRemoteAddr())) {
            throw new TooManyRequestsException("Juda ko'p murojaat. Birozdan keyin qayta urinib ko'ring.");
        }
        contactService.submit(request, files);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
