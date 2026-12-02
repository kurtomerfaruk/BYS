package tr.bel.gaziantep.bysweb.moduls.stokyonetimi.controller;

import jakarta.faces.event.ActionEvent;
import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import tr.bel.gaziantep.bysweb.core.controller.AbstractController;
import tr.bel.gaziantep.bysweb.core.entity.BaseEntity;
import tr.bel.gaziantep.bysweb.core.enums.sistemyonetimi.EnumSyKullaniciTuru;
import tr.bel.gaziantep.bysweb.core.utils.Constants;
import tr.bel.gaziantep.bysweb.core.utils.FacesUtil;
import tr.bel.gaziantep.bysweb.core.utils.StringUtil;
import tr.bel.gaziantep.bysweb.moduls.sistemyonetimi.entity.SyKullanici;
import tr.bel.gaziantep.bysweb.moduls.stokyonetimi.entity.*;
import tr.bel.gaziantep.bysweb.moduls.stokyonetimi.service.*;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.*;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.30.0
 * @since 17.11.2026 10:57
 */
@Named
@ViewScoped
@Slf4j
public class StStokController extends AbstractController<StStok> {

    @Serial
    private static final long serialVersionUID = -2934417348583578519L;
    private static final String TOPLAM_KOLON = "__TOPLAM__";

    @Inject
    private StStokService service;
    @Inject
    private StStokBarkodService stStokBarkodService;
    @Inject
    private StDepoYetkiService stDepoYetkiService;
    @Inject
    private StDepoService stDepoService;
    @Inject
    private StStokBakiyeService stStokBakiyeService;

    @Getter
    @Setter
    private StStokBarkod barkod = new StStokBarkod();
    @Getter
    @Setter
    private BigDecimal toplamMiktar;
    @Getter
    @Setter
    private BigDecimal rezerveMiktar;
    @Getter
    @Setter
    private BigDecimal transferMiktar;
    /**
     * Hareketler/Bakiyeler sekmelerinde kullanilan depo filtresi (null = tum yetkili depolar).
     */
    @Getter
    @Setter
    private StDepo seciliDepo;

    private List<StDepo> yetkiliDepolar;
    private Map<Integer, Map<Integer, BigDecimal>> depoMiktarMap = new HashMap<>();

    public StStokController() {
        super(StStok.class);
    }

    /**
     * Kullaniciya gore miktar kolonlarinda gosterilecek depolar.
     * Sistem yoneticisi tum aktif depoları, diger kullanici yetkili oldugu depoları gorur.
     */
    public List<StDepo> getYetkiliDepolar() {
        if (yetkiliDepolar == null) {
            SyKullanici kullanici = getSyKullanici();
            if (kullanici != null && kullanici.getKullaniciTuru() == EnumSyKullaniciTuru.SISTEM_YONETICISI) {
                yetkiliDepolar = stDepoService.findAll();
            } else {
                List<StDepoYetki> yetkiler = stDepoYetkiService.findByKullanici(kullanici);
                yetkiliDepolar = yetkiler == null ? List.of()
                        : yetkiler.stream()
                        .map(StDepoYetki::getStDepo)
                        .filter(Objects::nonNull)
                        .distinct()
                        .toList();
            }
        }
        return yetkiliDepolar;
    }

    public List<SelectItem> getYetkiliDepoOptions() {
        List<SelectItem> options = new ArrayList<>();
        for (StDepo depo : getYetkiliDepolar()) {
            options.add(new SelectItem(depo, depo.getAd()));
        }
        return options;
    }

    private Set<Integer> yetkiliDepoIds() {
        return getYetkiliDepolar().stream()
                .map(StDepo::getId)
                .filter(Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());
    }

    private boolean depoGorunur(StDepo depo) {
        if (depo == null || depo.getId() == null) {
            return false;
        }
        if (!yetkiliDepoIds().contains(depo.getId())) {
            return false;
        }
        return seciliDepo == null || seciliDepo.getId() == null || seciliDepo.getId().equals(depo.getId());
    }

