package tr.bel.gaziantep.bysweb.core.converter;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.convert.Converter;
import jakarta.faces.convert.ConverterException;
import jakarta.faces.convert.FacesConverter;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import tr.bel.gaziantep.bysweb.moduls.stokyonetimi.entity.StStok;
import tr.bel.gaziantep.bysweb.moduls.stokyonetimi.service.StStokService;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.32.0
 * @since 2.12.2026 10:32
 */
@Named
@ApplicationScoped
@FacesConverter(value = "stokConverter", managed = true)
public class StokConverter implements Converter<StStok> {

    @Inject
    private StStokService service;

    @Override
    public StStok getAsObject(FacesContext facesContext, UIComponent uiComponent, String value) {
        if (value != null && !value.trim().isEmpty()) {
            try {
                return service.find(Integer.parseInt(value));
            } catch (NumberFormatException e) {
                throw new ConverterException(new FacesMessage(FacesMessage.SEVERITY_ERROR, "Conversion Error", "Not a valid stok."));
            }
        } else {
            return null;
        }
    }

    @Override
    public String getAsString(FacesContext facesContext, UIComponent uiComponent, StStok value) {
        if (value != null) {
            return String.valueOf(value.getId());
        } else {
            return null;
        }
    }
}
