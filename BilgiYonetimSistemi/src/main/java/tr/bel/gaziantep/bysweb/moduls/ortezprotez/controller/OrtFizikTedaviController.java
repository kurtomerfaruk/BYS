package tr.bel.gaziantep.bysweb.moduls.ortezprotez.controller;

import jakarta.faces.event.ActionEvent;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import lombok.extern.slf4j.Slf4j;
import org.primefaces.event.SelectEvent;
import tr.bel.gaziantep.bysweb.core.controller.AbstractController;
import tr.bel.gaziantep.bysweb.moduls.genel.entity.GnlKisi;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.entity.OrtFizikTedavi;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.entity.OrtKisi;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.31.0
 * @since 1.12.2026 12:53
 */
@Named
@ViewScoped
@Slf4j
public class OrtFizikTedaviController extends AbstractController<OrtFizikTedavi> {

    @Serial
    private static final long serialVersionUID = 4739534507739056360L;

    public OrtFizikTedaviController() {
        super(OrtFizikTedavi.class);
    }

    @Override
    public OrtFizikTedavi prepareCreate(ActionEvent event) {
        OrtFizikTedavi newItem = super.prepareCreate(event);
        newItem.setTarih(LocalDateTime.now());
        OrtKisi kisi = OrtKisi.builder().gnlKisi(new GnlKisi()).build();
        newItem.setOrtKisi(kisi);
        return newItem;
    }

    public void selectOrtKisi(SelectEvent<OrtKisi> event) {
        OrtKisi ortKisi = event.getObject();
        if (this.getSelected() != null) {
            this.getSelected().setOrtKisi(ortKisi);
        }
    }
}