    /**
     * Stok kartinda goruntulenecek hareketler: yalnizca yetkili depolar.
     */
    public List<StStokHareket> getYetkiliHareketList() {
        if (getSelected() == null || getSelected().getId() == null) {
            return List.of();
        }
        return getSelected().getStokHareketList().stream()
                .filter(BaseEntity::isAktif)
                .filter(hareket -> depoGorunur(hareket.getStDepo()))
                .sorted(Comparator.comparing(StStokHareket::getIslemTarihi,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    /**
     * Stok kartinda goruntulenecek bakiyeler: yalnizca yetkili depolar.
     */
    public List<StStokBakiye> getYetkiliBakiyeList() {
        if (getSelected() == null || getSelected().getId() == null) {
            return List.of();
        }
        return getSelected().getStokBakiyeList().stream()
                .filter(BaseEntity::isAktif)
                .filter(bakiye -> depoGorunur(bakiye.getStDepo()))
                .sorted(Comparator.comparing(bakiye -> bakiye.getStDepo().getAd(),
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    /**
     * Liste sayfası yuklendiginde o sayfadaki stoklarin yetkili depo bakiyelerini tek sorguda hazirlar.
     */
    @Override
    protected void afterLoad(List<StStok> result) {
        yukleDepoMiktarlari(result);
    }

    private void yukleDepoMiktarlari(List<StStok> result) {
        depoMiktarMap = new HashMap<>();
        List<StDepo> depolar = getYetkiliDepolar();
        if (result == null || result.isEmpty() || depolar.isEmpty()) {
            return;
        }
        List<Integer> stokIds = result.stream()
                .map(StStok::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        List<Integer> depoIds = depolar.stream()
                .map(StDepo::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (stokIds.isEmpty() || depoIds.isEmpty()) {
            return;
        }
        List<StStokBakiye> bakiyeler = stStokBakiyeService.findByStokAndDepos(stokIds, depoIds);
        for (StStokBakiye bakiye : bakiyeler) {
            if (bakiye.getStStok() == null || bakiye.getStDepo() == null) {
                continue;
            }
            BigDecimal miktar = bakiye.getMiktar() == null ? BigDecimal.ZERO : bakiye.getMiktar();
            depoMiktarMap.computeIfAbsent(bakiye.getStStok().getId(), k -> new HashMap<>())
                    .merge(bakiye.getStDepo().getId(), miktar, BigDecimal::add);
        }
    }

    public BigDecimal getDepoMiktar(StStok stok, StDepo depo) {
        if (stok == null || depo == null || stok.getId() == null || depo.getId() == null) {
            return BigDecimal.ZERO;
        }
        Map<Integer, BigDecimal> stokBakiyeleri = depoMiktarMap.get(stok.getId());
        return stokBakiyeleri == null ? BigDecimal.ZERO
                : stokBakiyeleri.getOrDefault(depo.getId(), BigDecimal.ZERO);
    }

    public BigDecimal getToplamDepoMiktar(StStok stok) {
        BigDecimal toplam = BigDecimal.ZERO;
        for (StDepo depo : getYetkiliDepolar()) {
            toplam = toplam.add(getDepoMiktar(stok, depo));
        }
        return toplam;
    }

    @Override
    public List<?> getExtraColumns() {
        List<Object> kolonlar = new ArrayList<>(getYetkiliDepolar());
        kolonlar.add(TOPLAM_KOLON);
        return kolonlar;
    }

    @Override
    public String getExtraColumnHeader(Object column) {
        if (TOPLAM_KOLON.equals(column)) {
            return "Toplam Miktar";
        }
        if (column instanceof StDepo depo) {
            return depo.getAd();
        }
        return super.getExtraColumnHeader(column);
    }

    /**
     * Siralama/filtre icin kullanilan alan adi. Depo ve toplam kolonlari icin
     * StStokService tarafindan yorumlanan sanal alan adlari uretilir.
     */
    public String getExtraColumnField(Object column) {
        if (TOPLAM_KOLON.equals(column)) {
            String field = StStokService.toplamMiktarField();
            getFilter(field);
            return field;
        }
        if (column instanceof StDepo depo && depo.getId() != null) {
            String field = StStokService.depoMiktarField(depo.getId());
            getFilter(field);
            return field;
        }
        return "";
    }

    @Override
    public Object getExtraColumnValue(Object item, Object column) {
        if (!(item instanceof StStok stok)) {
            return null;
        }
        if (TOPLAM_KOLON.equals(column)) {
            return getToplamDepoMiktar(stok);
        }
        if (column instanceof StDepo depo) {
            return getDepoMiktar(stok, depo);
        }
        return null;
    }


    @Override
    public StStok prepareCreate(ActionEvent event) {
        StStok newItem = super.prepareCreate(event);
        barkod = new StStokBarkod();
        barkod.setBarkod(getNextBarkodForSelected(newItem));
        newItem.setMalzemeKodu(service.getNextMalzemeKodu());
        newItem.setStokKodu(service.getNextStokKodu());
        return newItem;
    }

    /**
     * Stok kodu ve malzeme kodunun mükerrer (aktif kayitlar arasinda) olup olmadigini kontrol eder.
     * Bos degerler kontrol disinda birakilir (aktarim sonucu bos girilebilir).
     */
    private boolean isDuplicateKod() {
        if (getSelected() == null) {
            return false;
        }
        StStok selected = getSelected();

        String malzemeKodu = selected.getMalzemeKodu();
        if (!StringUtil.isBlank(malzemeKodu)) {
            malzemeKodu = malzemeKodu.trim();
            selected.setMalzemeKodu(malzemeKodu);
            StStok existing = service.findByMalzemeKodu(malzemeKodu);
            if (existing != null && !Objects.equals(existing.getId(), selected.getId())) {
                FacesUtil.addErrorMessage("Bu malzeme koduna ait zaten bir stok kaydı bulunmaktadır.");
                return true;
            }
        }

        String stokKodu = selected.getStokKodu();
        if (!StringUtil.isBlank(stokKodu)) {
            stokKodu = stokKodu.trim();
            selected.setStokKodu(stokKodu);
            StStok existing = service.findByStokKodu(stokKodu);
            if (existing != null && !Objects.equals(existing.getId(), selected.getId())) {
                FacesUtil.addErrorMessage("Bu stok koduna ait zaten bir stok kaydı bulunmaktadır.");
                return true;
            }
        }

        return false;
    }

    @Override
    public void save(ActionEvent event) {
        if (getSelected() != null) {
            try {
                if (isDuplicateKod()) {
                    return;
                }
                super.save(event);
            } catch (Exception ex) {
                log.error(null, ex);
                FacesUtil.errorMessage(Constants.HATA_OLUSTU);
            }
        }
    }

    @Override
    public void saveNew(ActionEvent event) {
        if (getSelected() != null) {
            try {
                if (isDuplicateKod()) {
                    return;
                }
                super.saveNew(event);
            } catch (Exception ex) {
                log.error(null, ex);
                FacesUtil.errorMessage(Constants.HATA_OLUSTU);
            }
        }
    }

    public void generateMalzemeKodu() {
        if (getSelected() == null) {
            return;
        }
        getSelected().setMalzemeKodu(service.getNextMalzemeKodu());
    }

    public void generateStokKodu() {
        if (getSelected() == null) {
            return;
        }
        getSelected().setStokKodu(service.getNextStokKodu());
    }


    public void addBarkod() {
        if (getSelected() == null) {
            return;
        }
        String barkodText = barkod.getBarkod();
        if (barkodText == null || barkodText.isBlank()) {
            FacesUtil.addExclamationMessage("Barkod zorunlu");
            return;
        }
        barkod.setBarkod(barkodText.trim());
        barkod.setStStok(getSelected());
        getSelected().getStokBarkodList().add(barkod);
        barkod = new StStokBarkod();
        barkod.setBarkod(getNextBarkodForSelected(getSelected()));
        FacesUtil.successMessage(Constants.KAYIT_EKLENDI);
    }

    private String getNextBarkodForSelected(StStok stok) {
        String next = stStokBarkodService.getNextBarkod();
        if (stok == null || stok.getStokBarkodList() == null || stok.getStokBarkodList().isEmpty()) {
            return next;
        }
        java.util.Set<String> existing = stok.getStokBarkodList().stream()
                .map(StStokBarkod::getBarkod)
                .filter(Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());
        String candidate = next;
        int guard = 0;
        while (existing.contains(candidate) && guard < 1000) {
            candidate = stStokBarkodService.incrementBarkod(candidate);
            guard++;
        }
        return candidate;
    }


    public void removeBarkod(StStokBarkod item) {
        if (getSelected() == null || item == null) {
            return;
        }
        getSelected().getStokBarkodList().remove(item);
        if (item.getId() != null) {
            try {
                item.setAktif(false);
                stStokBarkodService.edit(item);
            } catch (Exception ex) {
                log.error(null, ex);
                FacesUtil.errorMessage(Constants.HATA_OLUSTU);
            }
        }
        FacesUtil.successMessage(Constants.KAYIT_SILINDI);
    }

    public void editInfo() {
        if (this.getSelected() == null) return;
        seciliDepo = null;
        barkod = new StStokBarkod();
        barkod.setBarkod(getNextBarkodForSelected(getSelected()));
        List<StStokBakiye> gorunurBakiyeler = getYetkiliBakiyeList();
        toplamMiktar = gorunurBakiyeler.stream()
                .map(StStokBakiye::getMiktar)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        rezerveMiktar = gorunurBakiyeler.stream()
                .map(StStokBakiye::getRezerveMiktar)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        transferMiktar = gorunurBakiyeler.stream()
                .map(StStokBakiye::getTransferdekiMiktar)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void saveProceed(ActionEvent event) {
        if (getSelected() != null && isDuplicateKod()) {
            return;
        }
        StStok oldStok = this.getSelected();
        saveNew(event);
        StStok stok = prepareCreate(event);
        stok.setStStokKategori(oldStok.getStStokKategori());
        stok.setStBirim(oldStok.getStBirim());
        stok.setKdvOrani(oldStok.getKdvOrani());
        stok.setMarka(oldStok.getMarka());
        this.setSelected(stok);
    }

    public List<StStok> completeStok(String query) {
        return service.findByMalzemeKoduByStokKoduByStokAdi(query);
    }
}

