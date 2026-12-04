package com.kuet.kuet_connect.controller;

import com.kuet.kuet_connect.dto.AnnouncementResponseDto;
import com.kuet.kuet_connect.service.AnnouncementService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/announcements")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @GetMapping
    public String listAnnouncements(@RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "10") int size,
                                    Model model) {
        Pageable pageable = PageRequest.of(page, size);
        Page<AnnouncementResponseDto> announcementPage = announcementService.getPublishedAnnouncements(pageable);

        model.addAttribute("announcementPage", announcementPage);
        model.addAttribute("announcements", announcementPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", announcementPage.getTotalPages());
        return "announcements/list";
    }

    @GetMapping("/{id}")
    public String viewAnnouncement(@PathVariable Long id, Model model) {
        model.addAttribute("announcement", announcementService.getAnnouncementById(id));
        return "announcements/detail";
    }
}
