package com.kuet.kuet_connect.controller;

import com.kuet.kuet_connect.dto.KnowledgePostRequestDto;
import com.kuet.kuet_connect.dto.KnowledgePostResponseDto;
import com.kuet.kuet_connect.entity.enums.PostCategory;
import com.kuet.kuet_connect.entity.enums.PostStatus;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.KnowledgePostService;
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
@RequestMapping("/knowledge")
public class KnowledgePostController {

    private final KnowledgePostService postService;
    private final SecurityUtils securityUtils;

    public KnowledgePostController(KnowledgePostService postService, SecurityUtils securityUtils) {
        this.postService = postService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public String listPosts(@RequestParam(required = false) String keyword,
                            @RequestParam(required = false) PostCategory category,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "9") int size,
                            Model model) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "publishedAt").and(Sort.by(Sort.Direction.DESC, "createdAt")));
        Page<KnowledgePostResponseDto> postPage = postService.searchPublishedPosts(keyword, category, pageable);

        boolean canAuthorPost = securityUtils.hasRole("ADMIN") ||
                (securityUtils.hasRole("ALUMNI") && securityUtils.isCurrentAlumniVerified());

        model.addAttribute("postPage", postPage);
        model.addAttribute("posts", postPage.getContent());
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("categories", PostCategory.values());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", postPage.getTotalPages());
        model.addAttribute("canAuthorPost", canAuthorPost);
        return "knowledge/list";
    }

    @GetMapping("/{id}")
    public String viewPost(@PathVariable Long id, Model model) {
        KnowledgePostResponseDto post = postService.getPostById(id);
        Long currentUserId = securityUtils.getCurrentUserId().orElse(null);
        boolean canManage = securityUtils.hasRole("ADMIN") ||
                (currentUserId != null && currentUserId.equals(post.getAuthorId()));

        model.addAttribute("post", post);
        model.addAttribute("canManage", canManage);
        return "knowledge/detail";
    }

    @GetMapping("/new")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('ALUMNI') and @securityUtils.isCurrentAlumniVerified())")
    public String showCreateForm(Model model) {
        model.addAttribute("postDto", new KnowledgePostRequestDto());
        model.addAttribute("categories", PostCategory.values());
        model.addAttribute("statuses", PostStatus.values());
        model.addAttribute("isEdit", false);
        return "knowledge/form";
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or (hasRole('ALUMNI') and @securityUtils.isCurrentAlumniVerified())")
    public String createPost(@Valid @ModelAttribute("postDto") KnowledgePostRequestDto postDto,
                             BindingResult result,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("categories", PostCategory.values());
            model.addAttribute("statuses", PostStatus.values());
            model.addAttribute("isEdit", false);
            return "knowledge/form";
        }
        try {
            KnowledgePostResponseDto created = postService.createPost(postDto);
            redirectAttributes.addFlashAttribute("successMessage",
                    created.getStatus() == PostStatus.PUBLISHED ? "Knowledge post published!" : "Knowledge post saved as draft.");
            return "redirect:/knowledge/" + created.getId();
        } catch (BadRequestException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("categories", PostCategory.values());
            model.addAttribute("statuses", PostStatus.values());
            model.addAttribute("isEdit", false);
            return "knowledge/form";
        }
    }

    @GetMapping("/{id}/edit")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public String showEditForm(@PathVariable Long id, Model model) {
        model.addAttribute("postDto", postService.getPostForEdit(id));
        model.addAttribute("postId", id);
        model.addAttribute("categories", PostCategory.values());
        model.addAttribute("statuses", PostStatus.values());
        model.addAttribute("isEdit", true);
        return "knowledge/form";
    }

    @PostMapping("/{id}/edit")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public String updatePost(@PathVariable Long id,
                             @Valid @ModelAttribute("postDto") KnowledgePostRequestDto postDto,
                             BindingResult result,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("postId", id);
            model.addAttribute("categories", PostCategory.values());
            model.addAttribute("statuses", PostStatus.values());
            model.addAttribute("isEdit", true);
            return "knowledge/form";
        }
        try {
            postService.updatePost(id, postDto);
            redirectAttributes.addFlashAttribute("successMessage", "Knowledge post updated.");
            return "redirect:/knowledge/" + id;
        } catch (BadRequestException ex) {
            model.addAttribute("postId", id);
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("categories", PostCategory.values());
            model.addAttribute("statuses", PostStatus.values());
            model.addAttribute("isEdit", true);
            return "knowledge/form";
        }
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public String publishPost(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        postService.publishPost(id);
        redirectAttributes.addFlashAttribute("successMessage", "Knowledge post published!");
        return "redirect:/knowledge/" + id;
    }

    @PostMapping("/{id}/unpublish")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public String unpublishPost(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        postService.unpublishPost(id);
        redirectAttributes.addFlashAttribute("successMessage", "Knowledge post moved to draft.");
        return "redirect:/knowledge/" + id;
    }

    @PostMapping("/{id}/delete")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public String deletePost(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        postService.deletePost(id);
        redirectAttributes.addFlashAttribute("successMessage", "Knowledge post deleted.");
        return "redirect:/knowledge/my-posts";
    }

    @GetMapping("/my-posts")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public String myPosts(@RequestParam(defaultValue = "0") int page,
                          @RequestParam(defaultValue = "10") int size,
                          Model model) {
        Pageable pageable = PageRequest.of(page, size);
        Page<KnowledgePostResponseDto> postPage = postService.getMyPosts(pageable);

        model.addAttribute("postPage", postPage);
        model.addAttribute("posts", postPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", postPage.getTotalPages());
        return "knowledge/my-posts";
    }
}
