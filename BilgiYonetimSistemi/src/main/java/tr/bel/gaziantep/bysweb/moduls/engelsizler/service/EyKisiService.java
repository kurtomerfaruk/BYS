package tr.bel.gaziantep.bysweb.moduls.engelsizler.service;

import jakarta.ejb.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import tr.bel.gaziantep.bysweb.core.enums.engelsizler.EnumEyAnketDurumu;
import tr.bel.gaziantep.bysweb.core.enums.engelsizler.EnumEyKullandigiCihaz;
import tr.bel.gaziantep.bysweb.core.enums.engelsizler.EnumEyMaddeKullanimi;
import tr.bel.gaziantep.bysweb.core.enums.genel.*;
import tr.bel.gaziantep.bysweb.core.service.AbstractService;
import tr.bel.gaziantep.bysweb.core.utils.Constants;
import tr.bel.gaziantep.bysweb.core.utils.DateUtil;
import tr.bel.gaziantep.bysweb.core.utils.Util;
import tr.bel.gaziantep.bysweb.moduls.engelsizler.entity.*;
import tr.bel.gaziantep.bysweb.moduls.genel.entity.*;
import tr.bel.gaziantep.bysweb.moduls.sistemyonetimi.entity.SyKullanici;
import tr.bel.gaziantep.bysweb.webservice.api.dto.PageResponse;
import tr.bel.gaziantep.bysweb.webservice.api.dto.engelsiz.EyCihazTeslimiDTO;
import tr.bel.gaziantep.bysweb.webservice.api.dto.engelsiz.EyKisiDTO;
import tr.bel.gaziantep.bysweb.webservice.api.dto.engelsiz.EyTalepDTO;

import java.io.Serial;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.0.0
 * @since 23.06.2025 11:35
 */
@Stateless
@TransactionManagement(TransactionManagementType.CONTAINER)
public class EyKisiService extends AbstractService<EyKisi> {

    @Serial
    private static final long serialVersionUID = -18582594192132522L;
    @PersistenceContext(unitName = Constants.UNIT_NAME)
    private EntityManager em;

    public EyKisiService() {
        super(EyKisi.class);
    }

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    public List<String> findByTcKimlikNoList(List<String> tcList) {
        return getEntityManager().createNamedQuery("EyKisi.findByKisiTcKimlikNoList", String.class).setParameter("tcList", tcList).getResultList();
    }

    public List<EyKisi> findByAddress(int recordCount) {
        Random random = new Random();
        int first = random.nextInt(recordCount);
        return getEntityManager().createNamedQuery("EyKisi.findByAdress", EyKisi.class).setFirstResult(first).setMaxResults(recordCount).getResultList();
    }

