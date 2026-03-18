package zti.zti_projv1.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "account", schema = "public")
public class User {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, unique = true, length = 128)
    private String username;
    
    @Column(nullable = false, length = 1024)
    @JsonIgnore
    private String password;

    @OneToMany(mappedBy = "owner", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude
    @JsonManagedReference
    private List<EventGroup> groups = new ArrayList<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude
    @JsonIgnore
    private List<Follow> followedGroups = new ArrayList<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude
    @JsonIgnore
    private List<Notification> notifications = new ArrayList<>();

//    // Helper method to add a group and maintain bidirectional relationship
//    public void addGroup(EventGroup group) {
//        groups.add(group);
//        group.setOwner(this);
//    }
//
//    // Helper method to remove a group and maintain bidirectional relationship
//    public void removeGroup(EventGroup group) {
//        groups.remove(group);
//        group.setOwner(null);
//    }
//
//    // Helper method to follow a group
//    public UserEventGroup followGroup(EventGroup group) {
//        // Check if already following
//        for (UserEventGroup ueg : followedGroups) {
//            if (ueg.getEventGroup().equals(group)) {
//                return ueg; // Already following
//            }
//        }
//
//        // Create new relationship
//        UserEventGroup userEventGroup = new UserEventGroup();
//        userEventGroup.setUser(this);
//        userEventGroup.setEventGroup(group);
//        return userEventGroup;
//    }
//
//    // Helper method to unfollow a group
//    public void unfollowGroup(EventGroup group) {
//        followedGroups.removeIf(ueg -> ueg.getEventGroup().equals(group));
//    }
}