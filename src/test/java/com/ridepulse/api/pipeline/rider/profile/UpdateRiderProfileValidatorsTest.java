package com.ridepulse.api.pipeline.rider.profile;

import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.dto.ApiDtos.UpdateRiderRequest;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.ValidatorFactory;
import com.ridepulse.api.pipeline.rider.profile.validator.ProfileAvatarValidator;
import com.ridepulse.api.pipeline.rider.profile.validator.ProfileRiderExistsValidator;
import com.ridepulse.api.pipeline.rider.profile.validator.ProfileUsernameFormatValidator;
import com.ridepulse.api.pipeline.rider.profile.validator.ProfileUsernameUniqueValidator;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UpdateRiderProfileValidatorsTest {

    private final ValidatorFactory validatorFactory = new ValidatorFactory(List.<IValidator<?>>of(
            new ProfileUsernameUniqueValidator(),
            new ProfileAvatarValidator(),
            new ProfileUsernameFormatValidator(),
            new ProfileRiderExistsValidator()
    ));

    @Test
    void factoryOrdersProfileValidatorsAscending() {
        List<IValidator<UpdateRiderProfileContext>> ordered =
                validatorFactory.getValidators(OperationType.UPDATE_RIDER_PROFILE);

        assertEquals(4, ordered.size());
        assertEquals(10, ordered.get(0).order());
        assertEquals(20, ordered.get(1).order());
        assertEquals(30, ordered.get(2).order());
        assertEquals(40, ordered.get(3).order());
    }

    @Test
    void missingRiderFailsFirstBeforeFormatOrUniquenessChecks() {
        UpdateRiderProfileContext ctx = new UpdateRiderProfileContext(
                new UpdateRiderProfileCommand("Bearer test", new UpdateRiderRequest("bad!", null, null, null))
        );
        ctx.setUsernameUpdateRequested(true);
        ctx.setRequestedUsername("bad!");
        ctx.setUsernameTaken(true);

        assertThrows(NoSuchElementException.class, () -> validatorFactory.validate(ctx));
    }

    @Test
    void takenUsernameThrowsConflictWhenEarlierValidatorsPass() {
        UpdateRiderProfileContext ctx = new UpdateRiderProfileContext(
                new UpdateRiderProfileCommand("Bearer test", new UpdateRiderRequest("valid_handle", null, null, null))
        );
        ctx.setCurrentRider(Optional.of(new RiderSummaryDto(
                1L, "old_handle", "Old", null, null, true, "2027-01-01T00:00:00Z"
        )));
        ctx.setUsernameUpdateRequested(true);
        ctx.setRequestedUsername("valid_handle");
        ctx.setUsernameTaken(true);

        assertThrows(ResponseStatusException.class, () -> validatorFactory.validate(ctx));
    }
}