    public List<GnlKisi> getTcList(int recordCount) {
        return getEntityManager().createNamedQuery("EyKisi.getTcList", GnlKisi.class).setMaxResults(recordCount).getResultList();
    }

//    @TransactionAttribute(TransactionAttributeType.REQUIRED)
//    public void update(EyKisi eyKisi,
//                       List<EyEngelGrubu> engelGrubus,
//                       List<EnumGnlFaydalandigiHak> faydalandigiHakList,
//                       List<EnumEyMaddeKullanimi> maddeKullanimis,
//                       List<EnumGnlGelirKaynagi> aileninGelirKaynagis,
//                       List<EnumGnlYardimAlinanYerler> yardimAlinanYerlers,
//                       List<EnumGnlYardimTuru> yardimTurus,
//                       List<EnumEyKullandigiCihaz> kullandigiCihazs) {
//
//
//        eyKisi = processAllUpdates(eyKisi, engelGrubus, faydalandigiHakList, maddeKullanimis, aileninGelirKaynagis, yardimAlinanYerlers, yardimTurus, kullandigiCihazs);
//        if (eyKisi.getAnketDurumu().equals(EnumEyAnketDurumu.ANKET_YAPILDI) || eyKisi.getAnketDurumu().equals(EnumEyAnketDurumu.ANKET_YAPILMADI)) {
//            eyKisi.setAnketBaslangicTarihi(LocalDateTime.now());
//            eyKisi.setAnketBitisTarihi(LocalDateTime.now());
//        }
//        edit(eyKisi);
//    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void update(EyKisi eyKisi,
                       List<EyEngelGrubu> engelGrubus,
                       List<EnumGnlFaydalandigiHak> faydalandigiHakList,
                       List<EnumEyMaddeKullanimi> maddeKullanimis,
                       List<EnumGnlGelirKaynagi> aileninGelirKaynagis,
                       List<EnumGnlYardimAlinanYerler> yardimAlinanYerlers,
                       List<EnumGnlYardimTuru> yardimTurus,
                       List<EnumEyKullandigiCihaz> kullandigiCihazs,
                       List<GnlHastalik> hastalikList) {


        eyKisi = processAllUpdates(eyKisi, engelGrubus, faydalandigiHakList, maddeKullanimis, aileninGelirKaynagis, yardimAlinanYerlers, yardimTurus,
                kullandigiCihazs, hastalikList);
        if (eyKisi.getAnketDurumu().equals(EnumEyAnketDurumu.ANKET_YAPILDI) || eyKisi.getAnketDurumu().equals(EnumEyAnketDurumu.ANKET_YAPILMADI)) {
            eyKisi.setAnketBaslangicTarihi(LocalDateTime.now());
            eyKisi.setAnketBitisTarihi(LocalDateTime.now());
            SyKullanici kullanici = Util.getSyKullanici();
            assert kullanici != null;
            eyKisi.setAnketiYapanGnlpersonel(kullanici.getGnlPersonel());
        }
        if (eyKisi.getId() == null) {
            create(eyKisi);
        } else {
            edit(eyKisi);
        }

    }

    public EyKisi processAllUpdates(EyKisi eyKisi,
                                    List<EyEngelGrubu> engelGrubus,
                                    List<EnumGnlFaydalandigiHak> faydalandigiHakList,
                                    List<EnumEyMaddeKullanimi> maddeKullanimis,
                                    List<EnumGnlGelirKaynagi> aileninGelirKaynagis,
                                    List<EnumGnlYardimAlinanYerler> yardimAlinanYerlers,
                                    List<EnumGnlYardimTuru> yardimTurus,
                                    List<EnumEyKullandigiCihaz> kullandigiCihazs) {

        eyKisi = checkKisiEngelGrubu(eyKisi, engelGrubus);
        eyKisi = checkGnlKisiFaydalandigiHak(eyKisi, faydalandigiHakList);
        eyKisi = checkEyKisiMaddeKullanimi(eyKisi, maddeKullanimis);
        eyKisi = checkGnlKisiGelirKaynagi(eyKisi, aileninGelirKaynagis);
        eyKisi = checkGnlKisiYardimAlinanYerler(eyKisi, yardimAlinanYerlers);
        eyKisi = checkGnlKisiYardimTuru(eyKisi, yardimTurus);
        eyKisi = checkEyKisiKullandigiCihaz(eyKisi, kullandigiCihazs);
        return eyKisi;
    }

    public EyKisi processAllUpdates(EyKisi eyKisi,
                                    List<EyEngelGrubu> engelGrubus,
                                    List<EnumGnlFaydalandigiHak> faydalandigiHakList,
                                    List<EnumEyMaddeKullanimi> maddeKullanimis,
                                    List<EnumGnlGelirKaynagi> aileninGelirKaynagis,
                                    List<EnumGnlYardimAlinanYerler> yardimAlinanYerlers,
                                    List<EnumGnlYardimTuru> yardimTurus,
                                    List<EnumEyKullandigiCihaz> kullandigiCihazs,
                                    List<GnlHastalik> hastalikList) {

        eyKisi = checkKisiEngelGrubu(eyKisi, engelGrubus);
        eyKisi = checkGnlKisiFaydalandigiHak(eyKisi, faydalandigiHakList);
        eyKisi = checkEyKisiMaddeKullanimi(eyKisi, maddeKullanimis);
        eyKisi = checkGnlKisiGelirKaynagi(eyKisi, aileninGelirKaynagis);
        eyKisi = checkGnlKisiYardimAlinanYerler(eyKisi, yardimAlinanYerlers);
        eyKisi = checkGnlKisiYardimTuru(eyKisi, yardimTurus);
        eyKisi = checkEyKisiKullandigiCihaz(eyKisi, kullandigiCihazs);
        eyKisi = checkEyKisiHastalik(eyKisi, hastalikList);
        return eyKisi;
    }

    private EyKisi checkEyKisiHastalik(EyKisi eyKisi, List<GnlHastalik> hastalikList) {
        if (hastalikList == null || hastalikList.isEmpty()) {
            return eyKisi;
        }

        List<EyKisiHastalik> kisiHastalikList = eyKisi.getEyKisiHastalikList();
        Set<Integer> newGrubuIds = hastalikList.stream()
                .map(GnlHastalik::getId)
                .collect(Collectors.toSet());

        Map<Integer, EyKisiHastalik> existingMap = new HashMap<>();
        for (EyKisiHastalik keg : kisiHastalikList) {
            existingMap.put(keg.getGnlHastalik().getId(), keg);
            keg.setSecili(newGrubuIds.contains(keg.getGnlHastalik().getId()));
        }

        for (GnlHastalik hastalik : hastalikList) {
            if (!existingMap.containsKey(hastalik.getId())) {
                EyKisiHastalik newKeg = new EyKisiHastalik();
                newKeg.setEyKisi(eyKisi);
                newKeg.setGnlHastalik(hastalik);
                newKeg.setSecili(true);
                kisiHastalikList.add(newKeg);
            }
        }

        return eyKisi;
    }

    public EyKisi checkEyKisiEngelinOlusumu(EyKisi eyKisi, List<EyEngelinOlusumu> engelinOlusumuList) {
        if (engelinOlusumuList == null || engelinOlusumuList.isEmpty()) {
            return eyKisi;
        }

        List<EyKisiEngelinOlusumu> kisiEngelinOlusumuList = eyKisi.getEyKisiEngelinOlusumuList();
        Set<Integer> newGrubuIds = engelinOlusumuList.stream()
                .map(EyEngelinOlusumu::getId)
                .collect(Collectors.toSet());

        Map<Integer, EyKisiEngelinOlusumu> existingMap = new HashMap<>();
        for (EyKisiEngelinOlusumu keg : kisiEngelinOlusumuList) {
            existingMap.put(keg.getEyEngelinOlusumu().getId(), keg);
            keg.setSecili(newGrubuIds.contains(keg.getEyEngelinOlusumu().getId()));
        }

        for (EyEngelinOlusumu engelinOlusumu : engelinOlusumuList) {
            if (!existingMap.containsKey(engelinOlusumu.getId())) {
                EyKisiEngelinOlusumu newKeg = new EyKisiEngelinOlusumu();
                newKeg.setEyKisi(eyKisi);
                newKeg.setEyEngelinOlusumu(engelinOlusumu);
                newKeg.setSecili(true);
                kisiEngelinOlusumuList.add(newKeg);
            }
        }

        return eyKisi;
    }


    private EyKisi checkGnlKisiFaydalandigiHak(EyKisi eyKisi, List<EnumGnlFaydalandigiHak> faydalandigiHakList) {
        if (faydalandigiHakList == null || faydalandigiHakList.isEmpty()) {
            return eyKisi;
        }

        GnlKisi gnlKisi = eyKisi.getGnlKisi();
        List<GnlKisiFaydalandigiHaklar> existingHaklar = gnlKisi.getGnlKisiFaydalandigiHaklarList();

        Set<EnumGnlFaydalandigiHak> newHakSet = new HashSet<>(faydalandigiHakList);

        for (GnlKisiFaydalandigiHaklar hak : existingHaklar) {
            hak.setSecili(newHakSet.contains(hak.getTanim()));
        }

        Set<EnumGnlFaydalandigiHak> existingTanimSet = existingHaklar.stream()
                .map(GnlKisiFaydalandigiHaklar::getTanim)
                .collect(Collectors.toSet());

        for (EnumGnlFaydalandigiHak newHak : faydalandigiHakList) {
            if (!existingTanimSet.contains(newHak)) {
                GnlKisiFaydalandigiHaklar newEntity = new GnlKisiFaydalandigiHaklar();
                newEntity.setGnlKisi(gnlKisi);
                newEntity.setTanim(newHak);
                newEntity.setSecili(true);
                existingHaklar.add(newEntity);
            }
        }

        return eyKisi;
    }

    private EyKisi checkEyKisiMaddeKullanimi(EyKisi eyKisi, List<EnumEyMaddeKullanimi> maddeKullanimis) {
        if (maddeKullanimis == null || maddeKullanimis.isEmpty()) {
            return eyKisi;
        }

        List<EyKisiMaddeKullanimi> existingMaddeKullanimi = eyKisi.getEyKisiMaddeKullanimiList();

        Set<EnumEyMaddeKullanimi> newMaddeKullanimiSet = new HashSet<>(maddeKullanimis);

        for (EyKisiMaddeKullanimi hak : existingMaddeKullanimi) {
            hak.setSecili(newMaddeKullanimiSet.contains(hak.getTanim()));
        }

        Set<EnumEyMaddeKullanimi> existingTanimSet = existingMaddeKullanimi.stream()
                .map(EyKisiMaddeKullanimi::getTanim)
                .collect(Collectors.toSet());

        for (EnumEyMaddeKullanimi newHak : maddeKullanimis) {
            if (!existingTanimSet.contains(newHak)) {
                EyKisiMaddeKullanimi newEntity = new EyKisiMaddeKullanimi();
                newEntity.setEyKisi(eyKisi);
                newEntity.setTanim(newHak);
                newEntity.setSecili(true);
                existingMaddeKullanimi.add(newEntity);
            }
        }

        return eyKisi;
    }

    private EyKisi checkGnlKisiGelirKaynagi(EyKisi eyKisi, List<EnumGnlGelirKaynagi> aileninGelirKaynagis) {
        if (aileninGelirKaynagis == null || aileninGelirKaynagis.isEmpty()) {
            return eyKisi;
        }

        GnlKisi gnlKisi = eyKisi.getGnlKisi();
        List<GnlKisiGelirKaynagi> existingGelirKaynagi = gnlKisi.getGnlKisiGelirKaynagiList();

        Set<EnumGnlGelirKaynagi> newHakSet = new HashSet<>(aileninGelirKaynagis);

        for (GnlKisiGelirKaynagi hak : existingGelirKaynagi) {
            hak.setSecili(newHakSet.contains(hak.getTanim()));
        }

        Set<EnumGnlGelirKaynagi> existingTanimSet = existingGelirKaynagi.stream()
                .map(GnlKisiGelirKaynagi::getTanim)
                .collect(Collectors.toSet());

        for (EnumGnlGelirKaynagi newHak : aileninGelirKaynagis) {
            if (!existingTanimSet.contains(newHak)) {
                GnlKisiGelirKaynagi newEntity = new GnlKisiGelirKaynagi();
                newEntity.setGnlKisi(gnlKisi);
                newEntity.setTanim(newHak);
                newEntity.setSecili(true);
                existingGelirKaynagi.add(newEntity);
            }
        }

        return eyKisi;
    }

    private EyKisi checkGnlKisiYardimAlinanYerler(EyKisi eyKisi, List<EnumGnlYardimAlinanYerler> yardimAlinanYerlers) {
        if (yardimAlinanYerlers == null || yardimAlinanYerlers.isEmpty()) {
            return eyKisi;
        }

        GnlKisi gnlKisi = eyKisi.getGnlKisi();
        List<GnlKisiYardimAlinanYerler> existingGelirKaynagi = gnlKisi.getGnlKisiYardimAlinanYerlerList();

        Set<EnumGnlYardimAlinanYerler> newHakSet = new HashSet<>(yardimAlinanYerlers);

        for (GnlKisiYardimAlinanYerler hak : existingGelirKaynagi) {
            hak.setSecili(newHakSet.contains(hak.getTanim()));
        }

        Set<EnumGnlYardimAlinanYerler> existingTanimSet = existingGelirKaynagi.stream()
                .map(GnlKisiYardimAlinanYerler::getTanim)
                .collect(Collectors.toSet());

        for (EnumGnlYardimAlinanYerler newHak : yardimAlinanYerlers) {
            if (!existingTanimSet.contains(newHak)) {
                GnlKisiYardimAlinanYerler newEntity = new GnlKisiYardimAlinanYerler();
                newEntity.setGnlKisi(gnlKisi);
                newEntity.setTanim(newHak);
                newEntity.setSecili(true);
                existingGelirKaynagi.add(newEntity);
            }
        }

        return eyKisi;
    }

    private EyKisi checkGnlKisiYardimTuru(EyKisi eyKisi, List<EnumGnlYardimTuru> yardimTurus) {
        if (yardimTurus == null || yardimTurus.isEmpty()) {
            return eyKisi;
        }

        GnlKisi gnlKisi = eyKisi.getGnlKisi();
        List<GnlKisiAldigiYardimlar> existingGelirKaynagi = gnlKisi.getGnlKisiAldigiYardimlarList();

        Set<EnumGnlYardimTuru> newHakSet = new HashSet<>(yardimTurus);

        for (GnlKisiAldigiYardimlar hak : existingGelirKaynagi) {
            hak.setSecili(newHakSet.contains(hak.getTanim()));
        }

        Set<EnumGnlYardimTuru> existingTanimSet = existingGelirKaynagi.stream()
                .map(GnlKisiAldigiYardimlar::getTanim)
                .collect(Collectors.toSet());

        for (EnumGnlYardimTuru newHak : yardimTurus) {
            if (!existingTanimSet.contains(newHak)) {
                GnlKisiAldigiYardimlar newEntity = new GnlKisiAldigiYardimlar();
                newEntity.setGnlKisi(gnlKisi);
                newEntity.setTanim(newHak);
                newEntity.setSecili(true);
                existingGelirKaynagi.add(newEntity);
            }
        }

        return eyKisi;
    }

    private EyKisi checkEyKisiKullandigiCihaz(EyKisi eyKisi, List<EnumEyKullandigiCihaz> kullandigiCihazs) {
        if (kullandigiCihazs == null || kullandigiCihazs.isEmpty()) {
            return eyKisi;
        }

        List<EyKisiKullandigiCihaz> existingMaddeKullanimi = eyKisi.getEyKisiKullandigiCihazList();

        Set<EnumEyKullandigiCihaz> newMaddeKullanimiSet = new HashSet<>(kullandigiCihazs);

        for (EyKisiKullandigiCihaz hak : existingMaddeKullanimi) {
            hak.setSecili(newMaddeKullanimiSet.contains(hak.getTanim()));
        }

        Set<EnumEyKullandigiCihaz> existingTanimSet = existingMaddeKullanimi.stream()
                .map(EyKisiKullandigiCihaz::getTanim)
                .collect(Collectors.toSet());

        for (EnumEyKullandigiCihaz newHak : kullandigiCihazs) {
            if (!existingTanimSet.contains(newHak)) {
                EyKisiKullandigiCihaz newEntity = new EyKisiKullandigiCihaz();
                newEntity.setEyKisi(eyKisi);
                newEntity.setTanim(newHak);
                newEntity.setSecili(true);
                existingMaddeKullanimi.add(newEntity);
            }
        }

        return eyKisi;
    }

    public EyKisi checkKisiEngelGrubu(EyKisi eyKisi, List<EyEngelGrubu> engelGrubus) {
        if (engelGrubus == null || engelGrubus.isEmpty()) {
            return eyKisi;
        }

        List<EyKisiEngelGrubu> kisiEngelGrubuList = eyKisi.getEyKisiEngelGrubuList();
        Set<Integer> newGrubuIds = engelGrubus.stream()
                .map(EyEngelGrubu::getId)
                .collect(Collectors.toSet());

        Map<Integer, EyKisiEngelGrubu> existingMap = new HashMap<>();
        for (EyKisiEngelGrubu keg : kisiEngelGrubuList) {
            existingMap.put(keg.getEyEngelGrubu().getId(), keg);
            keg.setSecili(newGrubuIds.contains(keg.getEyEngelGrubu().getId()));
        }

        for (EyEngelGrubu newGrubu : engelGrubus) {
            if (!existingMap.containsKey(newGrubu.getId())) {
                EyKisiEngelGrubu newKeg = new EyKisiEngelGrubu();
                newKeg.setEyKisi(eyKisi);
                newKeg.setEyEngelGrubu(newGrubu);
                newKeg.setSecili(true);
                kisiEngelGrubuList.add(newKeg);
            }
        }

        return eyKisi;
    }

    public EyKisi findByTcKimlikNo(String tcKimlikNo) {
        return getEntityManager()
                .createNamedQuery("EyKisi.findByKisiTcKimlikNo", EyKisi.class)
                .setParameter("tcKimlikNo", tcKimlikNo)
                .getResultList()
                .stream()
                .findFirst()
                .orElse(null);
    }

    public EyKisi findByKisi(GnlKisi gnlKisi) {
        return getEntityManager()
                .createNamedQuery("EyKisi.findByKisi", EyKisi.class)
                .setParameter("gnlKisi", gnlKisi)
                .getResultList()
                .stream()
                .findFirst()
                .orElse(null);
    }

    public List<EyKisi> findByKisiList(GnlKisi kisi) {
        return getEntityManager()
                .createNamedQuery("EyKisi.findByKisi", EyKisi.class)
                .setParameter("gnlKisi", kisi)
                .getResultList();
    }

    public int getTotalDeadCount() {
        return ((Long) getEntityManager().createNamedQuery("EyKisi.getTotalDeadCount").getSingleResult()).intValue();
    }

    public int getTotalActiveCount() {
        return ((Long) getEntityManager().createNamedQuery("EyKisi.getTotalActiveCount").getSingleResult()).intValue();
    }

    public List<String> getAllCoordinates() {
        return getEntityManager().createNamedQuery("EyKisi.getAllCoordinates", String.class).getResultList();
    }

    public List<String> getAllCoordinates(EnumGnlCinsiyet cinsiyet, int yasBaslangic, int yasBitis, GnlIlce gnlIlce, GnlMahalle gnlMahalle,
                                          int engelOraniBaslangic, int engelOraniBitis, EyEngelGrubu eyEngelGrubu) {
//        LocalDate startDate =  DateUtil.addYear(-yasBitis).toLocalDate();
//        LocalDate endDate = DateUtil.addYear(-yasBaslangic).toLocalDate();
//        String inner = eyEngelGrubu == null ? "" : ".eykisiId";
//        String from = eyEngelGrubu == null ? "EyKisi" : "EyKisiEngelgrubu";
//        String sql = "SELECT e" + inner + ".gnlKisi.latLng " +
//                "FROM " + from + " e " +
//                "WHERE e" + inner + ".aktif=true " +
//                "AND e" + inner + ".gnlKisi.durum=tr.bel.gaziantep.bysweb.core.enums.genel.EnumGnlDurum.SAG " +
//                "AND e" + inner + ".gnlKisi.latLng IS NOT NULL " +
//                "AND (e" + inner + ".gnlKisi.dogumTarihi IS NOT NULL AND (e"+inner+".gnlKisi.dogumTarihi BETWEEN '"+startDate+"' AND '"+endDate+"')) " +
//                "AND (e" + inner + ".toplamVucutKayipOrani BETWEEN " + engelOraniBaslangic + " AND " + engelOraniBitis + ") ";
//        if (gnlIlce != null) {
//            sql += " AND e" + inner + ".gnlKisi.gnlIlce.id=" + gnlIlce.getId();
//        }
//        if (gnlMahalle != null) {
//            sql += " AND e" + inner + ".gnlKisi.gnlMahalle.id=" + gnlMahalle.getId();
//        }
//        if (cinsiyet != null) {
//            sql += " AND e" + inner + ".gnlKisi.cinsiyet=tr.bel.gaziantep.bysweb.core.enums.genel.EnumGnlCinsiyet." + cinsiyet;
//        }
//        if (eyEngelGrubu != null) {
//            sql += " AND e.eyEngelGrubu.id= " + eyEngelGrubu.getId();
//        }
//        return getEntityManager().createQuery(sql).getResultList();
        LocalDate startDate = DateUtil.addYear(-yasBitis).toLocalDate();
        LocalDate endDate = DateUtil.addYear(-yasBaslangic).toLocalDate();

        String inner = eyEngelGrubu == null ? "" : ".eykisiId";
        String from = eyEngelGrubu == null ? "EyKisi" : "EyKisiEngelgrubu";

        StringBuilder sql = new StringBuilder();
        sql.append("SELECT e").append(inner).append(".gnlKisi.latLng ")
                .append("FROM ").append(from).append(" e ")
                .append("WHERE e").append(inner).append(".aktif=true ")
                .append("AND e").append(inner).append(".gnlKisi.durum=tr.bel.gaziantep.bysweb.core.enums.genel.EnumGnlDurum.SAG ")
                .append("AND e").append(inner).append(".gnlKisi.latLng IS NOT NULL ")
                .append("AND e").append(inner).append(".gnlKisi.dogumTarihi IS NOT NULL ")
                .append("AND e").append(inner).append(".gnlKisi.dogumTarihi BETWEEN :startDate AND :endDate ")
                .append("AND e").append(inner).append(".toplamVucutKayipOrani BETWEEN :engelOraniBaslangic AND :engelOraniBitis ");

        if (gnlIlce != null) {
            sql.append(" AND e").append(inner).append(".gnlKisi.gnlIlce.id = :ilceId");
        }
        if (gnlMahalle != null) {
            sql.append(" AND e").append(inner).append(".gnlKisi.gnlMahalle.id = :mahalleId");
        }
        if (cinsiyet != null) {
            sql.append(" AND e").append(inner).append(".gnlKisi.cinsiyet = :cinsiyet");
        }
        if (eyEngelGrubu != null) {
            sql.append(" AND e.eyEngelGrubu.id = :eyEngelGrubuId");
        }

        var query = getEntityManager().createQuery(sql.toString(), String.class);
        query.setParameter("startDate", startDate);
        query.setParameter("endDate", endDate);
        query.setParameter("engelOraniBaslangic", engelOraniBaslangic);
        query.setParameter("engelOraniBitis", engelOraniBitis);

        if (gnlIlce != null) query.setParameter("ilceId", gnlIlce.getId());
        if (gnlMahalle != null) query.setParameter("mahalleId", gnlMahalle.getId());
        if (cinsiyet != null) query.setParameter("cinsiyet", cinsiyet);
        if (eyEngelGrubu != null) query.setParameter("eyEngelGrubuId", eyEngelGrubu.getId());

        return query.getResultList();
    }

