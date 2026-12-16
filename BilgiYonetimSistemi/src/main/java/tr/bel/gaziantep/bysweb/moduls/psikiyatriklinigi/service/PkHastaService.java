package tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.service;

import jakarta.ejb.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.Size;
import org.apache.commons.lang3.StringUtils;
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
 * @version 1.23.0
 * @since 22.09.2026 14:20
 */
@Stateless
@TransactionManagement(TransactionManagementType.CONTAINER)
public class PkHastaService extends AbstractService<PkHasta> {

    @Serial
    private static final long serialVersionUID = -8365947549596330975L;

    public PkHastaService() {
        super(PkHasta.class);
    }

    @PersistenceContext(unitName = Constants.UNIT_NAME)
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    public PkHasta findByTcKimlikNo(@Size(max = 11) String tcKimlikNo) {
        return getEntityManager()
                .createNamedQuery("PkHasta.findByKisiTcKimlikNo", PkHasta.class)
                .setParameter("tcKimlikNo", tcKimlikNo)
                .getResultList()
                .stream()
                .findFirst()
                .orElse(null);
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void update(PkHasta pkHasta, List<PkMadde> maddeList,
                       List<String> maddeKullananBireyler,
                       List<String> alkolKullananBireyler,
                       List<PkAileDurum> aileDurumList,
                       List<PkKesiIzi> kesiIziList,
                       List<PkSuc> sucList) {

        pkHasta = processAllUpdates(pkHasta, maddeList, maddeKullananBireyler, alkolKullananBireyler, aileDurumList, kesiIziList, sucList);
        edit(pkHasta);
    }

    public PkHasta processAllUpdates(PkHasta pkHasta,
                                     List<PkMadde> maddeList,
                                     List<String> maddeKullananBireyler,
                                     List<String> alkolKullananBireyler,
                                     List<PkAileDurum> aileDurumList,
                                     List<PkKesiIzi> kesiIziList,
                                     List<PkSuc> sucList) {

        pkHasta = checkPkMadde(pkHasta, maddeList);
        pkHasta = checkPkAileDurum(pkHasta, aileDurumList);
        pkHasta = checkPkKesiIzi(pkHasta, kesiIziList);
        pkHasta = checkPkSuc(pkHasta, sucList);
        pkHasta.setAiledeMaddeKullanimiOlanBireyler(StringUtils.join(maddeKullananBireyler, "|"));
        pkHasta.setAiledeAlkolKullanimiOlanBirey(StringUtils.join(alkolKullananBireyler, "|"));
        return pkHasta;
    }

    private PkHasta checkPkMadde(PkHasta pkHasta, List<PkMadde> maddeList) {
        if (maddeList == null || maddeList.isEmpty()) {
            return pkHasta;
        }

        List<PkHastaMaddeKullanimi> maddeKullanimiList = pkHasta.getPkHastaMaddeKullanimiList();
        Set<Integer> newGrubuIds = maddeList.stream()
                .map(PkMadde::getId)
                .collect(Collectors.toSet());

        Map<Integer, PkHastaMaddeKullanimi> existingMap = new HashMap<>();
        for (PkHastaMaddeKullanimi keg : maddeKullanimiList) {
            existingMap.put(keg.getPkMadde().getId(), keg);
            keg.setSecili(newGrubuIds.contains(keg.getPkMadde().getId()));
        }

        for (PkMadde newGrubu : maddeList) {
            if (!existingMap.containsKey(newGrubu.getId())) {
                PkHastaMaddeKullanimi newKeg = new PkHastaMaddeKullanimi();
                newKeg.setPkHasta(pkHasta);
                newKeg.setPkMadde(newGrubu);
                newKeg.setSecili(true);
                maddeKullanimiList.add(newKeg);
            }
        }

        return pkHasta;
    }

    private PkHasta checkPkAileDurum(PkHasta pkHasta, List<PkAileDurum> aileDurumList) {
        if (aileDurumList == null || aileDurumList.isEmpty()) {
            return pkHasta;
        }

        List<PkHastaAileDurum> hastaAileDurumList = pkHasta.getPkHastaAileDurumList();
        Set<Integer> newGrubuIds = aileDurumList.stream()
                .map(PkAileDurum::getId)
                .collect(Collectors.toSet());

        Map<Integer, PkHastaAileDurum> existingMap = new HashMap<>();
        for (PkHastaAileDurum keg : hastaAileDurumList) {
            existingMap.put(keg.getPkAileDurum().getId(), keg);
            keg.setSecili(newGrubuIds.contains(keg.getPkAileDurum().getId()));
        }

        for (PkAileDurum newGrubu : aileDurumList) {
            if (!existingMap.containsKey(newGrubu.getId())) {
                PkHastaAileDurum newKeg = new PkHastaAileDurum();
                newKeg.setPkHasta(pkHasta);
                newKeg.setPkAileDurum(newGrubu);
                newKeg.setSecili(true);
                hastaAileDurumList.add(newKeg);
            }
        }

        return pkHasta;
    }

    private PkHasta checkPkKesiIzi(PkHasta pkHasta, List<PkKesiIzi> kesiIziList) {
        if (kesiIziList == null || kesiIziList.isEmpty()) {
            return pkHasta;
        }

        List<PkHastaKesiIzi> hastaKesiIziList = pkHasta.getPkHastaKesiIziList();
        Set<Integer> newGrubuIds = kesiIziList.stream()
                .map(PkKesiIzi::getId)
                .collect(Collectors.toSet());

        Map<Integer, PkHastaKesiIzi> existingMap = new HashMap<>();
        for (PkHastaKesiIzi keg : hastaKesiIziList) {
            existingMap.put(keg.getPkKesiIzi().getId(), keg);
            keg.setSecili(newGrubuIds.contains(keg.getPkKesiIzi().getId()));
        }

        for (PkKesiIzi newGrubu : kesiIziList) {
            if (!existingMap.containsKey(newGrubu.getId())) {
                PkHastaKesiIzi newKeg = new PkHastaKesiIzi();
                newKeg.setPkHasta(pkHasta);
                newKeg.setPkKesiIzi(newGrubu);
                newKeg.setSecili(true);
                hastaKesiIziList.add(newKeg);
            }
        }

        return pkHasta;
    }

    private PkHasta checkPkSuc(PkHasta pkHasta, List<PkSuc> sucList) {
        if (sucList == null || sucList.isEmpty()) {
            return pkHasta;
        }

        List<PkHastaSuc> pkHastaSucList = pkHasta.getPkHastaSucList();
        Set<Integer> newGrubuIds = sucList.stream()
                .map(PkSuc::getId)
                .collect(Collectors.toSet());

        Map<Integer, PkHastaSuc> existingMap = new HashMap<>();
        for (PkHastaSuc pkHastaSuc : pkHastaSucList) {
            existingMap.put(pkHastaSuc.getPkSuc().getId(), pkHastaSuc);
            pkHastaSuc.setSecili(newGrubuIds.contains(pkHastaSuc.getPkSuc().getId()));
        }

        for (PkSuc newGrubu : sucList) {
            if (!existingMap.containsKey(newGrubu.getId())) {
                PkHastaSuc pkHastaSuc = new PkHastaSuc();
                pkHastaSuc.setPkHasta(pkHasta);
                pkHastaSuc.setPkSuc(newGrubu);
                pkHastaSuc.setSecili(true);
                pkHastaSucList.add(pkHastaSuc);
            }
        }

        return pkHasta;
    }
}
