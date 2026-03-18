package zti.zti_projv1.aspect;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.hibernate.Hibernate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import zti.zti_projv1.dto.EventDTO;
import zti.zti_projv1.model.Event;
import zti.zti_projv1.model.EventGroup;
import zti.zti_projv1.model.Follow;
import zti.zti_projv1.model.Notification;
import zti.zti_projv1.model.User;
import zti.zti_projv1.repository.EventRepository;
import zti.zti_projv1.repository.FollowRepository;
import zti.zti_projv1.repository.NotificationRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Aspect
@Component
public class EventNotificationAspect {

    @Autowired
    private FollowRepository followRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private EventRepository eventRepository;

    // Use jakarta.persistence.EntityManager now
    @Autowired
    private EntityManager entityManager;

    /**
     *
     * @param pjp
     * @param event
     * @return
     * @throws Throwable
     */
    @Around("execution(* zti.zti_projv1.repository.EventRepository.save(..)) && args(event)")
    public Object aroundEventSave(ProceedingJoinPoint pjp, Event event) throws Throwable {
        boolean isNewEvent = (event.getId() == null);
        Event original = null;

        if (!isNewEvent) {
            original = eventRepository.findById(event.getId()).orElse(null);
            if (original != null) {
                // Detach so Hibernate won’t overwrite “original” on save
                if (original.getGroup() != null) {
                    Hibernate.initialize(original.getGroup());
                }
                entityManager.detach(original);
            }
        }

        Event savedEvent = (Event) pjp.proceed();

        if (isNewEvent) {
            notifyFollowers(
                    savedEvent,
                    Notification.NotificationType.EVENT_CREATED,
                    "New event created: " + savedEvent.getName()
            );
        }
//        else
//        {
//            if (original != null) {
//                Map<String, String> diffMap = computeDiff(original, savedEvent);
//                String changeDetails = formatChangeDetails(diffMap);
//
//                if (diffMap.isEmpty()) {
//                    notifyFollowers(
//                            savedEvent,
//                            Notification.NotificationType.EVENT_UPDATED,
//                            "Event updated: " + savedEvent.getName() + " (no visible changes)"
//                    );
//                } else {
//                    notifyFollowers(
//                            savedEvent,
//                            Notification.NotificationType.EVENT_UPDATED,
//                            "Event updated: " + savedEvent.getName() + ". Changes: " + changeDetails
//                    );
//                }
//            } else {
//                notifyFollowers(
//                        savedEvent,
//                        Notification.NotificationType.EVENT_UPDATED,
//                        "Event updated: " + savedEvent.getName()
//                );
//            }
//        }

        return savedEvent;
    }


    @Around("execution(* zti.zti_projv1.service.EventManagementService.updateEventFromDto(..)) && args(eventId, dto)")
    public Object aroundUpdateEvent(ProceedingJoinPoint pjp, Long eventId, EventDTO dto) throws Throwable {
        Event original = eventRepository.findById(eventId).orElse(null);
        if (original == null) {
            return pjp.proceed(); // Let the service handle the exception
        }

        if (original.getGroup() != null) {
            Hibernate.initialize(original.getGroup());
        }
        entityManager.detach(original); // Detach original so it won’t be overwritten

        Event updated = (Event) pjp.proceed(); // Proceed with update

        Map<String, String> diffMap = computeDiff(original, updated);
        String changeDetails = formatChangeDetails(diffMap);

        if (diffMap.isEmpty()) {
            notifyFollowers(
                    updated,
                    Notification.NotificationType.EVENT_UPDATED,
                    "Event updated: " + updated.getName() + " (no visible changes)"
            );
        } else {
            notifyFollowers(
                    updated,
                    Notification.NotificationType.EVENT_UPDATED,
                    "Event updated: " + updated.getName() + ". Changes: " + changeDetails
            );
        }

        return updated;
    }


    private Map<String, String> computeDiff(Event original, Event updated) {
        Map<String, String> changes = new HashMap<>();

        if (!Objects.equals(original.getName(), updated.getName())) {
            changes.put(
                    "name",
                    String.format("'%s' → '%s'", original.getName(), updated.getName())
            );
        }
        if (!Objects.equals(original.getDescription(), updated.getDescription())) {
            String oldDesc = original.getDescription() == null ? "" : original.getDescription();
            String newDesc = updated.getDescription() == null ? "" : updated.getDescription();
            changes.put(
                    "description",
                    String.format("[old] %s → [new] %s", truncateForLog(oldDesc), truncateForLog(newDesc))
            );
        }
        if (!Objects.equals(original.getStartDate(), updated.getStartDate())) {
            changes.put(
                    "startDate",
                    String.format("%s → %s", original.getStartDate(), updated.getStartDate())
            );
        }
        if (!Objects.equals(original.getEndDate(), updated.getEndDate())) {
            changes.put(
                    "endDate",
                    String.format("%s → %s", original.getEndDate(), updated.getEndDate())
            );
        }
        if (original.getGroup() != null && updated.getGroup() != null) {
            Long oldGroupId = original.getGroup().getId();
            Long newGroupId = updated.getGroup().getId();
            if (!Objects.equals(oldGroupId, newGroupId)) {
                changes.put(
                        "group",
                        String.format("Group #%d → Group #%d", oldGroupId, newGroupId)
                );
            }
        } else if (original.getGroup() == null && updated.getGroup() != null) {
            changes.put("group", "null → Group #" + updated.getGroup().getId());
        } else if (original.getGroup() != null && updated.getGroup() == null) {
            changes.put("group", "Group #" + original.getGroup().getId() + " → null");
        }

        return changes;
    }

    private String formatChangeDetails(Map<String, String> diffMap) {
        return diffMap.entrySet()
                .stream()
                .map(entry -> entry.getKey() + ": " + entry.getValue())
                .collect(Collectors.joining("; "));
    }

    private String truncateForLog(String text) {
        if (text.length() <= 100) {
            return text;
        }
        return text.substring(0, 100) + "…";
    }

    @AfterReturning(
            pointcut = "execution(* zti.zti_projv1.repository.EventRepository.delete(..)) && args(event)"//,
            //returning = "unused"
    )
    public void afterEventDeleted(JoinPoint joinPoint, Event event) {
        notifyFollowers(
                event,
                Notification.NotificationType.EVENT_DELETED,
                "Event deleted: " + event.getName()
        );
    }

    private void notifyFollowers(Event event, Notification.NotificationType type, String message) {
        EventGroup group = event.getGroup();
        if (group == null) return;

        List<Follow> follows = followRepository.findByEventGroup(group);
        for (Follow follow : follows) {
            User user = follow.getUser();
            Hibernate.initialize(user);
            user = (User) Hibernate.unproxy(user);

            Notification notification = new Notification();
            notification.setUser(user);
            notification.setMessage(message);
            notification.setCreatedAt(LocalDateTime.now());
            notification.setRead(false);
            notification.setType(type);

            Notification savedNotification = notificationRepository.save(notification);
            messagingTemplate.convertAndSendToUser(
                    user.getUsername(),
                    "/queue/notifications",
                    savedNotification
            );
        }
    }
}
