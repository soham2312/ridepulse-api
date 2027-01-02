package com.ridepulse.api.service;

import com.ridepulse.api.dto.ApiDtos.PreferenceCatalogResponse;
import com.ridepulse.api.dto.ApiDtos.PreferenceOptionDto;
import com.ridepulse.api.repository.PreferenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PreferenceService {

    public record CreateOptionOutcome(PreferenceOptionDto option, boolean created) {}

    private final PreferenceRepository preferenceRepository;

    public PreferenceService(PreferenceRepository preferenceRepository) {
        this.preferenceRepository = preferenceRepository;
    }

    @Transactional(readOnly = true)
    public PreferenceCatalogResponse getCatalog() {
        return new PreferenceCatalogResponse(preferenceRepository.findActiveCatalog());
    }
}
