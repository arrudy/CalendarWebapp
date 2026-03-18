package zti.zti_projv1.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "groups")
@Data
@NoArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class EventGroup {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(length = 65536)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    @ToString.Exclude
    @JsonBackReference
    private User owner;

    @OneToMany(mappedBy = "group", cascade = {CascadeType.MERGE, CascadeType.REMOVE} )
    @ToString.Exclude
    @JsonManagedReference
    private List<Event> events = new ArrayList<>();

    @OneToMany(mappedBy = "eventGroup", cascade = CascadeType.ALL)
    @ToString.Exclude
    @JsonIgnore
    private List<Follow> followers = new ArrayList<>();

    // Helper method to add event and maintain bidirectional relationship
//    public void addEvent(Event event) {
//        events.add(event);
//        event.setGroup(this);
//    }
//
//    // Helper method to remove event and maintain bidirectional relationship
//    public void removeEvent(Event event) {
//        events.remove(event);
//        event.setGroup(null);
//    }

    // Helper method to maintain bidirectional relationship with owner
    public void setOwner(User owner) {
        // Only assign; don't try to remove this group from any previous owner's list
        this.owner = owner;
        // If you really need to keep the bidirectional add:
        if (owner != null && !owner.getGroups().contains(this)) {
            owner.getGroups().add(this);
        }
    }
}