package tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.controller;

import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import lombok.extern.slf4j.Slf4j;
import tr.bel.gaziantep.bysweb.core.controller.AbstractController;
import tr.bel.gaziantep.bysweb.moduls.psikiyatriklinigi.entity.PkGrupTerapiKonu;

import java.io.Serial;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.35.0
 * @since 15.12.2026 16:26
 */
@Named
@ViewScoped
@Slf4j
public class PkGrupTerapiKonuController extends AbstractController<PkGrupTerapiKonu> {

    @Serial
    private static final long serialVersionUID = -8529700989771716241L;

    public PkGrupTerapiKonuController() {
        super(PkGrupTerapiKonu.class);
    }
}
