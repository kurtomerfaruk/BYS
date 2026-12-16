package tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.controller;

import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import lombok.extern.slf4j.Slf4j;
import tr.bel.gaziantep.bysweb.core.controller.AbstractController;
import tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.entity.PkDers;

import java.io.Serial;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.35.0
 * @since 16.12.2026 10:16
 */
@Named
@ViewScoped
@Slf4j
public class PkDersController extends AbstractController<PkDers> {

    @Serial
    private static final long serialVersionUID = -4431741758303646264L;

    public PkDersController() {
        super(PkDers.class);
    }
}
