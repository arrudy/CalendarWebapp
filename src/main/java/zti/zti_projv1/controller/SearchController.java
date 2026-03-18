package zti.zti_projv1.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import zti.zti_projv1.model.Event;
import zti.zti_projv1.model.EventGroup;
import zti.zti_projv1.model.User;
import zti.zti_projv1.repository.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Controller
public class SearchController {

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private EventGroupRepository eventGroupRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FollowRepository userEventGroupRepository;

    /**
     * Pobiera aktualnie zalogowanego użytkownika.
     * @return Bieżący użytkownik.
     */
    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    /**
     * Zwraca formularz wyszukiwania.
     * @param query Zapytanie do bazy - nazwa wydarzenia/bloku/użytkownika
     * @param groupId Identyfikator bloku
     * @param eventId Identyfikator wydarzenia
     * @param userId Identyfikator użytkownika (wyświetlanego)
     * @param model
     * @return Stronę wyszukiwania
     */
    @GetMapping("/search")
    public String searchPage(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) Long groupId,
            @RequestParam(required = false) Long eventId,
            @RequestParam(required = false) Long userId,
            Model model) {
        
        User currentUser = getCurrentUser();
        
        //all event groups (owned and followed) & display in in the first column
        List<EventGroup> ownedGroups = eventGroupRepository.findByOwner(currentUser);
        model.addAttribute("ownedGroups", ownedGroups);
        
        List<EventGroup> followedGroups = new ArrayList<>();
        userEventGroupRepository.findByUserId(currentUser.getId()).forEach(
            userEventGroup -> followedGroups.add(userEventGroup.getEventGroup())
        );
        model.addAttribute("followedGroups", followedGroups);
        
        //if a uery is provided, search for matching groups, events, and users
        if (query != null && !query.trim().isEmpty()) {
            List<EventGroup> matchingGroups = eventGroupRepository.findByNameContainingIgnoreCase(query);
            model.addAttribute("matchingGroups", matchingGroups);
            
            List<Event> matchingEvents = eventRepository.findByNameContainingIgnoreCase(query);
            model.addAttribute("matchingEvents", matchingEvents);
            
            // Add user search functionality
            List<User> matchingUsers = userRepository.findByUsernameContainingIgnoreCase(query);
            model.addAttribute("matchingUsers", matchingUsers);
            
            model.addAttribute("searchQuery", query);
        }
        
        //if a group is selected, show its events in the middle column
        if (groupId != null) {
            EventGroup selectedGroup = eventGroupRepository.findById(groupId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));
            

            
            model.addAttribute("selectedGroup", selectedGroup);
            model.addAttribute("isOwner", selectedGroup.getOwner().getId().equals(currentUser.getId()));
            
            List<Event> groupEvents = eventRepository.findByGroup(selectedGroup);
            model.addAttribute("groupEvents", groupEvents);
        }
        
        //if an event is selected, show its details in the right column
        if (eventId != null) {
            Event selectedEvent = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));

            model.addAttribute("isOwner", selectedEvent.getGroup().getOwner().getId().equals(currentUser.getId()));
            model.addAttribute("selectedEvent", selectedEvent);
        }
        
        return "search/search";
    }

    /**
     * Przekierowanie do /search
     * @param groupId Identyfikator bloku
     * @param model
     * @return
     */
    @GetMapping("/search/group/{groupId}")
    public String searchGroupEvents(@PathVariable Long groupId, Model model) {
        return "redirect:/search?groupId=" + groupId;
    }

    /**
     * Przekierowanie do /search
     * @param eventId Identyfikaotr wydarzenia
     * @param groupId Identyfikator bloku
     * @param model
     * @return
     */
    @GetMapping("/search/event/{eventId}")
    public String searchEventDetails(@PathVariable Long eventId, 
                                    @RequestParam(required = false) Long groupId, 
                                    Model model) {
        String redirectUrl = "/search?eventId=" + eventId;
        if (groupId != null) {
            redirectUrl += "&groupId=" + groupId;
        }
        return "redirect:" + redirectUrl;
    }

    /**
     * Wyświetla stronę użytkownika
     * @param userId Identyfikator użytkownika
     * @param model
     * @return Stronę użytkownika
     */
    @GetMapping("/user/{userId}")
    public String userProfile(@PathVariable Long userId, Model model) {
        User currentUser = getCurrentUser();
        User profileUser = userRepository.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        //owned groups
        List<EventGroup> ownedGroups = eventGroupRepository.findByOwner(profileUser);
        
        //followed groups
        List<EventGroup> followedGroups = new ArrayList<>();
        userEventGroupRepository.findByUserId(profileUser.getId()).forEach(
            userEventGroup -> followedGroups.add(userEventGroup.getEventGroup())
        );
        
        //events from owned and followed
        List<Event> allEvents = new ArrayList<>();
        for (EventGroup group : ownedGroups) {
            allEvents.addAll(eventRepository.findByGroup(group));
        }
        
        model.addAttribute("profileUser", profileUser);
        model.addAttribute("isCurrentUser", currentUser.getId().equals(profileUser.getId()));
        model.addAttribute("ownedGroups", ownedGroups);
        model.addAttribute("followedGroups", followedGroups);
        model.addAttribute("events", allEvents);
        
        return "user/usersheet";
    }
}