package com.kuet.kuet_connect.event;

import com.kuet.kuet_connect.entity.Job;
import com.kuet.kuet_connect.entity.User;

public record JobApplicationSubmittedEvent(
        Job job,
        User applicant
) {
}
