package com.kuet.kuet_connect.dto;

import com.kuet.kuet_connect.entity.Event;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.EventStatus;
import com.kuet.kuet_connect.entity.enums.EventType;

import java.time.LocalDateTime;

public class EventResponseDto {

    private Long id;
    private String title;
    private String description;
    private EventType eventType;
    private String eventTypeDisplay;
    private String location;
    private LocalDateTime eventDate;
    private LocalDateTime registrationDeadline;
    private Integer maxCapacity;
    private long registeredCount;
    private long availableSeats;
    private boolean full;
    private boolean registrationClosed;
    private EventStatus status;
    private Long createdById;
    private String createdByName;
    private String createdByDepartment;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public EventResponseDto() {
    }

    public static EventResponseDto fromEntity(Event event, long registeredCount) {
        EventResponseDto dto = new EventResponseDto();
        dto.setId(event.getId());
        dto.setTitle(event.getTitle());
        dto.setDescription(event.getDescription());
        dto.setEventType(event.getEventType());
        dto.setEventTypeDisplay(event.getEventType() != null ? event.getEventType().getDisplayName() : null);
        dto.setLocation(event.getLocation());
        dto.setEventDate(event.getEventDate());
        dto.setRegistrationDeadline(event.getRegistrationDeadline());
        dto.setMaxCapacity(event.getMaxCapacity());
        dto.setRegisteredCount(registeredCount);

        int cap = event.getMaxCapacity() != null ? event.getMaxCapacity() : 0;
        long available = Math.max(0, cap - registeredCount);
        dto.setAvailableSeats(available);
        dto.setFull(registeredCount >= cap);

        LocalDateTime now = LocalDateTime.now();
        boolean closed = event.getStatus() != EventStatus.UPCOMING
                || (event.getRegistrationDeadline() != null && now.isAfter(event.getRegistrationDeadline()))
                || (event.getEventDate() != null && now.isAfter(event.getEventDate()));
        dto.setRegistrationClosed(closed);
        dto.setStatus(event.getStatus());

        User creator = event.getCreatedBy();
        if (creator != null) {
            dto.setCreatedById(creator.getId());
            dto.setCreatedByName(creator.getFullName());
            dto.setCreatedByDepartment(creator.getDepartment());
        }

        dto.setCreatedAt(event.getCreatedAt());
        dto.setUpdatedAt(event.getUpdatedAt());
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public EventType getEventType() {
        return eventType;
    }

    public void setEventType(EventType eventType) {
        this.eventType = eventType;
    }

    public String getEventTypeDisplay() {
        return eventTypeDisplay;
    }

    public void setEventTypeDisplay(String eventTypeDisplay) {
        this.eventTypeDisplay = eventTypeDisplay;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public LocalDateTime getEventDate() {
        return eventDate;
    }

    public void setEventDate(LocalDateTime eventDate) {
        this.eventDate = eventDate;
    }

    public LocalDateTime getRegistrationDeadline() {
        return registrationDeadline;
    }

    public void setRegistrationDeadline(LocalDateTime registrationDeadline) {
        this.registrationDeadline = registrationDeadline;
    }

    public Integer getMaxCapacity() {
        return maxCapacity;
    }

    public void setMaxCapacity(Integer maxCapacity) {
        this.maxCapacity = maxCapacity;
    }

    public long getRegisteredCount() {
        return registeredCount;
    }

    public void setRegisteredCount(long registeredCount) {
        this.registeredCount = registeredCount;
    }

    public long getAvailableSeats() {
        return availableSeats;
    }

    public void setAvailableSeats(long availableSeats) {
        this.availableSeats = availableSeats;
    }

    public boolean isFull() {
        return full;
    }

    public void setFull(boolean full) {
        this.full = full;
    }

    public boolean isRegistrationClosed() {
        return registrationClosed;
    }

    public void setRegistrationClosed(boolean registrationClosed) {
        this.registrationClosed = registrationClosed;
    }

    public EventStatus getStatus() {
        return status;
    }

    public void setStatus(EventStatus status) {
        this.status = status;
    }

    public Long getCreatedById() {
        return createdById;
    }

    public void setCreatedById(Long createdById) {
        this.createdById = createdById;
    }

    public String getCreatedByName() {
        return createdByName;
    }

    public void setCreatedByName(String createdByName) {
        this.createdByName = createdByName;
    }

    public String getCreatedByDepartment() {
        return createdByDepartment;
    }

    public void setCreatedByDepartment(String createdByDepartment) {
        this.createdByDepartment = createdByDepartment;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
