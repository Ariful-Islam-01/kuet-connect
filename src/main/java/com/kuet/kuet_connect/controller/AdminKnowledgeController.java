package com.kuet.kuet_connect.controller;

import com.kuet.kuet_connect.dto.KnowledgePostResponseDto;
import com.kuet.kuet_connect.entity.enums.PostCategory;
import com.kuet.kuet_connect.entity.enums.PostStatus;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.service.KnowledgePostService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/knowledge")
@PreAuthorize("hasRole('ADMIN')")
public class AdminKnowledgeController {

    private final KnowledgePostService knowledgePostService;

    public AdminKnowledgeController(KnowledgePostService knowledgePostService) {
        this.knowledgePostService = knowledgePostService;
    }

    @GetMapping
    public String listAllPosts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) PostCategory category,
            @RequestParam(required = false) PostStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            Model model) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<KnowledgePostResponseDto> postPage = knowledgePostService.getAllPostsForAdmin(keyword, category, status, pageable);

        model.addAttribute("postPage", postPage);
        model.addAttribute("posts", postPage.getContent());
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("categories", PostCategory.values());
        model.addAttribute("statuses", PostStatus.values());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", postPage.getTotalPages());
        return "admin/knowledge";
    }

    @PostMapping("/{id}/publish")
    public String publishPost(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            knowledgePostService.publishPost(id);
            redirectAttributes.addFlashAttribute("successMessage", "Knowledge post published.");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/knowledge";
    }

    @PostMapping("/{id}/unpublish")
    public String unpublishPost(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            knowledgePostService.unpublishPost(id);
            redirectAttributes.addFlashAttribute("successMessage", "Knowledge post moved to draft.");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/knowledge";
    }

    @PostMapping("/{id}/delete")
    public String deletePost(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            knowledgePostService.deletePost(id);
            redirectAttributes.addFlashAttribute("successMessage", "Knowledge post deleted.");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/knowledge";
    }
}
