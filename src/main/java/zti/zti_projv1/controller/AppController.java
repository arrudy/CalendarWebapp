package zti.zti_projv1.controller;


import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import zti.zti_projv1.model.Notification;
import zti.zti_projv1.model.User;

import zti.zti_projv1.repository.NotificationRepository;

import java.util.List;


@Controller
public class AppController {

    @Autowired
    NotificationRepository notificationRepository;

    @GetMapping({"", "/", "/home"})
    public String home() {
        return "auth/register";
    }

    @GetMapping("/calendar")
    public String calendar(HttpSession session, Model model) {
        if (session.getAttribute("user") != null) {
            User user = (User) session.getAttribute("user");
            List<Notification> notifications = notificationRepository.findByUser_IdOrderByCreatedAtDesc(user.getId());
            model.addAttribute("notifications", notifications);
        }

        return "main/main";

    }


    @GetMapping("/events/search")
    public String searchEvents() {
        return "redirect:/search";
    }
}
