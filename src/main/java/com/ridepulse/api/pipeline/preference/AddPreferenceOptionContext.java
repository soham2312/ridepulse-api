package com.ridepulse.api.pipeline.preference;

import com.ridepulse.api.dto.ApiDtos.CreateOptionRequest;
import com.ridepulse.api.dto.ApiDtos.PreferenceOptionDto;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.service.PreferenceService.CreateOptionOutcome;

import java.util.Optional;

public final class AddPreferenceOptionContext extends BasePipelineContext<CreateOptionOutcome> {

    private final String categoryCode;
    private final CreateOptionRequest request;

    // Populated in BUILD_CONTEXT (100)
    private String trimmedName;
    private String slugifiedCode;
    private String description;

    // Populated in FETCH_DATA (200)
    private Optional<Long> categoryId = Optional.empty();
    private Optional<PreferenceOptionDto> existingOption = Optional.empty();

    public AddPreferenceOptionContext(
            Long callerRiderId,
            String categoryCode,
            CreateOptionRequest request
    ) {
        super(OperationType.ADD_PREFERENCE_OPTION, callerRiderId);
        this.categoryCode = categoryCode;
        this.request = request;
    }

    public String categoryCode() { return categoryCode; }
    public CreateOptionRequest request() { return request; }

    public String trimmedName() { return trimmedName; }
    public void setTrimmedName(String trimmedName) { this.trimmedName = trimmedName; }

    public String slugifiedCode() { return slugifiedCode; }
    public void setSlugifiedCode(String slugifiedCode) { this.slugifiedCode = slugifiedCode; }

    public String description() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Optional<Long> categoryId() { return categoryId; }
    public void setCategoryId(Optional<Long> categoryId) { this.categoryId = categoryId; }

    public Optional<PreferenceOptionDto> existingOption() { return existingOption; }
    public void setExistingOption(Optional<PreferenceOptionDto> existingOption) { this.existingOption = existingOption; }
}
