package tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.service;

import jakarta.ejb.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import tr.bel.gaziantep.bysweb.core.service.AbstractService;
import tr.bel.gaziantep.bysweb.core.utils.Constants;
import tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.entity.PkDersNot;
import tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.entity.PkDersNotHasta;
import tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.entity.PkHasta;

import java.io.Serial;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.35.0
 * @since 16.12.2026 10:43
 */
@Stateless
@TransactionManagement(TransactionManagementType.CONTAINER)
public class PkDersNotService extends AbstractService<PkDersNot> {

    @Serial
    private static final long serialVersionUID = 1124250978483316030L;

    public PkDersNotService() {
        super(PkDersNot.class);
    }

    @PersistenceContext(unitName = Constants.UNIT_NAME)
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void update(PkDersNot dersNot, List<PkHasta> hastaList) {
        dersNot = checkPkHasta(dersNot, hastaList);
        edit(dersNot);
    }

    private PkDersNot checkPkHasta(PkDersNot dersNot, List<PkHasta> hastaList) {
        if (hastaList == null || hastaList.isEmpty()) {
            return dersNot;
        }

        List<PkDersNotHasta> dersNotHastaList = dersNot.getPkDersNotHastaList();
        Set<Integer> newGrubuIds = hastaList.stream()
                .map(PkHasta::getId)
                .collect(Collectors.toSet());

        Map<Integer, PkDersNotHasta> existingMap = new HashMap<>();
        for (PkDersNotHasta gth : dersNotHastaList) {
            existingMap.put(gth.getPkHasta().getId(), gth);
            gth.setSecili(newGrubuIds.contains(gth.getPkHasta().getId()));
        }

        for (PkHasta hasta : hastaList) {
            if (!existingMap.containsKey(hasta.getId())) {
                PkDersNotHasta newGrupTerapiHasta = new PkDersNotHasta();
                newGrupTerapiHasta.setPkDersNot(dersNot);
                newGrupTerapiHasta.setPkHasta(hasta);
                newGrupTerapiHasta.setSecili(true);
                dersNotHastaList.add(newGrupTerapiHasta);
            }
        }

        return dersNot;
    }
}
