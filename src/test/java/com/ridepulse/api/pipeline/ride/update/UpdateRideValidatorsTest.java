package com.ridepulse.api.pipeline.ride.update;

import com.ridepulse.api.dto.ApiDtos.UpdateRideRequest;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.ValidatorFactory;
import com.ridepulse.api.repository.RideRepository.ExistingRideRow;
import com.ridepulse.api.validator.ride.update.UpdateRideBoundsValidator;
import com.ridepulse.api.validator.ride.update.UpdateRideExistsValidator;
import com.ridepulse.api.validator.ride.update.UpdateRideFieldsFormatValidator;
import com.ridepulse.api.validator.ride.update.UpdateRideHostOnlyValidator;
import com.ridepulse.api.validator.ride.update.UpdateRideOptionsValidator;
import com.ridepulse.api.validator.ride.update.UpdateRideRequestPresentValidator;
import com.ridepulse.api.validator.ride.update.UpdateRideStartTimeValidator;
import com.ridepulse.api.validator.ride.update.UpdateRideStatusEditableValidator;
import com.ridepulse.api.validator.ride.update.UpdateRideStopsValidator;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UpdateRideValidatorsTest {

    private final ValidatorFactory validatorFactory = new ValidatorFactory(List.<IValidator<?>>of(
            new UpdateRideOptionsValidator(),
            new UpdateRideBoundsValidator(),
            new UpdateRideHostOnlyValidator(),
            new UpdateRideExistsValidator(),
            new UpdateRideStopsValidator(),
            new UpdateRideStartTimeValidator(),
            new UpdateRideFieldsFormatValidator(),
            new UpdateRideStatusEditableValidator(),
            new UpdateRideRequestPresentValidator()
    ));

    @Test
    void factoryOrdersUpdateRideValidatorsAscending() {
        List<IValidator<UpdateRideContext>> ordered =
                validatorFactory.getValidators(OperationType.UPDATE_RIDE);

        assertEquals(9, ordered.size());
        assertEquals(List.of(5, 10, 20, 30, 40, 50, 60, 70, 80),
                ordered.stream().map(IValidator::order).toList());
    }

    @Test
    void missingRideThrows404BeforeHostOrFormatChecks() {
        UpdateRideContext ctx = new UpdateRideContext(
                new UpdateRideCommand(
                        "Bearer test",
                        99L,
                        new UpdateRideRequest("", null, "", null, -5, "bad-iso", null, null, null, null, 1, "bad", "bad", null, null, null)
                )
        );
        ctx.setCallerRiderId(7L);

        assertThrows(NoSuchElementException.class, () -> validatorFactory.validate(ctx));
    }

    @Test
    void nonHostCallerThrows403BeforeCapacityCheck() {
        UpdateRideContext ctx = new UpdateRideContext(
                new UpdateRideCommand(
                        "Bearer test",
                        5L,
                        new UpdateRideRequest(null, null, null, null, null, null, null, null, null, null, 1, null, null, "Note", null, null)
                )
        );
        ctx.setCallerRiderId(77L);
        ctx.setExistingRide(Optional.of(new ExistingRideRow(
                5L, 10L, "host_user", "Host", null,
                "Coorg Loop", null, "BLR -> Coorg", "touring", 500, 15, 6,
                "planned", Instant.parse("2027-05-01T00:00:00Z"),
                12.97, 77.59, 12.42, 75.73, null
        )));

        assertThrows(ResponseStatusException.class, () -> validatorFactory.validate(ctx));
    }
}
