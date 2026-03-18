package zti.zti_projv1.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import zti.zti_projv1.model.EventGroup;
import zti.zti_projv1.model.Follow;
import zti.zti_projv1.model.User;
import zti.zti_projv1.repository.EventGroupRepository;
import zti.zti_projv1.repository.FollowRepository;
import zti.zti_projv1.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/api/follows")
public class FollowController {

    @Autowired
    private FollowRepository followRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventGroupRepository eventGroupRepository;

    // Get all groups followed by the current user
    @GetMapping
    public List<Follow> getFollowedGroups(Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();
        return followRepository.findByUser(user);
    }

    /**
     * Przełącza stan obserwacji na przeciwny.
     * @param groupId Identyfikator bloku
     * @param authentication
     * @return Status
     */
    @PostMapping("/{groupId}")
    public ResponseEntity<Map<String, Object>> toggleFollow(
            @PathVariable Long groupId,
            Authentication authentication) {

        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();
        EventGroup group = eventGroupRepository.findById(groupId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));

        boolean isFollowing = followRepository.existsByUserAndEventGroup(user, group);
        Map<String, Object> response = new HashMap<>();

        if (isFollowing) {
            Follow f = followRepository.findByUserAndEventGroup(user, group)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
            followRepository.delete(f);    // <— this is @Transactional under the hood
            response.put("following", false);
            response.put("message", "You have unfollowed " + group.getName());
        } else {
            // Follow
            Follow follow = new Follow();
            follow.setUser(user);
            follow.setEventGroup(group);
            follow.setFollowedAt(LocalDateTime.now());
            followRepository.save(follow);

            response.put("following", true);
            response.put("message", "You are now following " + group.getName());
        }

        return ResponseEntity.ok(response);
    }

    /**
     * Określa bierzący stan obserwacji (obserwuje/nie obserwuje)
     * @param groupId Identyfikator bloku
     * @param authentication
     * @return Stan obserwacji
     */
    @GetMapping("/{groupId}/status")
    public ResponseEntity<Map<String, Boolean>> getFollowStatus(
            @PathVariable Long groupId,
            Authentication authentication) {

        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();
        EventGroup group = eventGroupRepository.findById(groupId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));

        boolean isFollowing = followRepository.existsByUserAndEventGroup(user, group);

        Map<String, Boolean> response = new HashMap<>();
        response.put("following", isFollowing);

        return ResponseEntity.ok(response);
    }
}