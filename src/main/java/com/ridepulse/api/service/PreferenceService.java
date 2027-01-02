package com.ridepulse.api.service;

import com.ridepulse.api.dto.ApiDtos.CreateOptionRequest;
import com.ridepulse.api.dto.ApiDtos.PreferenceCatalogResponse;
import com.ridepulse.api.dto.ApiDtos.PreferenceOptionDto;
import com.ridepulse.api.pipeline.core.TransactionalWritePipeline;
import com.ridepulse.api.pipeline.preference.AddPreferenceOptionContext;
import com.ridepulse.api.repository.PreferenceRepository;
import com.ridepulse.api.security.AuthResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PreferenceService {

    public record CreateOptionOutcome(PreferenceOptionDto option, boolean created) {}

    private final AuthResolver authResolver;
    private final PreferenceRepository preferenceRepository;
    private final TransactionalWritePipeline writePipeline;

    public PreferenceService(
            AuthResolver authResolver,
            PreferenceRepository preferenceRepository,
            TransactionalWritePipeline writePipeline
    ) {
        this.authResolver = authResolver;
        this.preferenceRepository = preferenceRepository;
        this.writePipeline = writePipeline;
    }

    @Transactional(readOnly = true)
    public PreferenceCatalogResponse getCatalog() {
        return new PreferenceCatalogResponse(preferenceRepository.findActiveCatalog());
    }

    public CreateOptionOutcome addOption(
            String authHeader,
            String categoryCode,
            CreateOptionRequest request
    ) {
        Long callerRiderId = authResolver.requireRiderId(authHeader);
        AddPreferenceOptionContext initialContext = new AddPreferenceOptionContext(
                callerRiderId,
                categoryCode,
                request
        );
        return writePipeline.execute(initialContext);
    }
}
