package com.kuet.kuet_connect.controller;

import com.kuet.kuet_connect.dto.EventRegistrationResponseDto;
import com.kuet.kuet_connect.dto.EventRequestDto;
import com.kuet.kuet_connect.dto.EventResponseDto;
import com.kuet.kuet_connect.entity.enums.EventStatus;
import com.kuet.kuet_connect.entity.enums.EventType;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.EventRegistrationService;
import com.kuet.kuet_connect.service.EventService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/events")
public class EventController {

    private final EventService eventService;
    private final EventRegistrationService registrationService;
    private final SecurityUtils securityUtils;

    public EventController(EventService eventService,
                           EventRegistrationService registrationService,
                           SecurityUtils securityUtils) {
        this.eventService = eventService;
        this.registrationService = registrationService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public String listEvents(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) EventType eventType,
            @RequestParam(required = false) EventStatus status,
            @RequestParam(required = false, defaultValue = "true") Boolean upcomingOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "9") int size,
            Model model) {

        boolean effectiveUpcoming = status != null ? false : Boolean.TRUE.equals(upcomingOnly);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "eventDate"));
        Page<EventResponseDto> eventPage = eventService.searchEvents(keyword, eventType, status, effectiveUpcoming, pageable);

        boolean canCreateEvent = securityUtils.hasRole("ADMIN") ||
                (securityUtils.hasRole("ALUMNI") && securityUtils.isCurrentAlumniVerified());

        model.addAttribute("eventPage", eventPage);
        model.addAttribute("events", eventPage.getContent());
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedType", eventType);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("upcomingOnly", effectiveUpcoming);
        model.addAttribute("eventTypes", EventType.values());
        model.addAttribute("statuses", EventStatus.values());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", eventPage.getTotalPages());
        model.addAttribute("totalElements", eventPage.getTotalElements());
        model.addAttribute("canCreateEvent", canCreateEvent);
        return "events/list";
    }

    @GetMapping("/{id}")
    public String viewEvent(@PathVariable Long id, Model model) {
        EventResponseDto event = eventService.getEventById(id);
        Long currentUserId = securityUtils.getCurrentUserId().orElse(null);
        boolean canManage = securityUtils.hasRole("ADMIN") ||
                (currentUserId != null && currentUserId.equals(event.getCreatedById()));

        model.addAttribute("event", event);
        model.addAttribute("canManage", canManage);
        model.addAttribute("isRegistered", registrationService.isUserRegistered(id));
        return "events/detail";
    }

    @GetMapping("/new")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('ALUMNI') and @securityUtils.isCurrentAlumniVerified())")
    public String showCreateForm(Model model) {
        model.addAttribute("eventDto", new EventRequestDto());
        model.addAttribute("eventTypes", EventType.values());
        model.addAttribute("isEdit", false);
        return "events/form";
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or (hasRole('ALUMNI') and @securityUtils.isCurrentAlumniVerified())")
    public String createEvent(@Valid @ModelAttribute("eventDto") EventRequestDto eventDto,
                              BindingResult result,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("eventTypes", EventType.values());
            model.addAttribute("isEdit", false);
            return "events/form";
        }
        try {
            EventResponseDto created = eventService.createEvent(eventDto);
            redirectAttributes.addFlashAttribute("successMessage", "Event created successfully!");
            return "redirect:/events/" + created.getId();
        } catch (BadRequestException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("eventTypes", EventType.values());
            model.addAttribute("isEdit", false);
            return "events/form";
        }
    }

    @GetMapping("/{id}/edit")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public String showEditForm(@PathVariable Long id, Model model) {
        EventRequestDto eventDto = eventService.getEventForEdit(id);
        model.addAttribute("eventDto", eventDto);
        model.addAttribute("eventId", id);
        model.addAttribute("eventTypes", EventType.values());
        model.addAttribute("isEdit", true);
        return "events/form";
    }

    @PostMapping("/{id}/edit")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public String updateEvent(@PathVariable Long id,
                              @Valid @ModelAttribute("eventDto") EventRequestDto eventDto,
                              BindingResult result,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("eventId", id);
            model.addAttribute("eventTypes", EventType.values());
            model.addAttribute("isEdit", true);
            return "events/form";
        }
        try {
            eventService.updateEvent(id, eventDto);
            redirectAttributes.addFlashAttribute("successMessage", "Event updated successfully!");
            return "redirect:/events/" + id;
        } catch (BadRequestException ex) {
            model.addAttribute("eventId", id);
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("eventTypes", EventType.values());
            model.addAttribute("isEdit", true);
            return "events/form";
        }
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public String cancelEvent(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        eventService.cancelEvent(id);
        redirectAttributes.addFlashAttribute("successMessage", "Event has been cancelled.");
        return "redirect:/events/" + id;
    }

    @PostMapping("/{id}/delete")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public String deleteEvent(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            eventService.deleteEvent(id);
            redirectAttributes.addFlashAttribute("successMessage", "Event deleted successfully.");
            return "redirect:/events";
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/events/" + id;
        }
    }

    @GetMapping("/my-events")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public String myCreatedEvents(@RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "10") int size,
                                  Model model) {
        Pageable pageable = PageRequest.of(page, size);
        Page<EventResponseDto> eventPage = eventService.getMyCreatedEvents(pageable);

        model.addAttribute("eventPage", eventPage);
        model.addAttribute("events", eventPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", eventPage.getTotalPages());
        return "events/my-events";
    }

    @PostMapping("/{id}/register")
    @PreAuthorize("isAuthenticated()")
    public String registerForEvent(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            registrationService.registerForEvent(id);
            redirectAttributes.addFlashAttribute("successMessage", "You have successfully registered for this event!");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/events/" + id;
    }

    @PostMapping("/{id}/cancel-registration")
    @PreAuthorize("isAuthenticated()")
    public String cancelRegistration(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            registrationService.cancelRegistration(id);
            redirectAttributes.addFlashAttribute("successMessage", "Your event registration has been cancelled.");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/events/" + id;
    }

    @GetMapping("/my-registrations")
    @PreAuthorize("isAuthenticated()")
    public String myRegistrations(@RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "10") int size,
                                  Model model) {
        Pageable pageable = PageRequest.of(page, size);
        Page<EventRegistrationResponseDto> registrationPage = registrationService.getMyRegistrations(pageable);

        model.addAttribute("registrationPage", registrationPage);
        model.addAttribute("registrations", registrationPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", registrationPage.getTotalPages());
        return "events/my-registrations";
    }

    @GetMapping("/{id}/registrations")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public String viewEventRegistrations(@PathVariable Long id,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "15") int size,
                                         Model model) {
        EventResponseDto event = eventService.getEventById(id);
        Pageable pageable = PageRequest.of(page, size);
        Page<EventRegistrationResponseDto> registrationPage = registrationService.getEventRegistrations(id, pageable);

        model.addAttribute("event", event);
        model.addAttribute("registrationPage", registrationPage);
        model.addAttribute("registrations", registrationPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", registrationPage.getTotalPages());
        return "events/registrations";
    }
}
