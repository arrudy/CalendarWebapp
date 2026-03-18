package zti.zti_projv1.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import zti.zti_projv1.dto.EventDTO;
import zti.zti_projv1.dto.EventGroupDTO;
import zti.zti_projv1.model.Event;
import zti.zti_projv1.model.EventGroup;
import zti.zti_projv1.model.User;
import zti.zti_projv1.model.Follow;
import zti.zti_projv1.repository.EventGroupRepository;
import zti.zti_projv1.repository.EventRepository;
import zti.zti_projv1.repository.UserRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import zti.zti_projv1.repository.FollowRepository;
import zti.zti_projv1.service.EventManagementService;

@Controller
public class EventManagementController {

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private EventGroupRepository eventGroupRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FollowRepository userEventGroupRepository;

    @Autowired
    private FollowRepository followRepository;

    @Autowired
    private EventManagementService eventService;

    // Helper method to get the current logged-in user
    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    /*
     * Event Controllers
     */

    /**
     *
     * @param model
     * @param groupId (opcjonalny) identyfikator bloku
     * @return String (Template ref / redirection path): formularz tworzenia wydarzeń
     */
    @GetMapping("/events/new")
    public String showCreateEventForm(Model model, @RequestParam(required = false) Long groupId) {
        User currentUser = getCurrentUser();

        // Create a new event object to be bound to the form
        Event event = new Event();

        // Set default start and end times
        LocalDateTime now = LocalDateTime.now();
        event.setStartDate(now);
        event.setEndDate(now.plusHours(1));

        // If a group ID is provided, pre-select it
        if (groupId != null) {
            eventGroupRepository.findById(groupId).ifPresent(event::setGroup);
        }

        model.addAttribute("event", event);

        // Get all event groups for the dropdown
        List<EventGroup> eventGroups = eventGroupRepository.findByOwner(currentUser);
        model.addAttribute("eventGroups", eventGroups);

        return "events/create";
    }


    /**
     * Zapisuje wydarzenie
     * @param event Wydarzenie do zapisania
     * @param bindingResult
     * @param model
     * @return Status
     */
    @PostMapping("/events")
    public String createEvent(@ModelAttribute("event") Event event,
                              BindingResult bindingResult,
                              Model model) {
        User currentUser = getCurrentUser();

        // Manual validation
        validateEvent(event, bindingResult, currentUser);

        // If there are validation errors, return to the form
        if (bindingResult.hasErrors()) {
            // Re-populate the event groups for the dropdown
            List<EventGroup> eventGroups = eventGroupRepository.findByOwner(currentUser);
            model.addAttribute("eventGroups", eventGroups);
            return "events/create";
        }

        // Get the managed group entity from the database
        Long groupId = event.getGroup().getId();
        EventGroup managedGroup = eventGroupRepository.findById(groupId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));

        // Check that the group is owned by the current user
        if (!managedGroup.getOwner().getId().equals(currentUser.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only use your own groups");
        }

        // Set the managed group
        event.setGroup(managedGroup);

        // Save the event
        eventRepository.save(event);

        return "redirect:/calendar?id=" + event.getId();
    }

    /**
     *
     * @param id
     * @param model
     * @return String (Template ref / redirection path): formularz edycji wydarzeń
     */
    @GetMapping("/events/{id}/edit")
    public String showEditEventForm(@PathVariable Long id, Model model) {
//        User currentUser = getCurrentUser();
//
//        // Find the event by ID
//        Event event = eventRepository.findById(id)
//                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
//
//        // Check that the event belongs to a group owned by the current user
//        if (!event.getGroup().getOwner().getId().equals(currentUser.getId())) {
//            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only edit your own events");
//        }
//
//        model.addAttribute("event", event);
//
//        // Get all event groups for the dropdown
//        List<EventGroup> eventGroups = eventGroupRepository.findByOwner(currentUser);
//        model.addAttribute("eventGroups", eventGroups);

        // 1. Find the existing Event entity (to pre‐populate the form)
        Event existing = eventRepository       // or however you expose it; you could also add a method in service
                .findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No event with id " + id));

        // 2. Copy fields into DTO (you could also use ModelMapper if you like, but here is manual)
        EventDTO dto = new EventDTO();
        dto.setId(existing.getId());
        dto.setName(existing.getName());
        dto.setDescription(existing.getDescription());
        dto.setStartDate(existing.getStartDate());
        dto.setEndDate(existing.getEndDate());
        dto.setGroupId(existing.getGroup().getId());

        // 3. Add the DTO and the list of all groups to the model
        List<EventGroup> allGroups = eventGroupRepository.findAll();
        model.addAttribute("event", dto);
        model.addAttribute("eventGroups", allGroups);

        return "events/edit";
    }


