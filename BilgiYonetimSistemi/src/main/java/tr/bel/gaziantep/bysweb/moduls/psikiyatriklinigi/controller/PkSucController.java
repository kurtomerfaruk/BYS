package tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.controller;

import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import lombok.extern.slf4j.Slf4j;
import tr.bel.gaziantep.bysweb.core.controller.AbstractController;
import tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.entity.PkSuc;

import java.io.Serial;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.32.0
 * @since 4.12.2026 14:46
 */
@Named
@ViewScoped
@Slf4j
public class PkSucController extends AbstractController<PkSuc> {

    @Serial
    private static final long serialVersionUID = 476685163886715L;

    public PkSucController() {
        super(PkSuc.class);
    }
}
