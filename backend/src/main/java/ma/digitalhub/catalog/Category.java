package ma.digitalhub.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import ma.digitalhub.shared.domain.BaseEntity;

import java.math.BigDecimal;

@Entity
@Table(name = "categories")
@Getter
@Setter
public class Category extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Category parent;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String name;

    @Column
    private String description;

    /** Platform commission for this category — configurable, NOT hardcoded (ADR-010). */
    @Column(name = "commission_rate_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal commissionRatePct = new BigDecimal("15.00");

    @Column(nullable = false)
    private int position = 0;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;
}
