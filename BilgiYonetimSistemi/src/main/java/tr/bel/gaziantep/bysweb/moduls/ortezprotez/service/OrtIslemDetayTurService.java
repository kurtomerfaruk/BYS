package tr.bel.gaziantep.bysweb.moduls.ortezprotez.service;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import tr.bel.gaziantep.bysweb.core.enums.ortezprotez.EnumOrtTalepIslemTur;
import tr.bel.gaziantep.bysweb.core.service.AbstractService;
import tr.bel.gaziantep.bysweb.core.utils.Constants;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.entity.OrtIslemDetayTur;

import java.io.Serial;
import java.util.List;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.34.0
 * @since 15.12.2026 09:57
 */
@Stateless
public class OrtIslemDetayTurService extends AbstractService<OrtIslemDetayTur> {

    @Serial
    private static final long serialVersionUID = -3320006224771519807L;

    public OrtIslemDetayTurService() {
        super(OrtIslemDetayTur.class);
    }

    @PersistenceContext(unitName = Constants.UNIT_NAME)
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    public List<OrtIslemDetayTur> findByIslemTur(EnumOrtTalepIslemTur talepIslemTur) {
        return getEntityManager().createQuery("SELECT d FROM OrtIslemDetayTur d WHERE d.aktif=true AND d.islemTur=:islemTur", OrtIslemDetayTur.class)
                .setParameter("islemTur", talepIslemTur)
                .getResultList();
    }
}