    /**
     *
     * @param id Identyfikator wydarzenia
     * @param eventFormData EventDTO
     * @param bindingResult
     * @param model
     * @return String (Template ref / redirection path): jeśli sukces, przekierowuje do strony głównej. W przeciwnym wypadku, cofa do formularza
     */
    @PutMapping("/events/{id}")
    @Transactional
    public String updateEvent(@PathVariable Long id,
                              @ModelAttribute("event") EventDTO eventFormData,
                              BindingResult bindingResult,
                              Model model) {
//        User currentUser = getCurrentUser();
//        // 0) Validate incoming form (dates, ownership of formData.groupId, etc)
//        validateEvent(eventFormData, bindingResult, currentUser);
//        if (bindingResult.hasErrors()) {
//            model.addAttribute("eventGroups", eventGroupRepository.findByOwner(currentUser));
//            model.addAttribute("event", eventFormData);
//            model.addAttribute("id", id);
//            return "events/edit";
//        }
//
//        // 1) Load the existing (managed) Event
//        Event existingEvent = eventRepository.findById(id)
//                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
//
//        // 2) Ensure the user actually owns this event (via its current group)
//        EventGroup oldGroup = existingEvent.getGroup();
//        if (oldGroup == null
//                || !oldGroup.getOwner().getId().equals(currentUser.getId())) {
//            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not authorized to update this event.");
//        }
//
//        // 3) Copy scalar fields
//        existingEvent.setName(eventFormData.getName());
//        existingEvent.setDescription(eventFormData.getDescription());
//        existingEvent.setStartDate(eventFormData.getStartDate());
//        existingEvent.setEndDate(eventFormData.getEndDate());
//
//        // 4) Load the new group (if the form selected one)
//        Long newGroupId = (eventFormData.getGroup() != null)
//                ? eventFormData.getGroup().getId()
//                : null;
//
//        EventGroup newGroup = null;
//        if (newGroupId != null) {
//            newGroup = eventGroupRepository.findById(newGroupId)
//                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Assigned group not found"));
//
//            // 4a) Authorization: check the user owns that new group
//            if (!newGroup.getOwner().getId().equals(currentUser.getId())) {
//                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only assign events to your own groups.");
//            }
//        }
//
//        // 5) If the group is changing, remove existingEvent from oldGroup.events()
//        boolean groupReallyChanged = (newGroup == null)
//                || !oldGroup.getId().equals(newGroup.getId());
//        if (groupReallyChanged) {
//            // oldGroup is managed (we fetched it via existingEvent.getGroup())
//            oldGroup.getEvents().remove(existingEvent);
//
//            // Now wipe out the FK on the Event side:
//            existingEvent.setGroup(null);
//        }
//
//        // 6) Assign the new group on the Event side:
//        existingEvent.setGroup(newGroup);
//
//        // 7) If there is a newGroup, add existingEvent into newGroup.getEvents()
//        if (newGroup != null) {
//            // newGroup is managed (we loaded it via findById)
//            if (!newGroup.getEvents().contains(existingEvent)) {
//                newGroup.getEvents().add(existingEvent);
//            }
//        }
//
//        // 8) Save it. Because both existingEvent and newGroup/oldGroup are managed,
//        //    Hibernate will flush everything in a consistent state when we call save()—
//        //    including whatever the aspect’s notifyFollowers(...) does next.
//        eventRepository.save(existingEvent);


        // If any field‐level or DTO‐level validation fails, re‐show form:
        if (bindingResult.hasErrors()) {
            // Re‐load the list of groups so Thymeleaf can repopulate the <select>
            model.addAttribute("eventGroups", eventGroupRepository.findAll());
            model.addAttribute("event", eventFormData);
            model.addAttribute("id", id);
            return "redirect:/events/" + id + "/edit";
            //return "events/edit";
        }

        User currentUser = getCurrentUser();
        Event existingEvent = eventRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));

        // 2) Ensure the user actually owns this event (via its current group)
        EventGroup oldGroup = existingEvent.getGroup();
        if (oldGroup == null
                || !oldGroup.getOwner().getId().equals(currentUser.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not authorized to update this event.");
        }

        // Otherwise, perform the update
        eventService.updateEventFromDto(id, eventFormData);


        return "redirect:/calendar";
    }


    /**
     * Usuwa wydarzenie o podanym id.
     * @param id Identyfikator wydarzenia
     * @param request
     * @return Status
     */
    @DeleteMapping("events/{id}/delete")
    @ResponseBody
    public String deleteEvent(@PathVariable Long id, HttpServletRequest request) {
        User currentUser = getCurrentUser(); // however you fetch the logged-in user

        // Load the existing event
        Event existingEvent = eventRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));

        // SECURITY CHECK: if the event is in a group, ensure that the group belongs to currentUser.
        EventGroup eventGroup = existingEvent.getGroup();
        if (eventGroup != null) {
            if (!eventGroup.getOwner().getId().equals(currentUser.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only delete events in your own groups");
            }

            // Remove the event from the group's collection (bidirectional cleanup)
            eventGroup.getEvents().remove(existingEvent);
        } else {
            // If your domain allows standalone events (no group), you might check:
            // if (!existingEvent.getOwner().getId().equals(currentUser.getId())) { ... }
            // For now, we’ll just forbid deleting an event that has no group:
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot delete an event that has no owning group");
        }

        // Finally delete the event itself
        eventRepository.delete(existingEvent);

        return "OK";
    }


    /*
     * Event Group Controllers
     */


