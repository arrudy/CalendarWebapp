package zti.zti_projv1.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindingResult;
import org.springframework.web.server.ResponseStatusException;
import zti.zti_projv1.dto.EventDTO;
import zti.zti_projv1.dto.EventGroupDTO;
import zti.zti_projv1.model.Event;
import zti.zti_projv1.model.EventGroup;
import zti.zti_projv1.model.User;
import zti.zti_projv1.repository.EventGroupRepository;
import zti.zti_projv1.repository.EventRepository;

@Service
public class EventManagementService {


    private final EventRepository eventRepository;
    private final EventGroupRepository eventGroupRepository;

    public EventManagementService(EventRepository eventRepository,
                                  EventGroupRepository eventGroupRepository) {
        this.eventRepository = eventRepository;
        this.eventGroupRepository = eventGroupRepository;
    }

    /**
     *
     * @param eventId Identyfikator wydarzenia
     * @param dto EventGroupDTO
     * @return
     */
    @Transactional
    public Event updateEventFromDto(Long eventId, EventDTO dto) {
        Event existing = eventRepository.findById(eventId)
                .orElseThrow(() -> new IllegalArgumentException("No Event with id " + eventId));

        existing.setName(dto.getName());
        existing.setDescription(dto.getDescription());
        existing.setStartDate(dto.getStartDate());
        existing.setEndDate(dto.getEndDate());


        Long groupId = dto.getGroupId();
        EventGroup group = eventGroupRepository.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException("No EventGroup with id " + groupId));


        existing.setGroup(group);

        return eventRepository.save(existing);
    }

    /**
     *
     * @param id Identyfikator bloku
     * @param dto EventDTO
     * @param bindingResult
     * @param currentUser
     * @return
     */
    public EventGroup updateEventGroup(Long id,
                                       EventGroupDTO dto,
                                       BindingResult bindingResult,
                                       User currentUser) {
        EventGroup existing = eventGroupRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));


        if (!existing.getOwner().getId().equals(currentUser.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only edit your own groups");
        }



        if (bindingResult.hasErrors()) {
            throw new IllegalArgumentException("Validation failed");
        }

        existing.setName(dto.getName());
        existing.setDescription(dto.getDescription());

        return eventGroupRepository.save(existing);
    }
}
