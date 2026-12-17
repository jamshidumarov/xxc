package dzamsheed.uz.xxcback.service;

import dzamsheed.uz.xxcback.domain.enums.CertificateType;
import dzamsheed.uz.xxcback.dto.response.CertificateResponse;
import dzamsheed.uz.xxcback.repository.CertificateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CertificateService {

    private final CertificateRepository certificateRepository;

    public List<CertificateResponse> findAll() {
        return certificateRepository.findByIsActiveTrueOrderBySortOrderAscCreatedAtDesc()
                .stream().map(CertificateResponse::from).toList();
    }

    public List<CertificateResponse> findByType(CertificateType type) {
        return certificateRepository.findByTypeAndIsActiveTrueOrderBySortOrderAsc(type)
                .stream().map(CertificateResponse::from).toList();
    }
}
