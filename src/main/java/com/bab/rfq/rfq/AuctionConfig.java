package com.bab.rfq.rfq;

import jakarta.persistence.*;

import java.util.EnumSet;
import java.util.Set;

@Entity
@Table(name = "auction_configs")
public class AuctionConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rfq_id", nullable = false, unique = true)
    private Rfq rfq;

    @Column(name = "trigger_window_minutes", nullable = false)
    private int triggerWindowMinutes;

    @Column(name = "extension_duration_minutes", nullable = false)
    private int extensionDurationMinutes;

    @ElementCollection(fetch = FetchType.EAGER, targetClass = TriggerType.class)
    @CollectionTable(
            name = "auction_config_triggers",
            joinColumns = @JoinColumn(name = "auction_config_id")
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "trigger_type", length = 32, nullable = false)
    private Set<TriggerType> triggerTypes = EnumSet.noneOf(TriggerType.class);

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Rfq getRfq() { return rfq; }
    public void setRfq(Rfq rfq) { this.rfq = rfq; }
    public int getTriggerWindowMinutes() { return triggerWindowMinutes; }
    public void setTriggerWindowMinutes(int v) { this.triggerWindowMinutes = v; }
    public int getExtensionDurationMinutes() { return extensionDurationMinutes; }
    public void setExtensionDurationMinutes(int v) { this.extensionDurationMinutes = v; }
    public Set<TriggerType> getTriggerTypes() { return triggerTypes; }
    public void setTriggerTypes(Set<TriggerType> v) { this.triggerTypes = v; }
}
