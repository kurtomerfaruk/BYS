package tr.bel.gaziantep.bysweb.moduls.ortezprotez.controller;

import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import lombok.extern.slf4j.Slf4j;
import tr.bel.gaziantep.bysweb.core.controller.AbstractController;
import tr.bel.gaziantep.bysweb.core.enums.ortezprotez.EnumOrtTalepIslemTur;
import tr.bel.gaziantep.bysweb.core.enums.sistemyonetimi.EnumSyFiltreAnahtari;
import tr.bel.gaziantep.bysweb.core.service.FilterOptionService;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.entity.OrtIslemDetayTur;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.service.OrtIslemDetayTurService;

import java.io.Serial;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.34.0
 * @since 15.12.2026 09:58
 */
@Named
@ViewScoped
@Slf4j
public class OrtIslemDetayTurController extends AbstractController<OrtIslemDetayTur> {

    @Serial
    private static final long serialVersionUID = -3823839488563502879L;

    @Inject
    private OrtIslemDetayTurService service;
    @Inject
    private FilterOptionService filterOptionService;

    public OrtIslemDetayTurController() {
        super(OrtIslemDetayTur.class);
    }

    public List<SelectItem> getFilterOptions(EnumSyFiltreAnahtari key) {
        if (Objects.requireNonNull(key) == EnumSyFiltreAnahtari.ORTTALEP_ISLEM_TUR) {
            return filterOptionService.getOrtTalepIslemTurs();
        }
        return Collections.emptyList();
    }

    public List<OrtIslemDetayTur> getByIslemTur(EnumOrtTalepIslemTur talepIslemTur) {
        if (talepIslemTur == null) return Collections.emptyList();
        return service.findByIslemTur(talepIslemTur);
    }
}
