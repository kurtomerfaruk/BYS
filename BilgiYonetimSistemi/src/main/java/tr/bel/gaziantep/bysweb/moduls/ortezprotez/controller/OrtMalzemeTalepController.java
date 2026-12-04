package tr.bel.gaziantep.bysweb.moduls.ortezprotez.controller;

import jakarta.ejb.EJBException;
import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.primefaces.model.DefaultStreamedContent;
import org.primefaces.model.StreamedContent;
import tr.bel.gaziantep.bysweb.core.controller.AbstractController;
import tr.bel.gaziantep.bysweb.core.enums.sistemyonetimi.EnumSyFiltreAnahtari;
import tr.bel.gaziantep.bysweb.core.service.FilterOptionService;
import tr.bel.gaziantep.bysweb.core.utils.Constants;
import tr.bel.gaziantep.bysweb.core.utils.FacesUtil;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.entity.OrtMalzemeTalep;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.entity.OrtMalzemeTalepDetay;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.entity.OrtTalep;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.entity.OrtTalepBelge;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.service.OrtMalzemeTalepService;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.service.OrtTalepBelgeService;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.service.OrtTalepWorkflowService;
import tr.bel.gaziantep.bysweb.moduls.stokyonetimi.entity.StDepo;
import tr.bel.gaziantep.bysweb.moduls.stokyonetimi.entity.StStok;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.Serial;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.30.0
 * @since 25.11.2026 16:25
 */
@Named
@ViewScoped
@Slf4j
public class OrtMalzemeTalepController extends AbstractController<OrtMalzemeTalep> {
    @Serial
    private static final long serialVersionUID = 8030620919466467588L;

    @Inject
    private OrtMalzemeTalepService service;
    @Inject
    private OrtTalepController ortTalepController;
    @Inject
    private OrtTalepWorkflowService workflowService;
    @Inject
    private OrtTalepBelgeService ortTalepBelgeService;
    @Inject
    private FilterOptionService filterOptionService;

    @Getter
    @Setter
    private String talepAciklama;
    @Getter
    @Setter
    private StStok seciliStok;
    @Getter
    @Setter
    private StDepo seciliDepo;
    @Getter
    @Setter
    private BigDecimal miktar;
    @Getter
    @Setter
    private String kalemAciklama;
    @Getter
    @Setter
    private String redGerekcesi;

    @Getter
    private List<OrtMalzemeTalepDetay> yeniKalemler = new ArrayList<>();
    @Getter
    private List<OrtMalzemeTalep> talepler = Collections.emptyList();
    @Getter
    private List<OrtMalzemeTalepDetay> seciliDetaylar = Collections.emptyList();
    /**
     * Onay ekranı: sadece BEKLIYOR talepler.
     */
    @Getter
    private List<OrtMalzemeTalep> pendingRequests = Collections.emptyList();
    @Getter
    @Setter
    private OrtMalzemeTalep selectedRequest;
    /**
     * Onay ekranı: seçili malzeme talebine yüklenmiş istem belgeleri.
     */
    @Getter
    private List<OrtTalepBelge> seciliIstekBelgeleri = Collections.emptyList();
    @Getter
    @Setter
    private OrtTalepBelge indirilecekBelge;
    @Setter
    private StreamedContent belgeDownload;

    public OrtMalzemeTalepController() {
        super(OrtMalzemeTalep.class);
    }

    public List<SelectItem> getFilterOptions(EnumSyFiltreAnahtari key) {
        switch (key) {
            case ORTMALZEME_TALEP_ONAY_DURUMU -> {
                return filterOptionService.getOrtMalzemeTalepDurums();
            }
            default -> {
                return Collections.emptyList();
            }
        }
    }

    private OrtTalep currentTalep() {
        return ortTalepController == null ? null : ortTalepController.getSelected();
    }

    public void loadForRequest() {
        talepler = service.findByTalep(currentTalep());
        yeniKalemler = new ArrayList<>();
        talepAciklama = null;
        seciliStok = null;
        seciliDepo = null;
        miktar = null;
        kalemAciklama = null;
    }

    public void addItem() {
        if (seciliStok == null || seciliDepo == null) {
            FacesUtil.addErrorMessage("Malzeme ve depo seçilmelidir.");
            return;
        }
        if (miktar == null || miktar.compareTo(BigDecimal.ZERO) <= 0) {
            FacesUtil.addErrorMessage("Miktar sıfırdan büyük olmalıdır.");
            return;
        }
        yeniKalemler.add(OrtMalzemeTalepDetay.builder()
                .stStok(seciliStok)
                .stDepo(seciliDepo)
                .istenenMiktar(miktar)
                .aciklama(kalemAciklama)
                .build());
        seciliStok = null;
        seciliDepo = null;
        miktar = null;
        kalemAciklama = null;
    }

    public void removeItem(OrtMalzemeTalepDetay detay) {
        yeniKalemler.remove(detay);
    }

    public void createRequest() {
        try {
            OrtMalzemeTalep mt = service.createRequest(currentTalep(), talepAciklama, yeniKalemler);
            FacesUtil.successMessage(Constants.KAYIT_EKLENDI);
            loadForRequest();
            refreshDetail();
        } catch (IllegalArgumentException ex) {
            FacesUtil.addErrorMessage(ex.getMessage());
        } catch (Exception ex) {
            log.error(null, ex);
            FacesUtil.errorMessage(Constants.HATA_OLUSTU);
        }
    }

