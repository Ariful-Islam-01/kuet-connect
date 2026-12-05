package com.kuet.kuet_connect.service.notification;

import com.kuet.kuet_connect.entity.Event;
import com.kuet.kuet_connect.entity.Job;
import com.kuet.kuet_connect.entity.Notification;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.ApplicationStatus;
import com.kuet.kuet_connect.entity.enums.NotificationType;
import com.kuet.kuet_connect.entity.enums.RegistrationStatus;
import com.kuet.kuet_connect.entity.enums.VerificationStatus;
import org.springframework.stereotype.Component;

/**
 * Factory pattern: constructs typed Notification entities for each platform domain event.
 */
@Component
public class NotificationFactory {

    public Notification createAlumniVerificationNotification(User recipient,
                                                             VerificationStatus status,
                                                             String rejectionReason) {
        Notification notification = new Notification();
        notification.setRecipient(recipient);
        notification.setReferenceUrl("/alumni/verify");

        if (status == VerificationStatus.APPROVED) {
            notification.setType(NotificationType.ALUMNI_VERIFICATION_APPROVED);
            notification.setTitle("Alumni Verification Approved");
            notification.setMessage("Congratulations! Your KUET Connect alumni profile has been verified. You can now post jobs, create events, and publish career articles.");
        } else {
            notification.setType(NotificationType.ALUMNI_VERIFICATION_REJECTED);
            notification.setTitle("Alumni Verification Rejected");
            String reasonText = (rejectionReason != null && !rejectionReason.isBlank())
                    ? rejectionReason
                    : "Please review your submitted academic details and try again.";
            notification.setMessage("Your alumni verification request was rejected. Reason: " + reasonText);
        }
        return notification;
    }

    public Notification createJobApplicationReceivedNotification(Job job, User applicant) {
        Notification notification = new Notification();
        notification.setRecipient(job.getPostedBy());
        notification.setType(NotificationType.JOB_APPLICATION_RECEIVED);
        notification.setTitle("New Application for " + job.getTitle());
        notification.setMessage(applicant.getFullName() + " (" + applicant.getDepartment() + ") has applied for your job posting '" + job.getTitle() + "' at " + job.getCompanyName() + ".");
        notification.setReferenceUrl("/jobs/" + job.getId() + "/applications");
        return notification;
    }

    public Notification createJobApplicationStatusNotification(Job job, User student, ApplicationStatus newStatus) {
        Notification notification = new Notification();
        notification.setRecipient(student);
        notification.setType(NotificationType.JOB_APPLICATION_STATUS_UPDATED);
        notification.setTitle("Application Status Updated: " + job.getTitle());
        notification.setMessage("Your application for '" + job.getTitle() + "' at " + job.getCompanyName() + " is now " + newStatus.name() + ".");
        notification.setReferenceUrl("/applications/my");
        return notification;
    }

    public Notification createEventRegistrationNotification(Event event, User attendee, RegistrationStatus status) {
        Notification notification = new Notification();
        notification.setRecipient(attendee);
        notification.setReferenceUrl("/events/" + event.getId());

        if (status == RegistrationStatus.REGISTERED) {
            notification.setType(NotificationType.EVENT_REGISTRATION_CONFIRMED);
            notification.setTitle("Event Registration Confirmed: " + event.getTitle());
            notification.setMessage("You are registered for '" + event.getTitle() + "' at " + event.getLocation() + ".");
        } else {
            notification.setType(NotificationType.EVENT_REGISTRATION_CANCELLED);
            notification.setTitle("Event Registration Cancelled: " + event.getTitle());
            notification.setMessage("Your registration for '" + event.getTitle() + "' has been cancelled.");
        }
        return notification;
    }
}
