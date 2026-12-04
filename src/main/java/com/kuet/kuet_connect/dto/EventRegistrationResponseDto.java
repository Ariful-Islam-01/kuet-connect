package com.kuet.kuet_connect.dto;

import com.kuet.kuet_connect.entity.Event;
import com.kuet.kuet_connect.entity.EventRegistration;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.EventStatus;
import com.kuet.kuet_connect.entity.enums.RegistrationStatus;

import java.time.LocalDateTime;

public class EventRegistrationResponseDto {

    private Long id;
    private Long eventId;
    private String eventTitle;
    private String eventLocation;
    private LocalDateTime eventDate;
    private EventStatus eventStatus;
    private Long userId;
    private String userName;
    private String userEmail;
    private String userDepartment;
    private String userStudentId;
    private RegistrationStatus status;
    private LocalDateTime registeredAt;
    private LocalDateTime updatedAt;

    public EventRegistrationResponseDto() {
    }

    public static EventRegistrationResponseDto fromEntity(EventRegistration registration) {
        EventRegistrationResponseDto dto = new EventRegistrationResponseDto();
        dto.setId(registration.getId());
        dto.setStatus(registration.getStatus());
        dto.setRegisteredAt(registration.getRegisteredAt());
        dto.setUpdatedAt(registration.getUpdatedAt());

        Event event = registration.getEvent();
        if (event != null) {
            dto.setEventId(event.getId());
            dto.setEventTitle(event.getTitle());
            dto.setEventLocation(event.getLocation());
            dto.setEventDate(event.getEventDate());
            dto.setEventStatus(event.getStatus());
        }

        User user = registration.getUser();
        if (user != null) {
            dto.setUserId(user.getId());
            dto.setUserName(user.getFullName());
            dto.setUserEmail(user.getEmail());
            dto.setUserDepartment(user.getDepartment());
            dto.setUserStudentId(user.getStudentId());
        }

        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
    }

    public String getEventTitle() {
        return eventTitle;
    }

    public void setEventTitle(String eventTitle) {
        this.eventTitle = eventTitle;
    }

    public String getEventLocation() {
        return eventLocation;
    }

    public void setEventLocation(String eventLocation) {
        this.eventLocation = eventLocation;
    }

    public LocalDateTime getEventDate() {
        return eventDate;
    }

    public void setEventDate(LocalDateTime eventDate) {
        this.eventDate = eventDate;
    }

    public EventStatus getEventStatus() {
        return eventStatus;
    }

    public void setEventStatus(EventStatus eventStatus) {
        this.eventStatus = eventStatus;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    public String getUserDepartment() {
        return userDepartment;
    }

    public void setUserDepartment(String userDepartment) {
        this.userDepartment = userDepartment;
    }

    public String getUserStudentId() {
        return userStudentId;
    }

    public void setUserStudentId(String userStudentId) {
        this.userStudentId = userStudentId;
    }

    public RegistrationStatus getStatus() {
        return status;
    }

    public void setStatus(RegistrationStatus status) {
        this.status = status;
    }

    public LocalDateTime getRegisteredAt() {
        return registeredAt;
    }

    public void setRegisteredAt(LocalDateTime registeredAt) {
        this.registeredAt = registeredAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