    public void approve(OrtMalzemeTalep mt) {
        try {
            service.approve(mt.getId(), this.getSyKullanici(), mt.getAciklama());
            workflowService.applyWarehouseDecision(mt.getOrtTalep().getId(), true, mt.getAciklama());
            FacesUtil.addSuccessMessage("Malzeme talebi onaylandı ve stok rezerve edildi. Prova randevusu oluşturabilirsiniz.");
            refreshDetail();
        } catch (EJBException ex) {
            if (ex.getCause().getMessage().equals("Exception thrown from bean")) {
                FacesUtil.addErrorMessage(ex.getCause().getCause().getMessage());
            } else {
                FacesUtil.addErrorMessage(ex.getCause().getMessage());
            }

        } catch (Exception ex) {
            log.error(null, ex);
            FacesUtil.errorMessage(Constants.HATA_OLUSTU);
        }
    }

    public void reject(OrtMalzemeTalep mt) {
        try {
            service.reject(mt.getId(), this.getSyKullanici(), redGerekcesi);
            workflowService.applyWarehouseDecision(mt.getOrtTalep().getId(), false, redGerekcesi);
            FacesUtil.addSuccessMessage("Malzeme talebi reddedildi. Talep malzeme talebi adımına geri alındı.");
            redGerekcesi = null;
            refreshDetail();
        } catch (EJBException ex) {
            FacesUtil.addErrorMessage(ex.getCause().getMessage());
        } catch (Exception ex) {
            log.error(null, ex);
            FacesUtil.errorMessage(Constants.HATA_OLUSTU);
        }
    }

    /**
     * Onay ekranını yükler (sadece bekleyen talepler).
     */
    public void loadPendingRequests() {
        pendingRequests = service.findPendingRequests();
        selectedRequest = null;
        seciliDetaylar = Collections.emptyList();
        seciliIstekBelgeleri = Collections.emptyList();
        indirilecekBelge = null;
        redGerekcesi = null;
    }

    /**
     * Onay dialogunda seçili talebin kalemlerini ve istem belgelerini yükler.
     */
    public void selectForApproval(OrtMalzemeTalep mt) {
        this.selectedRequest = mt;
        this.seciliDetaylar = mt == null ? Collections.emptyList() : service.findDetails(mt);
        this.seciliIstekBelgeleri = mt == null ? Collections.emptyList() : ortTalepBelgeService.findIstekBelgeleri(mt);
        this.redGerekcesi = null;
    }

    /**
     * Onay ekranı: seçili malzeme talebine yüklenmiş istem belgeleri.
     * Detached entity riskine karşı servis üzerinden transaction içinde yüklenir.
     */
    public List<OrtTalepBelge> getSeciliIstekBelgeleri() {
        OrtMalzemeTalep mt = getSelected() != null ? getSelected() : selectedRequest;
        if (mt == null || mt.getId() == null) {
            return Collections.emptyList();
        }
        return ortTalepBelgeService.findIstekBelgeleri(mt);
    }

    /**
     * Onay ekranı: seçili malzeme talebi için istem belgesi yüklenmiş mi?
     * Yönetici belgeyi görmeden onay veremez; buton kontrolü bu değere bakar.
     */
    public boolean isMalzemeIstekBelgesiYuklendi() {
        OrtMalzemeTalep mt = getSelected() != null ? getSelected() : selectedRequest;
        return ortTalepBelgeService.existsMalzemeIstekBelgesi(mt);
    }

    /**
     * Onay ekranındaki istem belgesini indir (yönetici belgeyi görüntüler).
     */
    public StreamedContent getBelgeDownload() {
        if (indirilecekBelge == null || indirilecekBelge.getDosyaYolu() == null) {
            return DefaultStreamedContent.builder().build();
        }
        final String dosyaYolu = indirilecekBelge.getDosyaYolu();
        String type = indirilecekBelge.getMimeType() == null ? "application/octet-stream" : indirilecekBelge.getMimeType();
        belgeDownload = DefaultStreamedContent.builder()
                .name(indirilecekBelge.getDosyaAdi())
                .contentType(type)
                .stream(() -> {
                    try {
                        return new FileInputStream(dosyaYolu);
                    } catch (FileNotFoundException e) {
                        return null;
                    }
                })
                .build();
        return belgeDownload;
    }

    /**
     * Onay ekranındaki istem belgesini indir (yönetici belgeyi görüntüler).
     */
    public void selectBelgeForDownload(OrtTalepBelge belge) {
        this.indirilecekBelge = belge;
    }

    /**
     * Onay ekranından onaylar (kısmi onay yok, tamamı rezerve edilir).
     */
    public void approveSelected() {
        if (this.getSelected() == null) {
            FacesUtil.addErrorMessage("Lütfen onaylanacak talebi seçiniz.");
            return;
        }
        approve(this.getSelected());
        loadPendingRequests();
    }

    /**
     * Onay ekranından reddeder (gerekçe zorunlu).
     */
    public void rejectSelected() {
        if (this.getSelected() == null) {
            FacesUtil.addErrorMessage("Lütfen reddedilecek talebi seçiniz.");
            return;
        }
        reject(this.getSelected());
        loadPendingRequests();
    }


    public void showDetails(OrtMalzemeTalep mt) {
        seciliDetaylar = service.findDetails(mt);
    }

    public boolean canApprove() {
        return service.canApprove();
    }

    private void refreshDetail() {
        if (ortTalepController != null) {
            ortTalepController.readInfo();
        }
    }
//
//    public boolean hasPending() {
//        return talepler.stream().anyMatch(t -> t.getDurum() == EnumOrtMalzemeDurumu.BEKLIYOR);
//    }
//
//    public boolean allApproved() {
//        return !talepler.isEmpty() && talepler.stream()
//                .allMatch(t -> t.getDurum() == EnumOrtMalzemeDurumu.ONAYLANDI);
//    }
}
