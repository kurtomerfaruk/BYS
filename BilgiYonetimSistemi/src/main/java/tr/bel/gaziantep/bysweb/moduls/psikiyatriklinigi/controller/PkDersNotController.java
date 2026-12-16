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
import tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.entity.PkDersNot;
import tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.entity.PkDersNotHasta;
import tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.entity.PkHasta;
import tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.service.PkDersNotService;

import java.io.Serial;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.35.0
 * @since 16.12.2026 10:44
 */
@Named
@ViewScoped
@Slf4j
public class PkDersNotController extends AbstractController<PkDersNot> {

    @Serial
    private static final long serialVersionUID = 5830381670287115563L;

    @Inject
    private PkDersNotService service;

    @Getter
    @Setter
    private List<PkHasta> hastaList;

    public PkDersNotController() {
        super(PkDersNot.class);
    }

    @Override
    public PkDersNot prepareCreate(ActionEvent event) {
        PkDersNot newItem = super.prepareCreate(event);
        newItem.setTarih(LocalDateTime.now());
        clearList();
        return newItem;
    }

    public void clearList() {
        hastaList = new ArrayList<>();
    }

    public void update() {
        try {
            if (this.getSelected() != null) {

                service.update(this.getSelected(), hastaList);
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
            hastaList = Function.filterAndCollect(this.getSelected().getPkDersNotHastaList(), PkDersNotHasta::isSecili,
                    PkDersNotHasta::getPkHasta);

        }
    }
}
