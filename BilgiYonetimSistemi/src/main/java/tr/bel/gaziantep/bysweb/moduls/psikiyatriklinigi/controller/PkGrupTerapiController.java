package tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.controller;

import jakarta.faces.event.ActionEvent;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import tr.bel.gaziantep.bysweb.core.controller.AbstractController;
import tr.bel.gaziantep.bysweb.core.utils.Constants;
import tr.bel.gaziantep.bysweb.core.utils.FacesUtil;
import tr.bel.gaziantep.bysweb.core.utils.Function;
import tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.entity.*;
import tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.service.PkGrupTerapiService;

import java.io.Serial;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.35.0
 * @since 16.12.2026 08:11
 */
@Named
@ViewScoped
@Slf4j
public class PkGrupTerapiController extends AbstractController<PkGrupTerapi> {

    @Serial
    private static final long serialVersionUID = -199299442138481722L;

    @Inject
    private PkGrupTerapiService service;

    @Getter
    @Setter
    private List<PkHasta> hastaList;
    @Getter
    @Setter
    private List<PkPersonel> personelList;

    public PkGrupTerapiController() {
        super(PkGrupTerapi.class);
    }

    @Override
    public PkGrupTerapi prepareCreate(ActionEvent event) {
        PkGrupTerapi newItem = super.prepareCreate(event);
        newItem.setTarih(LocalDateTime.now());
        clearList();
        return newItem;
    }

    public void clearList() {
        hastaList = new ArrayList<>();
        personelList = new ArrayList<>();
    }

    public void update() {
        try {
            if (this.getSelected() != null) {

                service.update(this.getSelected(), hastaList, personelList);
                FacesUtil.successMessage(Constants.KAYIT_GUNCELLENDI);
            }
        } catch (Exception ex) {
            log.error(null, ex);
            FacesUtil.errorMessage(Constants.KAYIT_EKLENIRKEN_GUNCELLENIRKEN_HATA_OLUSTU);
        }
    }

    public void readInfo() {
        if (this.getSelected() != null) {
            clearList();
            hastaList = Function.filterAndCollect(this.getSelected().getPkGrupTerapiHastaList(), PkGrupTerapiHasta::isSecili,
                    PkGrupTerapiHasta::getPkHasta);
            personelList = Function.filterAndCollect(this.getSelected().getPkGrupTerapiPersonelList(), PkGrupTerapiPersonel::isSecili,
                    PkGrupTerapiPersonel::getPkPersonel);
        }
    }
}
