package com.kuet.kuet_connect.event;

import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.VerificationStatus;

public record AlumniVerificationStatusChangedEvent(
        User alumniUser,
        VerificationStatus status,
        String rejectionReason
) {
}
