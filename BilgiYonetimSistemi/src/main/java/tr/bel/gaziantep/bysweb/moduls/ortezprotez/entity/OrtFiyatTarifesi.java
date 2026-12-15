package tr.bel.gaziantep.bysweb.moduls.ortezprotez.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Nationalized;
import tr.bel.gaziantep.bysweb.core.entity.BaseEntity;

import java.io.Serial;

/**
 * Ortez-Protez fiyat tarifesi. Kayitlar yil + aciklama ikilisiyle benzersizdir;
 * ayni yil icinde farkli aciklamali birden fazla tarife satiri bulunabilir.
 * Excel aktariminda yil ve aciklama ayni olan kaydin yalnizca fiyati guncellenir.
 *
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.35.0
 * @since 15.12.2026 14:40
 */
@Getter
@Setter
@Entity
@Table(name = "ORTFIYAT_TARIFESI")
public class OrtFiyatTarifesi extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1600724290629250023L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID", nullable = false)
    private Integer id;

    @Column(name = "YIL")
    private Integer yil;

    @Size(max = 2000)
    @Nationalized
    @Column(name = "ACIKLAMA", length = 2000)
    private String aciklama;

    @Size(max = 100)
    @Nationalized
    @NotNull
    @Column(name = "FIYAT", nullable = false, length = 100)
    private String fiyat;

    @Override
    public int hashCode() {
        int hash = 0;
        hash += (id != null ? id.hashCode() : 0);
        return hash;
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof OrtFiyatTarifesi other)) {
            return false;
        }
        return (this.id != null || other.id == null) && (this.id == null || this.id.equals(other.id));
    }
}