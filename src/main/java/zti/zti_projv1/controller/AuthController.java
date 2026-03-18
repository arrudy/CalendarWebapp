package zti.zti_projv1.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import zti.zti_projv1.service.UserService;

@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }


    /**
     *
     * @return String (Template ref): strona logowania
     */
    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    /**
     *
     * @return String (Template ref): strona rejestracji
     */
    @GetMapping("/register")
    public String showRegistrationForm() {
        return "auth/register";
    }

    /**
     * Rejestracja nowego użytkownika.
     *
     * @param username Nazwa rejestrowanego użytkownika
     * @param password Hasło rejestrowanego użytkownika
     * @param model
     * @return String (Template ref / redirection path): Jeśli rejestracja przebiegła pomyślnie, przenieś do strony logowania. W przeciwnym wypadku, wróć do strony rejestracji.
     */
    @PostMapping("/register")
    public String registerUser(@RequestParam String username,
                             @RequestParam String password,
                             Model model) {
        if (userService.usernameExists(username)) {
            model.addAttribute("error", "Username already exists");
            return "auth/register";
        }

        userService.registerNewUser(username, password);
        return "redirect:/login?registered";
    }
}