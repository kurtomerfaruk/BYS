package tr.bel.gaziantep.bysweb.moduls.genel.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Nationalized;
import tr.bel.gaziantep.bysweb.core.entity.BaseEntity;
import tr.bel.gaziantep.bysweb.core.enums.genel.EnumGnlCalismaDurumu;
import tr.bel.gaziantep.bysweb.core.enums.genel.EnumGnlDurum;
import tr.bel.gaziantep.bysweb.core.enums.genel.EnumGnlEbeveynDurumu;

import java.io.Serial;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.31.0
 * @since 1.12.2026 12:52
 */
@Getter
@Setter
@Entity
@Table(name = "GNLKISI_AILE_BILGI")
public class GnlKisiAileBilgi extends BaseEntity {

    @Serial
    private static final long serialVersionUID = -7518562785217490916L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID", nullable = false)
    private Integer id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "GNLKISI_ID", nullable = false)
    private GnlKisi gnlKisi;

    @Enumerated(EnumType.STRING)
    @Column(name = "ANNE_DURUM")
    private EnumGnlDurum anneDurum;

    @Enumerated(EnumType.STRING)
    @Column(name = "ANNE_CALISMA_DURUMU")
    private EnumGnlCalismaDurumu anneCalismaDurumu;

    @Enumerated(EnumType.STRING)
    @Column(name = "BABA_DURUM")
    private EnumGnlDurum babaDurum;

    @Enumerated(EnumType.STRING)
    @Column(name = "BABA_CALISMA_DURUMU")
    private EnumGnlCalismaDurumu babaCalismaDurumu;

    @Enumerated(EnumType.STRING)
    @Column(name = "COCUK_CALISMA_DURUMU")
    private EnumGnlCalismaDurumu cocukCalismaDurumu;

    @Nationalized
    @Lob
    @Column(name = "COCUK_CALISMA_DURUMU_ACIKLAMA")
    private String cocukCalismaDurumuAciklama;

    @Enumerated(EnumType.STRING)
    @Column(name = "EBEVEYN_DURUMU")
    private EnumGnlEbeveynDurumu ebeveynDurumu;

    @Override
    public int hashCode() {
        int hash = 0;
        hash += (id != null ? id.hashCode() : 0);
        return hash;
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof GnlKisiAileBilgi other)) {
            return false;
        }
        return (this.id != null || other.id == null) && (this.id == null || this.id.equals(other.id));
    }
}