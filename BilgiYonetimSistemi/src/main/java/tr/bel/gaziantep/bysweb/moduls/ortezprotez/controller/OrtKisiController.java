package tr.bel.gaziantep.bysweb.moduls.ortezprotez.controller;

import jakarta.faces.event.ActionEvent;
import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.primefaces.PrimeFaces;
import org.primefaces.event.SelectEvent;
import tr.bel.gaziantep.bysweb.core.controller.AbstractKisiController;
import tr.bel.gaziantep.bysweb.core.enums.bys.EnumModul;
import tr.bel.gaziantep.bysweb.core.enums.genel.EnumGnlGelirKaynagi;
import tr.bel.gaziantep.bysweb.core.enums.genel.EnumGnlYakinlikDerecesi;
import tr.bel.gaziantep.bysweb.core.enums.genel.EnumGnlYardimAlinanYerler;
import tr.bel.gaziantep.bysweb.core.enums.genel.EnumGnlYardimTuru;
import tr.bel.gaziantep.bysweb.core.enums.ortezprotez.EnumOrtCihazTur;
import tr.bel.gaziantep.bysweb.core.enums.sistemyonetimi.EnumSyFiltreAnahtari;
import tr.bel.gaziantep.bysweb.core.service.FilterOptionService;
import tr.bel.gaziantep.bysweb.core.utils.*;
import tr.bel.gaziantep.bysweb.moduls.engelsizler.entity.EyEngelGrubu;
import tr.bel.gaziantep.bysweb.moduls.engelsizler.entity.EyEngelinOlusumu;
import tr.bel.gaziantep.bysweb.moduls.engelsizler.entity.EyKisi;
import tr.bel.gaziantep.bysweb.moduls.engelsizler.entity.EyKisiEngelinOlusumu;
import tr.bel.gaziantep.bysweb.moduls.engelsizler.service.EyKisiEngelGrubuService;
import tr.bel.gaziantep.bysweb.moduls.engelsizler.service.EyKisiService;
import tr.bel.gaziantep.bysweb.moduls.genel.entity.*;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.entity.OrtCihaz;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.entity.OrtKisi;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.entity.OrtKisiKullandigiCihaz;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.service.OrtKisiService;

import java.io.Serial;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.30.0
 * @since 24.11.2026 11:41
 */
@Named
@ViewScoped
@Slf4j
public class OrtKisiController extends AbstractKisiController<OrtKisi> {

    @Serial
    private static final long serialVersionUID = 1669461090844928292L;

    @Inject
    private OrtKisiService service;
    @Inject
    private EyKisiService eyKisiService;
    @Inject
    private EyKisiEngelGrubuService eyKisiEngelGrubuService;
    @Inject
    private FilterOptionService filterOptionService;

    @Getter
    @Setter
    private List<EyEngelGrubu> eyEngelGrubus = new ArrayList<>();
    @Getter
    @Setter
    private EyKisi eyKisi;
    @Getter
    @Setter
    private List<OrtCihaz> ortezCihazList;
    @Getter
    @Setter
    private List<OrtCihaz> protezCihazList;
    @Getter
    @Setter
    private List<EyEngelinOlusumu> engelinOlusumuList;
    @Getter
    @Setter
    private boolean sehirDisi;
    @Getter
    @Setter
    private List<EnumGnlYakinlikDerecesi> yakinlikDerecesiList;
    @Getter
    @Setter
    private List<EnumGnlGelirKaynagi> aileninGelirKaynagis;
    @Getter
    @Setter
    private List<EnumGnlYardimAlinanYerler> yardimAlinanYerlers;
    @Getter
    @Setter
    private List<EnumGnlYardimTuru> yardimTurus;
//    @Getter
//    @Setter
//    private List<OrtProtezAmputeSeviye> amputeSeviyeList;

    public OrtKisiController() {
        super(OrtKisi.class);
    }

    public List<SelectItem> getFilterOptions(EnumSyFiltreAnahtari key) {
        switch (key) {
            case ILCE -> {
                return filterOptionService.getGnlIlces();
            }
            case IL -> {
                return filterOptionService.getGnlIls();
            }
            default -> {
                return Collections.emptyList();
            }
        }

    }

    @Override
    public OrtKisi prepareCreate(ActionEvent event) {
        OrtKisi newItem = super.prepareCreate(event);
        GnlKisi kisi = GnlKisi.builder()
                .kayitTarihi(LocalDate.now())
                .gnlIl(new GnlIl())
                .gnlIlce(new GnlIlce())
                .gnlMahalle(new GnlMahalle())
                .kisiAileBilgi(new GnlKisiAileBilgi())
                .eklemeYeri(EnumModul.ORTEZ_PROTEZ).build();
//        GnlKisiAileBilgi aileBilgi = new GnlKisiAileBilgi();
//        aileBilgi.setGnlKisi(kisi);
//        kisi.setKisiAileBilgi(aileBilgi);
        newItem.setGnlKisi(kisi);
        clearList();
        return newItem;
    }

