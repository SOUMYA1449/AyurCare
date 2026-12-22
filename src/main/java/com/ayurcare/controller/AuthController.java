package com.ayurcare.controller;

import com.ayurcare.entity.User;
import com.ayurcare.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

	private final UserRepository users;
	private final PasswordEncoder encoder;
	private final AuthenticationManager authManager;
	private final SecurityContextRepository contextRepository;

	public AuthController(UserRepository users, PasswordEncoder encoder, AuthenticationManager authManager,
			SecurityContextRepository contextRepository) {
		this.users = users;
		this.encoder = encoder;
		this.authManager = authManager;
		this.contextRepository = contextRepository;
	}

	@GetMapping("/signup")
	public String signupPage() {
		return "signup";
	}

	@GetMapping("/signin")
	public String signinPage() {
		return "signin";
	}

	@GetMapping("/signup.html")
	public String redirectSignupHtml() {
		return "redirect:/signup";
	}

	@GetMapping("/signin.html")
	public String redirectSigninHtml() {
		return "redirect:/signin";
	}

	@PostMapping("/signup")
	public String signup(@RequestParam String fullName, @RequestParam String email, @RequestParam String phone,
			@RequestParam String password, Model model, RedirectAttributes redirectAttributes) {
		String cleanName = fullName.trim();
		String cleanEmail = email.trim().toLowerCase();
		String cleanPhone = phone.trim();

		boolean exists = users.existsByEmail(cleanEmail);
		System.out.println("[SIGNUP] email=" + cleanEmail + ", exists=" + exists);

		if (exists) {
			model.addAttribute("errorMessage", "An account with this email already exists. Please sign in instead.");
			model.addAttribute("fullName", cleanName);
			model.addAttribute("email", cleanEmail);
			model.addAttribute("phone", cleanPhone);
			return "signup";
		}

		try {
			User saved = users.save(new User(cleanName, cleanEmail, cleanPhone, encoder.encode(password)));
			System.out.println("[SIGNUP] saved=" + saved.getEmail() + " -> redirecting to /signin");
		} catch (DataIntegrityViolationException ex) {
			System.out.println("[SIGNUP] duplicate constraint hit for email=" + cleanEmail);
			model.addAttribute("errorMessage", "An account with this email already exists. Please sign in instead.");
			model.addAttribute("fullName", cleanName);
			model.addAttribute("email", cleanEmail);
			model.addAttribute("phone", cleanPhone);
			return "signup";
		}

		redirectAttributes.addFlashAttribute("successMessage", "Account created successfully. Please sign in.");
		return "redirect:/signin";
	}

	@PostMapping("/signin")
	public String signin(@RequestParam String email, @RequestParam String password, HttpServletRequest httpRequest,
			HttpServletResponse response, RedirectAttributes redirectAttributes) {
		try {
			Authentication authentication = authManager
					.authenticate(new UsernamePasswordAuthenticationToken(email.trim().toLowerCase(), password));

			SecurityContext context = SecurityContextHolder.createEmptyContext();
			context.setAuthentication(authentication);
			SecurityContextHolder.setContext(context);
			contextRepository.saveContext(context, httpRequest, response);
			boolean isAdmin = authentication.getAuthorities().stream()
					.anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
			return isAdmin ? "redirect:/admin" : "redirect:/";

		} catch (AuthenticationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", "Invalid email or password. Please try again.");
			return "redirect:/signin";
		}
	}

	@PostMapping("/signout")
	public String signout(HttpServletRequest request, HttpServletResponse response) {
		SecurityContextHolder.clearContext();
		HttpSession session = request.getSession(false);
		if (session != null) {
			session.invalidate();
		}

		String contextPath = request.getContextPath();
		Cookie cookie = new Cookie("JSESSIONID", "");
		cookie.setPath((contextPath == null || contextPath.isEmpty()) ? "/" : contextPath);
		cookie.setHttpOnly(true);
		cookie.setSecure(request.isSecure());
		cookie.setMaxAge(0);
		response.addCookie(cookie);

		return "redirect:/signin?logout=true";
	}
}