package com.kuet.kuet_connect.controller;

import com.kuet.kuet_connect.dto.AnnouncementRequestDto;
import com.kuet.kuet_connect.dto.AnnouncementResponseDto;
import com.kuet.kuet_connect.entity.enums.PostStatus;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.service.AnnouncementService;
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
@RequestMapping("/admin/announcements")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAnnouncementController {

    private final AnnouncementService announcementService;

    public AdminAnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @GetMapping
    public String listAll(@RequestParam(required = false) PostStatus status,
                          @RequestParam(defaultValue = "0") int page,
                          @RequestParam(defaultValue = "12") int size,
                          Model model) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<AnnouncementResponseDto> announcementPage = announcementService.getAllAnnouncements(status, pageable);

        model.addAttribute("announcementPage", announcementPage);
        model.addAttribute("announcements", announcementPage.getContent());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("statuses", PostStatus.values());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", announcementPage.getTotalPages());
        return "admin/announcements";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("announcementDto", new AnnouncementRequestDto());
        model.addAttribute("statuses", PostStatus.values());
        model.addAttribute("isEdit", false);
        return "admin/announcement-form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("announcementDto") AnnouncementRequestDto dto,
                         BindingResult result,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("statuses", PostStatus.values());
            model.addAttribute("isEdit", false);
            return "admin/announcement-form";
        }
        try {
            announcementService.createAnnouncement(dto);
            redirectAttributes.addFlashAttribute("successMessage", "Announcement created successfully.");
            return "redirect:/admin/announcements";
        } catch (BadRequestException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("statuses", PostStatus.values());
            model.addAttribute("isEdit", false);
            return "admin/announcement-form";
        }
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable Long id, Model model) {
        model.addAttribute("announcementDto", announcementService.getAnnouncementForEdit(id));
        model.addAttribute("announcementId", id);
        model.addAttribute("statuses", PostStatus.values());
        model.addAttribute("isEdit", true);
        return "admin/announcement-form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("announcementDto") AnnouncementRequestDto dto,
                         BindingResult result,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("announcementId", id);
            model.addAttribute("statuses", PostStatus.values());
            model.addAttribute("isEdit", true);
            return "admin/announcement-form";
        }
        try {
            announcementService.updateAnnouncement(id, dto);
            redirectAttributes.addFlashAttribute("successMessage", "Announcement updated successfully.");
            return "redirect:/admin/announcements";
        } catch (BadRequestException ex) {
            model.addAttribute("announcementId", id);
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("statuses", PostStatus.values());
            model.addAttribute("isEdit", true);
            return "admin/announcement-form";
        }
    }

    @PostMapping("/{id}/publish")
    public String publish(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        announcementService.publishAnnouncement(id);
        redirectAttributes.addFlashAttribute("successMessage", "Announcement published.");
        return "redirect:/admin/announcements";
    }

    @PostMapping("/{id}/unpublish")
    public String unpublish(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        announcementService.unpublishAnnouncement(id);
        redirectAttributes.addFlashAttribute("successMessage", "Announcement moved to draft.");
        return "redirect:/admin/announcements";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        announcementService.deleteAnnouncement(id);
        redirectAttributes.addFlashAttribute("successMessage", "Announcement deleted.");
        return "redirect:/admin/announcements";
    }
}