    public void hastaSecKapat(OrtKisi ortHasta) {
        PrimeFaces.current().dialog().closeDynamic(ortHasta);
    }

    public void onRowDblSelect(SelectEvent<OrtKisi> event) {
        OrtKisi ortHasta = event.getObject();
        hastaSecKapat(ortHasta);
    }

    public void getTcKimlik() {
        fetchTcKimlik(
                OrtKisi::getGnlKisi,
                OrtKisi::setGnlKisi,
                EnumModul.ORTEZ_PROTEZ
        );

        sehirDisi = this.getSelected().getGnlKisi().getGnlIl() == null || this.getSelected().getGnlKisi().getGnlIl().getId() != 27;

        getDisabledInfo();
    }

    public void getDisabledInfo() {
        if (this.getSelected() != null && this.getSelected().getGnlKisi() != null) {
            clearList();
            try {
                eyEngelGrubus = new ArrayList<>();

                if (!StringUtil.isBlank(this.getSelected().getGnlKisi().getTcKimlikNo())) {
                    eyKisi = eyKisiService.findByTcKimlikNo(this.getSelected().getGnlKisi().getTcKimlikNo());

                    if (eyKisi != null) {
                        eyEngelGrubus = eyKisiEngelGrubuService.getEyEngelGrubuByEyKisi(eyKisi);
                        this.getSelected().setEngelli(!eyEngelGrubus.isEmpty());
                        this.getSelected().setEngelli(true);

                        engelinOlusumuList = Function.filterAndCollect(eyKisi.getEyKisiEngelinOlusumuList(), EyKisiEngelinOlusumu::isSecili,
                                EyKisiEngelinOlusumu::getEyEngelinOlusumu);

                    } else {
                        eyKisi = EyKisi.builder()
                                .gnlKisi(this.getSelected().getGnlKisi())
                                .eyKisiEngelGrubuList(new ArrayList<>())
                                .build();

                    }
                }

                readInfo();

//                List<OrtKisiKullandigiCihaz> ortezCihazs =
//                        this.getSelected().getOrtKisiKullandigiCihazList().stream().filter(x -> x.getOrtCihaz().getCihazTur().equals(EnumOrtCihazTur.ORTEZ)).toList();
//                ortezCihazList = Function.filterAndCollect(ortezCihazs, OrtKisiKullandigiCihaz::isSecili,
//                        OrtKisiKullandigiCihaz::getOrtCihaz);
//                List<OrtKisiKullandigiCihaz> protezCihazs =
//                        this.getSelected().getOrtKisiKullandigiCihazList().stream().filter(x -> x.getOrtCihaz().getCihazTur().equals(EnumOrtCihazTur.PROTEZ)).toList();
//                protezCihazList = Function.filterAndCollect(protezCihazs, OrtKisiKullandigiCihaz::isSecili,
//                        OrtKisiKullandigiCihaz::getOrtCihaz);

//                amputeSeviyeList = Function.filterAndCollect(this.getSelected().getOrtKisiProtezAmputeSeviyeList(),
//                        OrtKisiProtezAmputeSeviye::isSecili, OrtKisiProtezAmputeSeviye::getOrtProtezAmputeSeviye);

//                yakinlikDerecesiList = new ArrayList<>();
//                String birinciDereceVefatDurumu = StringUtil.removeBracket(this.getSelected().getBirinciDereceVefatDurumu());
//                if (StringUtil.isNotBlank(birinciDereceVefatDurumu)) {
//                    yakinlikDerecesiList = new ArrayList<>();
//                    assert birinciDereceVefatDurumu != null;
//                    yakinlikDerecesiList = Arrays.stream(birinciDereceVefatDurumu.split(","))
//                            .map(EnumGnlYakinlikDerecesi::fromName)
//                            .collect(Collectors.toList());
//                }
            } catch (Exception ex) {
                log.error(null, ex);
                FacesUtil.errorMessage(Constants.HATA_OLUSTU);
            }
        }

    }

