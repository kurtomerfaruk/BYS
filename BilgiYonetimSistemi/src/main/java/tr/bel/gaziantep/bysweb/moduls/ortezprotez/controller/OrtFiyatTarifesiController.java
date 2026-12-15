package tr.bel.gaziantep.bysweb.moduls.ortezprotez.controller;

import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import lombok.extern.slf4j.Slf4j;
import tr.bel.gaziantep.bysweb.core.controller.AbstractController;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.entity.OrtFiyatTarifesi;

import java.io.Serial;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.35.0
 * @since 15.12.2026 14:40
 */
@Named
@ViewScoped
@Slf4j
public class OrtFiyatTarifesiController extends AbstractController<OrtFiyatTarifesi> {

    @Serial
    private static final long serialVersionUID = 7084526937849556318L;

    public OrtFiyatTarifesiController() {
        super(OrtFiyatTarifesi.class);
    }
}
