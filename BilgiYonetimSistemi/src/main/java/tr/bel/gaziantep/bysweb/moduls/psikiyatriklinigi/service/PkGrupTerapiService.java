package tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.service;

import jakarta.ejb.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import tr.bel.gaziantep.bysweb.core.service.AbstractService;
import tr.bel.gaziantep.bysweb.core.utils.Constants;
import tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.entity.*;

import java.io.Serial;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.35.0
 * @since 16.12.2026 08:09
 */
@Stateless
@TransactionManagement(TransactionManagementType.CONTAINER)
public class PkGrupTerapiService extends AbstractService<PkGrupTerapi> {

    @Serial
    private static final long serialVersionUID = 1298014248078133414L;

    public PkGrupTerapiService() {
        super(PkGrupTerapi.class);
    }

    @PersistenceContext(unitName = Constants.UNIT_NAME)
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void update(PkGrupTerapi grupTerapi, List<PkHasta> hastaList, List<PkPersonel> personelList) {
        grupTerapi = checkPkHasta(grupTerapi, hastaList);
        grupTerapi = checkPkPersonel(grupTerapi, personelList);
        edit(grupTerapi);
    }

    private PkGrupTerapi checkPkHasta(PkGrupTerapi grupTerapi, List<PkHasta> hastaList) {
        if (hastaList == null || hastaList.isEmpty()) {
            return grupTerapi;
        }

        List<PkGrupTerapiHasta> grupTerapiHastaList = grupTerapi.getPkGrupTerapiHastaList();
        Set<Integer> newGrubuIds = hastaList.stream()
                .map(PkHasta::getId)
                .collect(Collectors.toSet());

        Map<Integer, PkGrupTerapiHasta> existingMap = new HashMap<>();
        for (PkGrupTerapiHasta gth : grupTerapiHastaList) {
            existingMap.put(gth.getPkHasta().getId(), gth);
            gth.setSecili(newGrubuIds.contains(gth.getPkHasta().getId()));
        }

        for (PkHasta hasta : hastaList) {
            if (!existingMap.containsKey(hasta.getId())) {
                PkGrupTerapiHasta newGrupTerapiHasta = new PkGrupTerapiHasta();
                newGrupTerapiHasta.setPkGrupTerapi(grupTerapi);
                newGrupTerapiHasta.setPkHasta(hasta);
                newGrupTerapiHasta.setSecili(true);
                grupTerapiHastaList.add(newGrupTerapiHasta);
            }
        }

        return grupTerapi;
    }

    private PkGrupTerapi checkPkPersonel(PkGrupTerapi grupTerapi, List<PkPersonel> personelList) {
        if (personelList == null || personelList.isEmpty()) {
            return grupTerapi;
        }

        List<PkGrupTerapiPersonel> grupTerapiPersonelList = grupTerapi.getPkGrupTerapiPersonelList();
        Set<Integer> newGrubuIds = personelList.stream()
                .map(PkPersonel::getId)
                .collect(Collectors.toSet());

        Map<Integer, PkGrupTerapiPersonel> existingMap = new HashMap<>();
        for (PkGrupTerapiPersonel gth : grupTerapiPersonelList) {
            existingMap.put(gth.getPkPersonel().getId(), gth);
            gth.setSecili(newGrubuIds.contains(gth.getPkPersonel().getId()));
        }

        for (PkPersonel personel : personelList) {
            if (!existingMap.containsKey(personel.getId())) {
                PkGrupTerapiPersonel newGrupTerapiHasta = new PkGrupTerapiPersonel();
                newGrupTerapiHasta.setPkGrupTerapi(grupTerapi);
                newGrupTerapiHasta.setPkPersonel(personel);
                newGrupTerapiHasta.setSecili(true);
                grupTerapiPersonelList.add(newGrupTerapiHasta);
            }
        }

        return grupTerapi;
    }
}
