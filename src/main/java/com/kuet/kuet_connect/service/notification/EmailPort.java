package com.kuet.kuet_connect.service.notification;

/**
 * Target interface for the Adapter pattern abstracting email delivery.
 */
public interface EmailPort {

    void sendEmail(String to, String subject, String body);
}
