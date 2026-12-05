package com.kuet.kuet_connect.event;

import com.kuet.kuet_connect.entity.Event;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.RegistrationStatus;

public record EventRegistrationEvent(
        Event event,
        User attendee,
        RegistrationStatus registrationStatus
) {
}
