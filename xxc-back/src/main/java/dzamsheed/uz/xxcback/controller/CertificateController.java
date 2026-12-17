package dzamsheed.uz.xxcback.controller;

import dzamsheed.uz.xxcback.domain.enums.CertificateType;
import dzamsheed.uz.xxcback.dto.response.CertificateResponse;
import dzamsheed.uz.xxcback.service.CertificateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/certificates")
@RequiredArgsConstructor
public class CertificateController {

    private final CertificateService certificateService;

    @GetMapping
    public ResponseEntity<List<CertificateResponse>> getAll(
            @RequestParam(required = false) CertificateType type
    ) {
        if (type != null) {
            return ResponseEntity.ok(certificateService.findByType(type));
        }
        return ResponseEntity.ok(certificateService.findAll());
    }
}
