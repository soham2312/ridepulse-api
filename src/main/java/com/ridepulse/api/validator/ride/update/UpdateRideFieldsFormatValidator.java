package com.ridepulse.api.validator.ride.update;

import com.ridepulse.api.dto.ApiDtos.UpdateRideRequest;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.update.UpdateRideContext;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class UpdateRideFieldsFormatValidator implements IValidator<UpdateRideContext> {

    private static final Set<String> ALLOWED_STATUSES = Set.of(
            "planned", "active", "completed", "cancelled"
    );
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9+()\\-\\s]{7,24}$");

    @Override
    public OperationType operationType() {
        return OperationType.UPDATE_RIDE;
    }

    @Override
    public int order() {
        return 40;
    }

    @Override
    public void validate(UpdateRideContext ctx) {
        UpdateRideRequest req = ctx.request();
        if (req.title() != null && req.title().trim().isEmpty()) {
            throw new IllegalArgumentException("Ride title cannot be empty");
        }
        if (req.routeSummary() != null && req.routeSummary().trim().isEmpty()) {
            throw new IllegalArgumentException("Route summary cannot be empty");
        }
        if (req.status() != null) {
            String st = req.status().trim().toLowerCase(Locale.ROOT);
            if (!ALLOWED_STATUSES.contains(st)) {
                throw new IllegalArgumentException(
                        "status must be one of: planned, active, completed, cancelled"
                );
            }
        }
        if (req.hostPhone() != null && !req.hostPhone().trim().isEmpty()) {
            if (!PHONE_PATTERN.matcher(req.hostPhone().trim()).matches()) {
                throw new IllegalArgumentException("hostPhone must be a valid phone number (7-24 digits)");
            }
        }
    }
}
