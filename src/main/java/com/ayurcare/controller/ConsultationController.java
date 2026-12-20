package com.ayurcare.controller;

import com.ayurcare.entity.Consultation;
import com.ayurcare.entity.User;
import com.ayurcare.repository.ConsultationRepository;
import com.ayurcare.repository.UserRepository;
import com.ayurcare.service.FileStorageService;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ConsultationController {

    private final UserRepository users;
    private final ConsultationRepository consultations;
    private final FileStorageService storage;

    public ConsultationController(UserRepository users,
                                  ConsultationRepository consultations,
                                  FileStorageService storage) {
        this.users = users;
        this.consultations = consultations;
        this.storage = storage;
    }

    @PostMapping("/consult")
    public String submit(@RequestParam String patientName,
                         @RequestParam String patientPhone,
                         @RequestParam String age,
                         @RequestParam String gender,
                         @RequestParam String concern,
                         @RequestParam(required = false) String allergies,
                         @RequestParam(value = "prescription", required = false) MultipartFile prescription,
                         Authentication authentication,
                         RedirectAttributes redirectAttributes) {

        String cleanName = patientName.trim();
        String cleanPhone = patientPhone.trim();
        String cleanAge = age.trim();
        String cleanGender = gender.trim();
        String cleanConcern = concern.trim();
        String cleanAllergies = allergies == null ? "" : allergies.trim();

        if (cleanName.isEmpty() || cleanName.length() > 100) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Please enter a valid patient name (max 100 characters).");
            return "redirect:/consult";
        }
        if (!cleanPhone.matches("^[0-9+() -]{8,20}$")) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Please enter a valid contact number (8 to 20 characters).");
            return "redirect:/consult";
        }
        if (cleanAge.isEmpty() || cleanAge.length() > 3) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Please enter a valid age.");
            return "redirect:/consult";
        }
        if (cleanGender.isEmpty() || cleanGender.length() > 20) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Please select a gender.");
            return "redirect:/consult";
        }
        if (cleanConcern.isEmpty() || cleanConcern.length() > 1000) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Please describe your concern (max 1000 characters).");
            return "redirect:/consult";
        }
        if (cleanAllergies.length() > 1000) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Allergies / medication notes must be 1000 characters or fewer.");
            return "redirect:/consult";
        }

        try {
            User user = null;
            if (authentication != null
                    && authentication.isAuthenticated()
                    && !(authentication instanceof AnonymousAuthenticationToken)) {
                user = users.findByEmail(authentication.getName()).orElse(null);
            }

            FileStorageService.StoredFile stored = storage.store(prescription);

            Consultation item = consultations.save(new Consultation(
                    user,
                    cleanName,
                    cleanPhone,
                    cleanAge,
                    cleanGender,
                    cleanConcern,
                    cleanAllergies,
                    stored.originalName(),
                    stored.storedName()
            ));

            System.out.println("[CONSULT] saved id=" + item.getId()
                    + " for user=" + (user != null ? user.getEmail() : "GUEST"));

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Thank you! Your consultation request has been submitted (Reference: AC-"
                            + item.getId() + "). Our team will connect with you shortly."
            );
            return "redirect:/consult";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/consult";
        } catch (Exception ex) {
            ex.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Unable to submit consultation. Please try again.");
            return "redirect:/consult";
        }
    }
}