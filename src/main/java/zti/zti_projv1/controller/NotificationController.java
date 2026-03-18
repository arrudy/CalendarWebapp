package zti.zti_projv1.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;
import zti.zti_projv1.model.Notification;
import zti.zti_projv1.model.User;
import zti.zti_projv1.repository.NotificationRepository;
import zti.zti_projv1.repository.UserRepository;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

@Controller
public class NotificationController {

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    // Get all notifications for the current user
    @GetMapping("/api/notifications")
    @ResponseBody
    public List<Notification> getNotifications(Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();
        List<Notification> all = notificationRepository.findByUser_IdOrderByCreatedAtAsc(user.getId());
        System.out.println("Fetched “" + all.size() + "” notifications for user " + user.getUsername());
        return all;
    }

    // Get unread notifications count
    @GetMapping("/api/notifications/unread/count")
    @ResponseBody
    public Map<String, Long> getUnreadNotificationsCount(Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();
        long count = notificationRepository.countByUser_IdAndRead(user.getId(), false);

        Map<String, Long> response = new HashMap<>();
        response.put("count", count);
        return response;
    }

    //mark notification as read
    @GetMapping("/api/notifications/{id}/read")
    @ResponseBody
    public Notification markAsRead(@PathVariable Long id, Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();

        Notification notification = notificationRepository.findById(id).orElseThrow();

        //the notification belongs to the authenticated user
        if (!notification.getUser().getId().equals(user.getId())) {
            throw new IllegalStateException("Not authorized to access this notification");
        }

        notification.setRead(true);
        return notificationRepository.save(notification);
    }


    @MessageMapping("/notifications/read")
    public void markNotificationAsRead(Long notificationId, Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();

        Notification notification = notificationRepository.findById(notificationId).orElseThrow();

        //the notification belongs to the authenticated user
        if (notification.getUser().getId().equals(user.getId())) {
            notification.setRead(true);
            notificationRepository.save(notification);

            //send updated unread count
            long unreadCount = notificationRepository.countByUser_IdAndRead(user.getId(), false);
            Map<String, Long> response = new HashMap<>();
            response.put("count", unreadCount);

            messagingTemplate.convertAndSendToUser(
                    user.getUsername(),
                    "/queue/notifications/count",
                    response
            );
        }
    }
}