package com.kuet.kuet_connect.event;

import com.kuet.kuet_connect.entity.Job;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.ApplicationStatus;

public record JobApplicationStatusChangedEvent(
        Job job,
        User student,
        ApplicationStatus newStatus
) {
}