//    @TransactionAttribute(TransactionAttributeType.REQUIRED)
//    public void update(EyKisi eyKisi,
//                       List<EyEngelGrubu> engelGrubus,
//                       List<EnumGnlFaydalandigiHak> faydalandigiHakList,
//                       List<EnumEyMaddeKullanimi> maddeKullanimis,
//                       List<EnumGnlGelirKaynagi> aileninGelirKaynagis,
//                       List<EnumGnlYardimAlinanYerler> yardimAlinanYerlers,
//                       List<EnumGnlYardimTuru> yardimTurus,
//                       List<EnumEyKullandigiCihaz> kullandigiCihazs) {

    /// /       eyKisi =  checkKisiEngelGrubu(eyKisi,engelGrubus);
    /// /       eyKisi = checkGnlKisiFaydalandigiHak(eyKisi,faydalandigiHakList);
//        updateKisiEngelGrubu(eyKisi, engelGrubus);
//        updateFaydalandigiHaklar(eyKisi, faydalandigiHakList);
//        edit(eyKisi);
//    }
//
//    private void updateKisiEngelGrubu(EyKisi eyKisi, List<EyEngelGrubu> engelGrubus) {
//        List<EyKisiEngelGrubu> eyKisiEngelgrubus = eyKisi.getEyKisiEngelGrubuList();
//        Map<Integer, EyKisiEngelGrubu> engelGrubuMap = eyKisiEngelgrubus.stream()
//                .collect(Collectors.toMap(
//                        x -> x.getEyEngelGrubu().getId(),
//                        x -> x
//                ));
//
//        engelGrubuMap.values().forEach(keg -> keg.setSecili(false));
//
//        engelGrubus.forEach(grubus -> {
//            EyKisiEngelGrubu keg = engelGrubuMap.computeIfAbsent(grubus.getId(), id -> {
//                EyKisiEngelGrubu newKeg = new EyKisiEngelGrubu();
//                newKeg.setEyKisi(eyKisi);
//                newKeg.setEyEngelGrubu(grubus);
//                eyKisiEngelgrubus.add(newKeg);
//                return newKeg;
//            });
//            keg.setSecili(true);
//        });
//
//        eyKisi.setEyKisiEngelGrubuList(eyKisiEngelgrubus);
//    }
//
//    private void updateFaydalandigiHaklar(EyKisi eyKisi, List<EnumGnlFaydalandigiHak> faydalandigiHakList) {
//        GnlKisi gnlKisi = eyKisi.getGnlKisi();
//        List<GnlKisiFaydalandigiHaklar> gnlKisiFaydalandigiHaklarList = gnlKisi.getGnlKisiFaydalandigiHaklarList();
//
//        Map<EnumGnlFaydalandigiHak, GnlKisiFaydalandigiHaklar> faydalandigiHaklarMap = gnlKisiFaydalandigiHaklarList.stream()
//                .collect(Collectors.toMap(
//                        GnlKisiFaydalandigiHaklar::getTanim,
//                        x -> x
//                ));
//
//        faydalandigiHaklarMap.values().forEach(keg -> keg.setSecili(false));
//
//        faydalandigiHakList.forEach(enumGnlFaydalandigiHak -> {
//            GnlKisiFaydalandigiHaklar haklar = faydalandigiHaklarMap.computeIfAbsent(enumGnlFaydalandigiHak, tanim -> {
//                GnlKisiFaydalandigiHaklar newHak = new GnlKisiFaydalandigiHaklar();
//                newHak.setGnlKisi(gnlKisi);
//                newHak.setTanim(tanim);
//                gnlKisiFaydalandigiHaklarList.add(newHak);
//                return newHak;
//            });
//            haklar.setSecili(true);
//        });
//
//        gnlKisi.setGnlKisiFaydalandigiHaklarList(gnlKisiFaydalandigiHaklarList);
//        eyKisi.setGnlKisi(gnlKisi);
//    }

