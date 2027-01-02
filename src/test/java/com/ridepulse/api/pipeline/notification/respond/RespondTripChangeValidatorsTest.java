package com.ridepulse.api.pipeline.notification.respond;

import com.ridepulse.api.dto.ApiDtos.RespondNotificationRequest;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.ValidatorFactory;
import com.ridepulse.api.repository.NotificationRepository.NotificationLookupRow;
import com.ridepulse.api.validator.notification.respond.RespondNotificationActionValidator;
import com.ridepulse.api.validator.notification.respond.RespondNotificationCallbackPayloadValidator;
import com.ridepulse.api.validator.notification.respond.RespondNotificationExistsValidator;
import com.ridepulse.api.validator.notification.respond.RespondNotificationOwnerValidator;
import com.ridepulse.api.validator.notification.respond.RespondNotificationTypeValidator;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RespondTripChangeValidatorsTest {

    private final ValidatorFactory validatorFactory = new ValidatorFactory(List.<IValidator<?>>of(
            new RespondNotificationCallbackPayloadValidator(),
            new RespondNotificationTypeValidator(),
            new RespondNotificationOwnerValidator(),
            new RespondNotificationActionValidator(),
            new RespondNotificationExistsValidator()
    ));

    @Test
    void factoryOrdersRespondValidatorsAscending() {
        List<IValidator<RespondTripChangeContext>> ordered =
                validatorFactory.getValidators(OperationType.RESPOND_TRIP_CHANGE);

        assertEquals(5, ordered.size());
        assertEquals(List.of(10, 20, 30, 40, 50),
                ordered.stream().map(IValidator::order).toList());
    }

    @Test
    void wrongOwnerThrows403BeforeActionCheck() {
        RespondTripChangeContext ctx = new RespondTripChangeContext(
                new RespondTripChangeCommand(
                        "Bearer test",
                        101L,
                        new RespondNotificationRequest("INVALID_ACTION", null, null)
                )
        );
        ctx.setCallerRiderId(50L);
        ctx.setNormalizedAction("INVALID_ACTION");
        ctx.setCallerRider(Optional.of(new RiderSummaryDto(
                50L, "rider50", "Rider", null, null, true, "2027-01-01T00:00:00Z"
        )));
        ctx.setTargetNotification(Optional.of(new NotificationLookupRow(
                101L, 99L, 5L, "Coorg Loop", 1L, 12L, "TRIP_UPDATED", "PENDING"
        )));

        assertThrows(ResponseStatusException.class, () -> validatorFactory.validate(ctx));
    }
}
