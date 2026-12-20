package com.ayurcare.controller;

import com.ayurcare.entity.Consultation;
import com.ayurcare.entity.User;
import com.ayurcare.repository.ConsultationRepository;
import com.ayurcare.repository.UserRepository;
import com.ayurcare.service.FileStorageService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final Set<String> VALID_STATUSES = Set.of("PENDING", "CONTACTED", "COMPLETED");

    private final UserRepository users;
    private final ConsultationRepository consultations;
    private final FileStorageService storage;

    public AdminController(UserRepository users,
                           ConsultationRepository consultations,
                           FileStorageService storage) {
        this.users = users;
        this.consultations = consultations;
        this.storage = storage;
    }

    @GetMapping
    public String dashboard(@RequestParam(defaultValue = "consultations") String view,
                            @RequestParam(required = false) String q,
                            @RequestParam(defaultValue = "ALL") String status,
                            Authentication authentication,
                            Model model) {

        String query = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        String selectedStatus = status == null ? "ALL" : status.trim().toUpperCase(Locale.ROOT);
        String activeView = "users".equalsIgnoreCase(view) ? "users" : "consultations";

        List<Consultation> allConsultations = consultations.findAllWithUserOrderBySubmittedAtDesc();
        List<User> allUsers = users.findAll().stream()
                .sorted(Comparator.comparing(User::getId).reversed())
                .toList();

        // Count consultations per user without issuing extra queries (skip guests)
        Map<Long, Long> userConsultCounts = new HashMap<>();
        long pendingCount = 0;
        long contactedCount = 0;
        long completedCount = 0;

        for (Consultation c : allConsultations) {
            if (c.getUser() != null) {
                userConsultCounts.merge(c.getUser().getId(), 1L, Long::sum);
            }
            String st = c.getStatus() == null ? "PENDING" : c.getStatus().toUpperCase(Locale.ROOT);
            switch (st) {
                case "COMPLETED" -> completedCount++;
                case "CONTACTED" -> contactedCount++;
                default -> pendingCount++;
            }
        }

        List<Consultation> filteredConsultations = allConsultations.stream()
                .filter(c -> {
                    String st = c.getStatus() == null ? "PENDING" : c.getStatus().toUpperCase(Locale.ROOT);
                    if (!"ALL".equals(selectedStatus) && !st.equals(selectedStatus)) {
                        return false;
                    }
                    if (query.isEmpty()) {
                        return true;
                    }
                    return contains(c.getPatientName(), query)
                            || contains(c.getPatientPhone(), query)
                            || contains(c.getConcern(), query)
                            || (c.getUser() != null && contains(c.getUser().getEmail(), query));
                })
                .toList();

        List<User> filteredUsers = allUsers.stream()
                .filter(u -> query.isEmpty()
                        || contains(u.getFullName(), query)
                        || contains(u.getEmail(), query)
                        || contains(u.getPhone(), query))
                .toList();

        String adminName = users.findByEmail(authentication.getName())
                .map(User::getFullName)
                .orElse(authentication.getName());

        model.addAttribute("loggedInUserName", adminName);
        model.addAttribute("currentAdminEmail", authentication.getName());
        model.addAttribute("activeView", activeView);
        model.addAttribute("searchQuery", q == null ? "" : q.trim());
        model.addAttribute("selectedStatus", selectedStatus);

        model.addAttribute("totalUsers", allUsers.size());
        model.addAttribute("totalConsultations", allConsultations.size());
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("contactedCount", contactedCount);
        model.addAttribute("completedCount", completedCount);

        model.addAttribute("consultationsList", filteredConsultations);
        model.addAttribute("usersList", filteredUsers);
        model.addAttribute("userConsultCounts", userConsultCounts);

        return "admin";
    }

    @PostMapping("/consultations/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam String status,
                               RedirectAttributes redirectAttributes) {
        String cleanStatus = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        if (!VALID_STATUSES.contains(cleanStatus)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid consultation status.");
            return "redirect:/admin?view=consultations";
        }

        Consultation c = consultations.findById(id).orElse(null);
        if (c == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Consultation AC-" + id + " not found.");
            return "redirect:/admin?view=consultations";
        }

        c.setStatus(cleanStatus);
        consultations.save(c);
        redirectAttributes.addFlashAttribute("successMessage",
                "Consultation AC-" + id + " marked as " + cleanStatus + ".");
        return "redirect:/admin?view=consultations";
    }

    @PostMapping("/consultations/{id}/delete")
    public String deleteConsultation(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        if (!consultations.existsById(id)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Consultation AC-" + id + " not found.");
            return "redirect:/admin?view=consultations";
        }
        consultations.deleteById(id);
        redirectAttributes.addFlashAttribute("successMessage", "Deleted consultation AC-" + id + ".");
        return "redirect:/admin?view=consultations";
    }

    @GetMapping("/consultations/{id}/attachment")
    public ResponseEntity<Resource> downloadAttachment(@PathVariable Long id) throws IOException {
        Consultation c = consultations.findById(id).orElse(null);
        if (c == null || c.getAttachmentPath() == null || c.getAttachmentPath().isBlank()) {
            return ResponseEntity.notFound().build();
        }

        Path filePath;
        try {
            filePath = storage.loadPath(c.getAttachmentPath());
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.notFound().build();
        }

        String probed = Files.probeContentType(filePath);
        MediaType mediaType = probed != null ? MediaType.parseMediaType(probed) : MediaType.APPLICATION_OCTET_STREAM;
        String downloadName = (c.getAttachmentName() == null || c.getAttachmentName().isBlank())
                ? "prescription"
                : c.getAttachmentName();

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(downloadName).build().toString())
                .body(new FileSystemResource(filePath));
    }

    @PostMapping("/users/{id}/delete")
    public String deleteUser(@PathVariable Long id,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        User target = users.findById(id).orElse(null);
        if (target == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "User not found.");
            return "redirect:/admin?view=users";
        }
        if (target.getEmail().equalsIgnoreCase(authentication.getName())) {
            redirectAttributes.addFlashAttribute("errorMessage", "You cannot delete your own admin account.");
            return "redirect:/admin?view=users";
        }
        if ("ADMIN".equalsIgnoreCase(target.getRole())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Admin accounts cannot be deleted here.");
            return "redirect:/admin?view=users";
        }
        long existingConsults = consultations.countByUser(target);
        if (existingConsults > 0) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Cannot delete " + target.getEmail() + " because they have "
                            + existingConsults + " consultation request(s). Delete those first.");
            return "redirect:/admin?view=users";
        }

        users.delete(target);
        redirectAttributes.addFlashAttribute("successMessage", "Deleted user " + target.getEmail() + ".");
        return "redirect:/admin?view=users";
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }
}