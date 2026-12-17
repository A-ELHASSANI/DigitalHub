package ma.digitalhub.identity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Fixed-ID role rows (10/20/30) seeded by Flyway — IDs are stable by design.
 */
@Entity
@Table(name = "roles")
@Getter
@Setter
public class Role {

    @Id
    private Short id;

    @Column(nullable = false, unique = true)
    @Enumerated(EnumType.STRING)
    private RoleName name;

    @Column
    private String description;

    public Role() {
    }

    public Role(short id, RoleName name, String description) {
        this.id = id;
        this.name = name;
        this.description = description;
    }
}