//    @GetMapping("/groups")
//    public String listGroups(Model model) {
//        User currentUser = getCurrentUser();
//
//        // Get all groups owned by the current user
//        List<EventGroup> ownedGroups = eventGroupRepository.findByOwner(currentUser);
//        model.addAttribute("ownedGroups", ownedGroups);
//
//        // Get all groups followed by the current user
//        List<Follow> followedGroups = userEventGroupRepository.findByUserId(currentUser.getId());
//        model.addAttribute("followedGroups", followedGroups);
//
//        return "groups/list";
//    }

    /**
     *
     * @param model
     * @return String (Template ref / redirection path): Formularz tworzenia bloków.
     */
    @GetMapping("/groups/new")
    public String showCreateGroupForm(Model model) {
        model.addAttribute("eventGroup", new EventGroup());
        return "groups/create";
    }

    /**
     *
     * @param eventGroup Dane tworzonego bloku.
     * @param bindingResult
     * @return String (Template ref / redirection path): przekierowuje do strony głównej jeśli sukces. W przeciwnym wypadku, cofa do formularza.
     */
    @PostMapping("/groups")
    public String createGroup(@ModelAttribute("eventGroup") EventGroup eventGroup,
                              BindingResult bindingResult) {
        User currentUser = getCurrentUser();
        
        // Manual validation
        validateEventGroup(eventGroup, bindingResult, currentUser, true);
        
        // If there are validation errors, return to the form
        if (bindingResult.hasErrors()) {
            return "groups/create";
        }
        
        // Set the current user as the owner
        eventGroup.setOwner(currentUser);
        
        // Save the group
        eventGroupRepository.save(eventGroup);
        
        return "redirect:/calendar";
    }

    /**
     * Usuwa blok o podanym id.
     * @param id Identyfikator bloku
     * @param request
     * @return Status
     */
    @DeleteMapping("/groups/{id}/delete")
    @ResponseBody
    public String deleteGroup(@PathVariable Long id, HttpServletRequest request) {
        User currentUser = getCurrentUser(); // however you fetch the logged-in user

        EventGroup existingGroup = eventGroupRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));

        // Security check: only owner can delete
        if (!existingGroup.getOwner().getId().equals(currentUser.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only delete your own groups");
        }

        // Optional: clean up any join‐table data first, e.g. followers
        List<Follow> followers = userEventGroupRepository.findByEventGroupId(id);
        if (!followers.isEmpty()) {
            userEventGroupRepository.deleteAll(followers);
        }

        // Now delete the group itself
        eventGroupRepository.delete(existingGroup);

        return "OK";
    }


    /**
     *
     * @param id Identyfikator bloku.
     * @param model
     * @return String (Template ref / redirection path): Formularz modyfikacji bloku wydarzeń.
     */
    @GetMapping("/groups/{id}/edit")
    public String showEditGroupForm(@PathVariable Long id, Model model) {
//        User currentUser = getCurrentUser();
//
//        // Find the group by ID
//        EventGroup eventGroup = eventGroupRepository.findById(id)
//                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));
//
//        // Check that the group is owned by the current user
//        if (!eventGroup.getOwner().getId().equals(currentUser.getId())) {
//            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only edit your own groups");
//        }
//
//        model.addAttribute("eventGroup", eventGroup);
//
//        // Get followers for this group
//        List<Follow> followers = userEventGroupRepository.findByEventGroupId(id);
//        model.addAttribute("followers", followers);
//
//        return "groups/edit";

        User currentUser = getCurrentUser();

        // 1) Load the entity
        EventGroup existing = eventGroupRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));

        // 2) Ownership check
        if (!existing.getOwner().getId().equals(currentUser.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only edit your own groups");
        }

        // 3) Manually populate the DTO
        EventGroupDTO dto = new EventGroupDTO();
        dto.setId(existing.getId());
        dto.setName(existing.getName());
        dto.setDescription(existing.getDescription());
        dto.setOwnerId(existing.getOwner().getId());

        model.addAttribute("eventGroup", dto);
        List<Follow> followers = userEventGroupRepository.findByEventGroupId(id);
        model.addAttribute("followers", followers);
        model.addAttribute("events", existing.getEvents());
        return "groups/edit";
    }

    /**
     *
     * @param id Identyfikator bloku
     * @param eventGroup EventGroupDTO
     * @param bindingResult
     * @param model
     * @return String (Template ref / redirection path): przekierowuje do strony głównej jeśli sukces. W przeciwnym wypadku, cofa do formularza.
     */
    @PutMapping("/groups/{id}")
    public String updateGroup(@PathVariable Long id,
                              @ModelAttribute("eventGroup") EventGroupDTO eventGroup,
                              BindingResult bindingResult,
                              Model model) {
//        User currentUser = getCurrentUser();
//
//        // Load managed EventGroup from DB
//        EventGroup existingGroup = eventGroupRepository.findById(id)
//                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));
//
//        eventGroup.setOwner(null);
//
//        // Security check: ensure current user owns the group
//        if (!existingGroup.getOwner().getId().equals(currentUser.getId())) {
//            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only edit your own groups");
//        }
//
//        // Validate using the incoming form data, but keep all updates on the managed object
//        boolean nameChanged = !existingGroup.getName().equals(eventGroup.getName());
//        validateEventGroup(eventGroup, bindingResult, currentUser, nameChanged);
//
//        if (bindingResult.hasErrors()) {
//            // Load extra model data for the view
//            List<Follow> followers = userEventGroupRepository.findByEventGroupId(id);
//            model.addAttribute("followers", followers);
//            return "groups/edit";
//        }
//
//        // Apply updates from the form-bound object to the managed instance
//        existingGroup.setName(eventGroup.getName());
//        existingGroup.setDescription(eventGroup.getDescription());
//
//        // Save the updated (managed) entity
//        eventGroupRepository.save(existingGroup);
//
//        return "redirect:/calendar";

        User currentUser = getCurrentUser();

        // Load managed EventGroup from DB
        EventGroup existingGroup = eventGroupRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));


        // Security check: ensure current user owns the group
        if (!existingGroup.getOwner().getId().equals(currentUser.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only edit your own groups");
        }


        try {
            // Delegate all of the “find–check–validate–apply–save” logic
            eventService.updateEventGroup(id, eventGroup, bindingResult, currentUser);
        } catch (IllegalArgumentException ve) {
            // validation errors: redisplay form
            List<Follow> followers = userEventGroupRepository.findByEventGroupId(id);
            model.addAttribute("followers", followers);
            model.addAttribute("events", existingGroup.getEvents());
            EventGroupDTO dto = new EventGroupDTO();
            dto.setId(existingGroup.getId());
            dto.setName(existingGroup.getName());
            dto.setDescription(existingGroup.getDescription());
            dto.setOwnerId(existingGroup.getOwner().getId());
            model.addAttribute("eventGroup", dto);
            //return "groups/edit";
            return "redirect:/groups/" + id + "/edit";
        }

        return "redirect:/calendar";
    }

    /**
     * Przełącza stan obserwacji danego bloku wydarzeń na przeciwny (obserwuje/nie obserwuje).
     * @param id Identyfikator bloku.
     * @param redirectAttributes
     * @return Status
     */
    @PostMapping("/groups/{id}/follow")
    public String followGroup(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        User currentUser = getCurrentUser();
        
        // Check that the group exists
        EventGroup group = eventGroupRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));
        
        // Check if the user already follows this group
        boolean alreadyFollowing = followRepository.existsByUserAndEventGroup(currentUser, group);
        
        if (alreadyFollowing) {
            // Unfollow the group
            followRepository.deleteByUserAndEventGroup(currentUser, group);
            redirectAttributes.addFlashAttribute("message", "You have unfollowed " + group.getName());
        } else {
            // Follow the group
            Follow follow = new Follow();
            follow.setUser(currentUser);
            follow.setEventGroup(group);
            follow.setFollowedAt(LocalDateTime.now());
            followRepository.save(follow);
            redirectAttributes.addFlashAttribute("message", "You are now following " + group.getName());
        }
        
        return "redirect:/groups";
    }

    /**
     * Tunelowanie PUT przez POST
     * @param id
     * @param event
     * @param bindingResult
     * @param model
     * @return String (Template ref / redirection path)
     */
    @PostMapping(value = "/events/{id}", params = "_method=put")
    public String handlePutForEvents(@PathVariable Long id,
                                     @ModelAttribute("event") EventDTO event,
                                     BindingResult bindingResult,
                                     Model model) {
        return updateEvent(id, event, bindingResult, model);
    }

    /**
     * Tunelowanie PUT przez POST
     * @param id
     * @param eventGroup
     * @param bindingResult
     * @param model
     * @return String (Template ref / redirection path)
     */
    @PostMapping(value = "/groups/{id}", params = "_method=put")
    public String handlePutForGroups(@PathVariable Long id,
                                     @ModelAttribute("eventGroup") EventGroupDTO eventGroup,
                                     BindingResult bindingResult,
                                     Model model) {
        return updateGroup(id, eventGroup, bindingResult, model);
    }
    
    /*
     * Validation Helper Methods
     */

    /**
     * Waliduje wydarzenie
     * @param event Dane wydarzenia
     * @param bindingResult
     * @param currentUser Bieżący użytkownik
     */
    private void validateEvent(Event event, BindingResult bindingResult, User currentUser) {
        // Check required fields
        if (event.getName() == null || event.getName().trim().isEmpty()) {
            bindingResult.rejectValue("name", "error.event", "Event name is required");
        }
        
        if (event.getStartDate() == null) {
            bindingResult.rejectValue("startDate", "error.event", "Start date is required");
        }
        
        if (event.getEndDate() == null) {
            bindingResult.rejectValue("endDate", "error.event", "End date is required");
        }
        
        if (event.getGroup() == null) {
            bindingResult.rejectValue("group", "error.event", "Event group is required");
        }
        
        // Check dates
        if (event.getStartDate() != null && event.getEndDate() != null) {
            if (event.getEndDate().isBefore(event.getStartDate())) {
                bindingResult.rejectValue("endDate", "error.event", "End date cannot be before start date");
            }
        }
        
        // Check group ownership
        if (event.getGroup() != null && event.getGroup().getOwner() != null) {
            if (!event.getGroup().getOwner().getId().equals(currentUser.getId())) {
                bindingResult.rejectValue("group", "error.event", "You can only add events to your own groups");
            }
        }
    }

    /**
     * Waliduje blok wydarzeń
     * @param eventGroup Blok wydarzeń
     * @param bindingResult
     * @param currentUser Bieżący użytkownik
     * @param checkDuplicateName Flaga, która określa czy odrzucać zduplikowane nazwy
     */
    private void validateEventGroup(EventGroup eventGroup, BindingResult bindingResult, User currentUser, boolean checkDuplicateName) {
        // Check required fields
        if (eventGroup.getName() == null || eventGroup.getName().trim().isEmpty()) {
            bindingResult.rejectValue("name", "error.eventGroup", "Group name is required");
        }
        
        // Check for duplicate name if necessary
        if (checkDuplicateName && eventGroup.getName() != null && !eventGroup.getName().trim().isEmpty()) {
            if (eventGroupRepository.existsByNameAndOwner(eventGroup.getName(), currentUser)) {
                bindingResult.rejectValue("name", "error.eventGroup", "You already have a group with this name");
            }
        }
    }
    
    /*
     * API Methods for Event and Groups
     */
    
    // Event + identyfikator kolumny
    @Data
    @AllArgsConstructor
    class EventWithColumn {
        private Event event;
        private int colId;
    }

    /**
     * Pobierz wydarzenia z określonego przedziału czasu
     * @param startDate Początek okresy
     * @param endDate Koniec przedziału
     * @return Lista wydarzeń, z rozwiązanymi konfliktami wyświetlania
     */
    @GetMapping("/api/events/weekly")
    @ResponseBody
    public Map<String, List<EventWithColumn>> getWeeklyEvents(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        
        User currentUser = getCurrentUser();
        
        // Default to current week if dates not provided
        LocalDateTime start;
        LocalDateTime end;
        
        if (startDate == null || endDate == null) {
            LocalDate today = LocalDate.now();
            start = today.with(DayOfWeek.MONDAY).atStartOfDay();
            end = today.with(DayOfWeek.SUNDAY).atTime(23, 59, 59);
        } else {
            start = LocalDate.parse(startDate).atStartOfDay();
            end = LocalDate.parse(endDate).atTime(23, 59, 59);
        }
        
        // Get all events for current user's groups and followed groups within date range
        List<Event> userEvents = new ArrayList<>();
        
        // Add events from user's groups
        List<EventGroup> userGroups = eventGroupRepository.findByOwner(currentUser);
        for (EventGroup group : userGroups) {
            userEvents.addAll(eventRepository.findByGroupAndStartDateBetweenOrderByStartDateAsc(
                    group, start, end));
        }
        
        // Add events from followed groups
        List<Follow> followedGroups = userEventGroupRepository.findByUserId(currentUser.getId());
        for (Follow userGroup : followedGroups) {
            userEvents.addAll(eventRepository.findByGroupAndStartDateBetweenOrderByStartDateAsc(
                    userGroup.getEventGroup(), start, end));
        }
        
        // Organize events by day
        Map<String, List<EventWithColumn>> eventsByDay = new HashMap<>();
        
        // Initialize the map with days of the week
        LocalDate current = start.toLocalDate();
        while (!current.isAfter(end.toLocalDate())) {
            eventsByDay.put(current.toString(), new ArrayList<>());
            current = current.plusDays(1);
        }
        
        // Assign events to days and handle column assignment for overlapping events
        for (String day : eventsByDay.keySet()) {
            LocalDate date = LocalDate.parse(day);
            List<Event> eventsForDay = userEvents.stream()
                    .filter(e -> e.getStartDate().toLocalDate().equals(date))
                    .sorted(Comparator.comparing(Event::getStartDate))
                    .collect(Collectors.toList());
            
            // Assign columns to events based on overlap
            List<List<Event>> columns = new ArrayList<>();
            
            for (Event event : eventsForDay) {
                boolean placed = false;
                
                // Try to place in existing column
                for (int i = 0; i < columns.size(); i++) {
                    List<Event> column = columns.get(i);
                    Event lastEventInColumn = column.get(column.size() - 1);
                    
                    // Check if event can be placed in this column (no overlap)
                    if (event.getStartDate().isAfter(lastEventInColumn.getEndDate()) || 
                        event.getStartDate().equals(lastEventInColumn.getEndDate())) {
                        column.add(event);
                        eventsByDay.get(day).add(new EventWithColumn(event, i));
                        placed = true;
                        break;
                    }
                }
                
                // If not placed in any existing column, create a new one
                if (!placed) {
                    List<Event> newColumn = new ArrayList<>();
                    newColumn.add(event);
                    columns.add(newColumn);
                    eventsByDay.get(day).add(new EventWithColumn(event, columns.size() - 1));
                }
            }
        }
        
        return eventsByDay;
    }
    

    @GetMapping("/api/events")
    @ResponseBody
    public List<Event> getAllEvents() {
        User currentUser = getCurrentUser();
        
        // Get all events for current user's groups and followed groups
        List<Event> userEvents = new ArrayList<>();
        
        // Add events from user's groups
        List<EventGroup> userGroups = eventGroupRepository.findByOwner(currentUser);
        for (EventGroup group : userGroups) {
            userEvents.addAll(eventRepository.findByGroup(group));
        }
        
        // Add events from followed groups
        List<Follow> followedGroups = userEventGroupRepository.findByUserId(currentUser.getId());
        for (Follow userGroup : followedGroups) {
            userEvents.addAll(eventRepository.findByGroup(userGroup.getEventGroup()));
        }
        
        return userEvents;
    }
    

    @GetMapping("/api/groups")
    @ResponseBody
    public Map<String, List<EventGroup>> getAllGroups() {
        User currentUser = getCurrentUser();
        
        Map<String, List<EventGroup>> result = new HashMap<>();
        
        // Get owned groups
        List<EventGroup> ownedGroups = eventGroupRepository.findByOwner(currentUser);
        result.put("owned", ownedGroups);
        
        // Get followed groups
        List<Follow> follows = userEventGroupRepository.findByUserId(currentUser.getId());
        List<EventGroup> followedGroups = follows.stream()
                .map(Follow::getEventGroup)
                .collect(Collectors.toList());
        result.put("followed", followedGroups);
        
        return result;
    }

    /**
     * Zwraca wydarzenia składające się na określiny blok wydarzeń.
     * @param groupId Identyfikator bloku
     * @return Lista wydarzeń podległych danemu blokowi
     */
    @GetMapping("/api/groups/{groupId}/events")
    @ResponseBody
    public List<Event> getGroupEvents(@PathVariable Long groupId) {
        User currentUser = getCurrentUser();
        
        // Find the group
        EventGroup group = eventGroupRepository.findById(groupId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));
        
        // Return all events for the group
        return eventRepository.findByGroup(group);
    }


    @GetMapping("/api/events/{id}")
    @ResponseBody
    public ResponseEntity<Event> getEventDetails(@PathVariable Long id) {
        User currentUser = getCurrentUser();
        
        // Find the event by ID
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        

        
        return ResponseEntity.ok(event);
    }

    /**
     * Zwraca wydarzenia składające się na określiny blok wydarzeń.
     * @param groupId Identyfikator bloku
     * @return Lista wydarzeń podległych danemu blokowi
     */
    @GetMapping("/api/events/group/{groupId}")
    @ResponseBody
    public List<Event> getEventsByGroup(@PathVariable Long groupId) {
        User currentUser = getCurrentUser();
        
        // Find the group
        EventGroup group = eventGroupRepository.findById(groupId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));
        

        
        // Return all events for the group
        return eventRepository.findByGroup(group);
    }
}