package tr.bel.gaziantep.bysweb.moduls.ortezprotez.report;

import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.ServletContext;
import lombok.extern.slf4j.Slf4j;
import org.primefaces.PrimeFaces;
import tr.bel.gaziantep.bysweb.core.controller.AbstractReportController;
import tr.bel.gaziantep.bysweb.core.enums.bys.EnumRaporTuru;
import tr.bel.gaziantep.bysweb.core.utils.StringUtil;
import tr.bel.gaziantep.bysweb.core.utils.Util;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.entity.OrtMalzemeTalep;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.entity.OrtTalep;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.entity.OrtTeslimat;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.service.OrtMalzemeTalepService;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.service.OrtTeslimatService;
import tr.bel.gaziantep.bysweb.moduls.sistemyonetimi.entity.SyGenelAyar;
import tr.bel.gaziantep.bysweb.moduls.sistemyonetimi.service.SyGenelAyarService;

import java.io.File;
import java.io.Serial;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.32.0
 * @since 3.12.2026 15:19
 */
@Named
@ViewScoped
@Slf4j
public class OrtTalepPrint extends AbstractReportController {

    @Serial
    private static final long serialVersionUID = -4687968872146606317L;
    private static final String PATH = "ortez_protez";
    private static final String DAIRE_BASKANLIGI_AYAR = "DaireBaskanligiKa";

    private static final String RAPOR_MALZEME_ISTEM = "orttalep_malzeme_istem_belgesi";
    private static final String RAPOR_TESLIM_TUTANAK = "orttalep_teslim_tutanagi";

    @Inject
    private SyGenelAyarService syGenelAyarService;
    @Inject
    private OrtMalzemeTalepService malzemeTalepService;
    @Inject
    private OrtTeslimatService teslimatService;

    public String requestPrint(OrtTalep talep) {
        Map<String, Object> parameters = createParameterMap(talep);
        return print(talep, RAPOR_MALZEME_ISTEM, parameters);
    }

    public String deliveryPrint(OrtTalep talep) {
        List<OrtTeslimat> teslimats = teslimatService.findByTalep(talep);
        if (teslimats.isEmpty()) return null;
        Map<String, Object> parameters = createParameterMap(talep);
        if (parameters == null) return null;
        OrtTeslimat teslimat = teslimats.get(0);
        parameters.put("teslimEdenTc", teslimat.getTeslimEden().getGnlPersonel().getGnlKisi().getTcKimlikNo());
        parameters.put("teslimEden", teslimat.getTeslimEden().getGnlPersonel().getGnlKisi().getAdSoyad());
        parameters.put("teslimEdenTelefon", teslimat.getTeslimEden().getGnlPersonel().getGnlKisi().getTelefon());
        parameters.put("teslimAlanTc", teslimat.getTeslimAlan().getTcKimlikNo());
        parameters.put("teslimAlan", teslimat.getTeslimAlan().getAdSoyad());
        parameters.put("teslimAlanTelefon", teslimat.getTeslimAlan().getTelefon());
        return print(talep, RAPOR_TESLIM_TUTANAK, parameters);
    }

    /**
     * Ortak rapor hazırlama ve yazdırma işlemi.
     */
    private String print(OrtTalep talep, String reportName, Map<String, Object> parameterMap) {
        try {
            if (parameterMap == null) return "";
            setCompileFileName(PATH + File.separator + reportName);
            setExportOption(EnumRaporTuru.PDF);

            ServletContext servletContext = Util.getServletContext();
            generateAttribute(servletContext, parameterMap);

            PrimeFaces.current().executeScript("PF('PrintDialog').show()");

        } catch (Exception ex) {
            log.error("Ortez protez talep raporu oluşturulurken hata oluştu. Talep ID: {}",
                    talep != null ? talep.getId() : null, ex);
        }

        return null;
    }

    /**
     * Rapor parametrelerini hazırlar.
     */
    private Map<String, Object> createParameterMap(OrtTalep talep) {
        Map<String, Object> parameterMap = new HashMap<>();

        SyGenelAyar ayar = syGenelAyarService.findByTanim(DAIRE_BASKANLIGI_AYAR);
        OrtMalzemeTalep malzemeTalep = malzemeTalepService.findBekleyenByTalep(talep);
        if (malzemeTalep == null) return null;

        parameterMap.put("talepId", talep.getId());
        parameterMap.put("malzemeTalepId", malzemeTalep.getId());
        parameterMap.put("talepTuru", talep.getTalepTuru().getDisplayValue());
        parameterMap.put("durum", talep.getDurum().getDisplayValue());
        parameterMap.put("daireBaskanligi", StringUtil.toTitleCase(ayar.getDeger()));

        return parameterMap;
    }
}
