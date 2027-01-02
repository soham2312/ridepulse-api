package com.ridepulse.api.service;

import com.ridepulse.api.dto.ApiDtos.CreateOptionRequest;
import com.ridepulse.api.dto.ApiDtos.PreferenceCatalogResponse;
import com.ridepulse.api.dto.ApiDtos.PreferenceOptionDto;
import com.ridepulse.api.pipeline.EndpointPipelineSpec;
import com.ridepulse.api.pipeline.OperationType;
import com.ridepulse.api.pipeline.PipelineExecutor;
import com.ridepulse.api.repository.PreferenceRepository;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class PreferenceService {

    public record CreateOptionOutcome(PreferenceOptionDto option, boolean created) {}

    private record PreparedOptionInput(
            String categoryCode,
            String optionCode,
            String trimmedName,
            String description
    ) {}

    private final PipelineExecutor pipelineExecutor;
    private final PreferenceRepository preferenceRepository;

    public PreferenceService(
            PipelineExecutor pipelineExecutor,
            PreferenceRepository preferenceRepository
    ) {
        this.pipelineExecutor = pipelineExecutor;
        this.preferenceRepository = preferenceRepository;
    }

    public PreferenceCatalogResponse getCatalog() {
        return pipelineExecutor.execute(
                EndpointPipelineSpec.of("preferences.getCatalog", OperationType.READ_ONLY)
                        .publicAccess()
                        .executeDb(ctx -> new PreferenceCatalogResponse(preferenceRepository.findActiveCatalog()))
                        .build()
        );
    }

    public CreateOptionOutcome addOption(
            String authHeader,
            String categoryCode,
            CreateOptionRequest request
    ) {
        return pipelineExecutor.execute(
                EndpointPipelineSpec.of("preferences.addOption", OperationType.WRITE_TRANSACTIONAL)
                        .requireAuth(authHeader)
                        .prepare(ctx -> {
                            if (request == null || request.name() == null || request.name().isBlank()) {
                                throw new IllegalArgumentException("Option name is required");
                            }
                            String code = RiderValidator.slugify(request.name());
                            if (code.isEmpty()) {
                                throw new IllegalArgumentException("Option name must contain letters or numbers");
                            }
                            return new PreparedOptionInput(
                                    categoryCode,
                                    code,
                                    request.name().trim(),
                                    request.description()
                            );
                        })
                        .executeDb(ctx -> {
                            PreparedOptionInput input = ctx.payload();
                            Long categoryId = preferenceRepository
                                    .findActiveCategoryIdByCode(input.categoryCode())
                                    .orElseThrow(() -> new NoSuchElementException(
                                            "Preference category not found: " + input.categoryCode()
                                    ));

                            Optional<PreferenceOptionDto> existing = preferenceRepository
                                    .findOptionByCategoryIdAndCode(categoryId, input.optionCode());
                            if (existing.isPresent()) {
                                return new CreateOptionOutcome(existing.get(), false);
                            }

                            Long newId = preferenceRepository.insertUserOption(
                                    categoryId,
                                    input.optionCode(),
                                    input.trimmedName(),
                                    input.description(),
                                    ctx.callerRiderId()
                            );
                            if (newId == null) {
                                throw new IllegalStateException("Failed to generate preference option ID");
                            }
                            return new CreateOptionOutcome(
                                    new PreferenceOptionDto(
                                            newId,
                                            input.optionCode(),
                                            input.trimmedName(),
                                            input.description(),
                                            "user",
                                            99
                                    ),
                                    true
                            );
                        })
                        .build()
        );
    }
}