//    private EyKisi checkGnlKisiFaydalandigiHak(EyKisi eyKisi, List<EnumGnlFaydalandigiHak> faydalandigiHakList) {
//        GnlKisi gnlKisi = eyKisi.getGnlKisi();
//        List<GnlKisiFaydalandigiHaklar> gnlKisiFaydalandigiHaklarList = gnlKisi.getGnlKisiFaydalandigiHaklarList();
//        Map<EnumGnlFaydalandigiHak, GnlKisiFaydalandigiHaklar> faydalandigiHaklarMap = gnlKisiFaydalandigiHaklarList.stream()
//                .collect(Collectors.toMap(
//                        GnlKisiFaydalandigiHaklar::getTanim,
//                        x -> x
//                ));
//
//        faydalandigiHaklarMap.values().forEach(keg -> keg.setSecili(false));
//
//        for (EnumGnlFaydalandigiHak enumGnlFaydalandigiHak : faydalandigiHakList) {
//            GnlKisiFaydalandigiHaklar gnlKisiFaydalandigiHaklar = faydalandigiHaklarMap.get(enumGnlFaydalandigiHak);
//
//            if (gnlKisiFaydalandigiHaklar == null) {
//                gnlKisiFaydalandigiHaklar = new GnlKisiFaydalandigiHaklar();
//                gnlKisiFaydalandigiHaklar.setGnlKisi(gnlKisi);
//                gnlKisiFaydalandigiHaklar.setTanim(enumGnlFaydalandigiHak);
//                faydalandigiHaklarMap.put(enumGnlFaydalandigiHak, gnlKisiFaydalandigiHaklar);
//                gnlKisiFaydalandigiHaklarList.add(gnlKisiFaydalandigiHaklar);
//            }
//            gnlKisiFaydalandigiHaklar.setSecili(true);
//        }
//
//        gnlKisi.setGnlKisiFaydalandigiHaklarList(gnlKisiFaydalandigiHaklarList);
//        eyKisi.setGnlKisi(gnlKisi);
//        return eyKisi;
//    }
//
//    public EyKisi checkKisiEngelGrubu(EyKisi eyKisi,List<EyEngelGrubu> engelGrubus) {
//        List<EyKisiEngelGrubu> eyKisiEngelgrubus = eyKisi.getEyKisiEngelGrubuList();
//        Map<Integer, EyKisiEngelGrubu> engelGrubuMap = eyKisiEngelgrubus.stream()
//                .collect(Collectors.toMap(
//                        x -> x.getEyEngelGrubu().getId(),
//                        x -> x
//                ));
//
//        engelGrubuMap.values().forEach(keg -> keg.setSecili(false));
//
//        for (EyEngelGrubu grubus : engelGrubus) {
//            EyKisiEngelGrubu keg = engelGrubuMap.get(grubus.getId());
//
//            if (keg == null) {
//                keg = new EyKisiEngelGrubu();
//                keg.setEyKisi(eyKisi);
//                keg.setEyEngelGrubu(grubus);
//                engelGrubuMap.put(grubus.getId(), keg);
//                eyKisiEngelgrubus.add(keg);
//            }
//            keg.setSecili(true);
//        }
//
//        eyKisi.setEyKisiEngelGrubuList(eyKisiEngelgrubus);
//        return eyKisi;
//    }
    public PageResponse<EyKisiDTO> findAll(int page, int size) {
        TypedQuery<EyKisi> query = em.createQuery(
                "SELECT p FROM EyKisi p " +
                        "WHERE p.aktif=true " +
                        "AND p.gnlKisi.durum=tr.bel.gaziantep.bysweb.core.enums.genel.EnumGnlDurum.SAG " +
                        "AND p.gnlKisi.aktif=true " +
                        "ORDER BY p.id",
                EyKisi.class);

        query.setFirstResult(page * size);
        query.setMaxResults(size);

        List<EyKisi> eyKisiList = query.getResultList();

        List<EyKisiDTO> content = new ArrayList<>();
        for (EyKisi eyKisi : eyKisiList) {
            EyKisiDTO dto = new EyKisiDTO();
            GnlKisi gnlKisi = eyKisi.getGnlKisi();
            dto.setTcKimlikNo(gnlKisi.getTcKimlikNo());
            dto.setDogumTarihi(gnlKisi.getDogumTarihi());
            dto.setAd(gnlKisi.getAd());
            dto.setSoyad(gnlKisi.getSoyad());
            dto.setDogumYeri(gnlKisi.getDogumYeri());
            dto.setIlce(gnlKisi.getGnlIlce() == null ? "-" : gnlKisi.getGnlIlce().getTanim());
            dto.setMahalle(gnlKisi.getGnlMahalle() == null ? "-" : gnlKisi.getGnlMahalle().getTanim());
            dto.setAdres(gnlKisi.getAdres());
            dto.setCinsiyet(gnlKisi.getCinsiyet().getDisplayValue());
            dto.setMedeniDurum(gnlKisi.getMedeniDurum().getDisplayValue());
            dto.setTelefon(gnlKisi.getTelefon());
            dto.setTelefon2(gnlKisi.getTelefon2());
            dto.setKoordinat(gnlKisi.getLatLng());
            dto.setEklemeTarihi(eyKisi.getEklemeTarihi());
            dto.setGuncellemeTarihi(eyKisi.getGuncellemeTarihi());

            List<EyTalepDTO> talepList = new ArrayList<>();
            for (EyTalep eyTalep : eyKisi.getEyTalepList()) {
                if (!eyTalep.isAktif()) continue;
                EyTalepDTO eyTalepDto = EyTalepDTO.builder()
                        .konu(eyTalep.getEyTalepKonu().getTanim())
                        .tarih(eyTalep.getTarih())
                        .talepTuru(eyTalep.getTalepTuru().getDisplayValue())
                        .talepTipi(eyTalep.getTalepTipi().getDisplayValue())
                        .durum(eyTalep.getDurum().getDisplayValue())
                        .durumAciklama(eyTalep.getDurumAciklama())
                        .aciklama(eyTalep.getAciklama())
                        .build();
                talepList.add(eyTalepDto);
            }
            dto.setTalep(talepList);

            List<String> engelGrubus = new ArrayList<>();
            for (EyKisiEngelGrubu eyKisiEngelGrubu : eyKisi.getEyKisiEngelGrubuList()) {
                if (!eyKisiEngelGrubu.isAktif() || !eyKisiEngelGrubu.isSecili()) continue;
                engelGrubus.add(eyKisiEngelGrubu.getEyEngelGrubu().getTanim());
            }
            dto.setEngelGrubu(engelGrubus);

            dto.setToplamVucutKayipOrani(eyKisi.getToplamVucutKayipOrani());

            List<String> maddeKullanimis = new ArrayList<>();
            for (EyKisiMaddeKullanimi maddeKullanimi : eyKisi.getEyKisiMaddeKullanimiList()) {
                if (!maddeKullanimi.isAktif() || !maddeKullanimi.isSecili()) continue;
                maddeKullanimis.add(maddeKullanimi.getTanim().getDisplayValue());
            }
            dto.setMaddeKullanimi(maddeKullanimis);

            List<EyAracCihazTeslimi> eyAracCihazTeslimiList = getEntityManager().createNamedQuery("EyAracCihazTeslimi.findByEyKisi",
                    EyAracCihazTeslimi.class).setParameter(
                    "eyKisi",
                    eyKisi).getResultList();
            List<EyCihazTeslimiDTO> cihazTeslimiList = new ArrayList<>();
            for (EyAracCihazTeslimi cihazTeslimi : eyAracCihazTeslimiList) {
                EyCihazTeslimiDTO cihazTeslimiDTO = EyCihazTeslimiDTO.builder()
                        .arac(cihazTeslimi.getEyArac().getTanim())
                        .aciklama(cihazTeslimi.getAciklama())
                        .verilisTarihi(cihazTeslimi.getVerilisTarihi())
                        .cihazDurumu(cihazTeslimi.getCihazDurum().getDisplayValue())
                        .geriAlimAciklamasi(cihazTeslimi.getGeriAlimAciklamasi())
                        .geriAlimTarihi(cihazTeslimi.getGeriAlimTarihi())
                        .build();
                cihazTeslimiList.add(cihazTeslimiDTO);
            }
            dto.setCihazTeslimi(cihazTeslimiList);

            content.add(dto);
        }

        Long total = em.createQuery(
                "SELECT COUNT(p) FROM EyKisi p " +
                        "WHERE p.aktif=true " +
                        "AND p.gnlKisi.durum=tr.bel.gaziantep.bysweb.core.enums.genel.EnumGnlDurum.SAG " +
                        "AND p.gnlKisi.aktif=true ",
                Long.class).getSingleResult();

        int totalPages = (int) Math.ceil((double) total / size);

        return new PageResponse<>(
                content,
                total,
                totalPages,
                page,
                size
        );
    }
}