    public void readInfo() {
        if (this.getSelected() != null) {
            List<OrtKisiKullandigiCihaz> ortezCihazs =
                    this.getSelected().getOrtKisiKullandigiCihazList().stream().filter(x -> x.getOrtCihaz().getCihazTur().equals(EnumOrtCihazTur.ORTEZ)).toList();
            ortezCihazList = Function.filterAndCollect(ortezCihazs, OrtKisiKullandigiCihaz::isSecili,
                    OrtKisiKullandigiCihaz::getOrtCihaz);
            List<OrtKisiKullandigiCihaz> protezCihazs =
                    this.getSelected().getOrtKisiKullandigiCihazList().stream().filter(x -> x.getOrtCihaz().getCihazTur().equals(EnumOrtCihazTur.PROTEZ)).toList();
            protezCihazList = Function.filterAndCollect(protezCihazs, OrtKisiKullandigiCihaz::isSecili,
                    OrtKisiKullandigiCihaz::getOrtCihaz);
            aileninGelirKaynagis = Function.filterAndCollect(this.getSelected().getGnlKisi().getGnlKisiGelirKaynagiList(), GnlKisiGelirKaynagi::isSecili, GnlKisiGelirKaynagi::getTanim);
            yardimAlinanYerlers = Function.filterAndCollect(this.getSelected().getGnlKisi().getGnlKisiYardimAlinanYerlerList(), GnlKisiYardimAlinanYerler::isSecili, GnlKisiYardimAlinanYerler::getTanim);
            yardimTurus = Function.filterAndCollect(this.getSelected().getGnlKisi().getGnlKisiAldigiYardimlarList(), GnlKisiAldigiYardimlar::isSecili, GnlKisiAldigiYardimlar::getTanim);


            yakinlikDerecesiList = new ArrayList<>();
            String birinciDereceVefatDurumu = StringUtil.removeBracket(this.getSelected().getBirinciDereceVefatDurumu());
            if (StringUtil.isNotBlank(birinciDereceVefatDurumu)) {
                yakinlikDerecesiList = new ArrayList<>();
                assert birinciDereceVefatDurumu != null;
                yakinlikDerecesiList = Arrays.stream(birinciDereceVefatDurumu.split(","))
                        .map(EnumGnlYakinlikDerecesi::fromName)
                        .collect(Collectors.toList());
            }
        }
    }

    public void clearList() {
        ortezCihazList = new ArrayList<>();
        protezCihazList = new ArrayList<>();
        engelinOlusumuList = new ArrayList<>();
        yakinlikDerecesiList = new ArrayList<>();
//        amputeSeviyeList = new ArrayList<>();
        eyEngelGrubus = new ArrayList<>();
        aileninGelirKaynagis = new ArrayList<>();
        yardimAlinanYerlers = new ArrayList<>();
        yardimTurus = new ArrayList<>();
    }

    @Override
    public void save(ActionEvent event) {
        if (this.getSelected() != null) {
            try {
                if (isDuplicatePatient()) {
                    return;
                }
                ensureAileBilgiInitialized();
                generateYakinlikDerecesi();
//                service.save(this.getSelected(), eyKisi, eyEngelGrubus, ortezCihazList, protezCihazList, engelinOlusumuList, amputeSeviyeList);
                service.save(this.getSelected(), eyKisi, eyEngelGrubus, ortezCihazList, protezCihazList, engelinOlusumuList, aileninGelirKaynagis,
                        yardimAlinanYerlers, yardimTurus);
                FacesUtil.successMessage(Constants.KAYIT_GUNCELLENDI);
            } catch (Exception ex) {
                log.error(null, ex);
                FacesUtil.errorMessage(Constants.HATA_OLUSTU);
            }
        }
    }

    /**
     * Aynı TC kimlik numarasına sahip başka bir aktif hasta kaydı olup olmadığını kontrol eder.
     * Create ve Edit sayfaları ortak {@link #save} metodunu kullandığı için hem ekleme
     * hem de güncelleme sırasında mükerrer kayıt engellenir.
     */
    private boolean isDuplicatePatient() {
        if (this.getSelected() == null || this.getSelected().getGnlKisi() == null) {
            return false;
        }

        String tcKimlikNo = this.getSelected().getGnlKisi().getTcKimlikNo();
        if (StringUtil.isBlank(tcKimlikNo)) {
            return false;
        }

        OrtKisi existing = service.findByTcKimlikNo(tcKimlikNo);
        if (existing != null && !Objects.equals(existing.getId(), this.getSelected().getId())) {
            FacesUtil.addErrorMessage(existing.getGnlKisi().getAdSoyad() + " T.C. kimlik numarasına ait zaten bir hasta kaydı bulunmaktadır.");
            return true;
        }

        return false;
    }

//    public void getViewInfo(OrtKisi ortHasta) {
//        if (ortHasta != null) {
//            this.setSelected(ortHasta);
//            getDisabledInfo();
//            PrimeFaces.current().executeScript("PF('OrtKisiViewDialog').show()");
//        }
//    }

    private void generateYakinlikDerecesi() {
        String yakinlikDereceleri = EnumUtil.enumListToString(yakinlikDerecesiList);
        this.getSelected().setBirinciDereceVefatDurumu(yakinlikDereceleri);
    }

    /**
     * Eski kayıtlarda kisiAileBilgileri null veya gnlKisi referansı eksik olabilir;
     * save'dan önce garanti eder.
     */
    private void ensureAileBilgiInitialized() {
        GnlKisi kisi = this.getSelected().getGnlKisi();
        if (kisi != null) {
            if (kisi.getKisiAileBilgi() == null) {
                GnlKisiAileBilgi aileBilgileri = new GnlKisiAileBilgi();
                aileBilgileri.setGnlKisi(kisi);
                kisi.setKisiAileBilgi(aileBilgileri);
            } else if (kisi.getKisiAileBilgi().getGnlKisi() == null) {
                kisi.getKisiAileBilgi().setGnlKisi(kisi);
            }
        }
    }

}
