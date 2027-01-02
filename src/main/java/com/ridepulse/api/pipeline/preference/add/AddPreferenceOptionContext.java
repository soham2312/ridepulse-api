package com.ridepulse.api.pipeline.preference.add;

import com.ridepulse.api.dto.ApiDtos.CreateOptionRequest;
import com.ridepulse.api.dto.ApiDtos.PreferenceOptionDto;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.service.PreferenceService.CreateOptionOutcome;

import java.util.Optional;

public final class AddPreferenceOptionContext extends BasePipelineContext<CreateOptionOutcome> {

    private final String categoryCode;
    private final CreateOptionRequest request;

    private String trimmedName;
    private String slugifiedCode;
    private String description;

    private Optional<Long> categoryId = Optional.empty();
    private Optional<PreferenceOptionDto> existingOption = Optional.empty();

    public AddPreferenceOptionContext(AddPreferenceOptionCommand command) {
        super(OperationType.ADD_PREFERENCE_OPTION, command.authHeader());
        this.categoryCode = command.categoryCode();
        this.request = command.request();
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
