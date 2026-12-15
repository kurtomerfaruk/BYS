package tr.bel.gaziantep.bysweb.moduls.ortezprotez.service;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import tr.bel.gaziantep.bysweb.core.service.AbstractService;
import tr.bel.gaziantep.bysweb.core.utils.Constants;
import tr.bel.gaziantep.bysweb.core.utils.StringUtil;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.entity.OrtFiyatTarifesi;

import java.io.Serial;
import java.util.List;

/**
 * Yillik ortez-protez fiyat tarifesi islemleri.
 * Tarife kaydi yil + aciklama ikilisiyle benzersizdir; ayni yil icinde
 * farkli aciklamali birden fazla tarife satiri bulunabilir.
 *
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.35.0
 * @since 15.12.2026 14:40
 */
@Stateless
public class OrtFiyatTarifesiService extends AbstractService<OrtFiyatTarifesi> {

    @Serial
    private static final long serialVersionUID = 5100418471128404341L;

    public OrtFiyatTarifesiService() {
        super(OrtFiyatTarifesi.class);
    }

    @PersistenceContext(unitName = Constants.UNIT_NAME)
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    /**
     * Yil ve aciklama ikilisine ait tarife kaydi. Excel aktariminda ayni yil
     * ve ayni aciklama ile kayit varsa yeni kayit olusturulmaz, fiyat guncellenir.
     */
    public OrtFiyatTarifesi findByYearAndDescription(Integer year, String description) {
        if (year == null) {
            return null;
        }
        String normalizedDescription = StringUtil.isBlank(description) ? null : description.trim();
        String jpql = "SELECT f FROM OrtFiyatTarifesi f WHERE f.aktif=true AND f.yil=:year AND "
                + (normalizedDescription == null ? "f.aciklama IS NULL" : "f.aciklama=:description")
                + " ORDER BY f.id";
        var query = em.createQuery(jpql, OrtFiyatTarifesi.class)
                .setParameter("year", year)
                .setMaxResults(1);
        if (normalizedDescription != null) {
            query.setParameter("description", normalizedDescription);
        }
        List<OrtFiyatTarifesi> result = query.getResultList();
        return result.isEmpty() ? null : result.get(0);
    }

    /**
     * Sistemde kayitli tum aktif tarife satirlari.
     */
    public List<OrtFiyatTarifesi> findAllActive() {
        return em.createQuery("SELECT f FROM OrtFiyatTarifesi f WHERE f.aktif=true", OrtFiyatTarifesi.class)
                .getResultList();
    }
}

