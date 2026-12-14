package tr.bel.gaziantep.bysweb.moduls.stokyonetimi.controller;

import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.primefaces.PrimeFaces;
import org.primefaces.event.FileUploadEvent;
import org.primefaces.model.DefaultStreamedContent;
import org.primefaces.model.StreamedContent;
import org.primefaces.model.file.UploadedFile;
import tr.bel.gaziantep.bysweb.core.utils.Constants;
import tr.bel.gaziantep.bysweb.core.utils.FacesUtil;
import tr.bel.gaziantep.bysweb.moduls.stokyonetimi.dto.StStokImportRow;
import tr.bel.gaziantep.bysweb.moduls.stokyonetimi.service.StStokImportService;

import java.io.*;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;

/**
 * Stok kartlarinin Excel dosyasindan ice aktarilmasi ekraninin denetleyicisi.
 * Sablon indirme, dosya yukleme, onizleme ve aktarim adimlarini yonetir.
 *
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.34.0
 * @since 14.12.2026 08:38
 */
@Named
@ViewScoped
@Slf4j
public class StStokImportController implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final String TEMPLATE_FILE_NAME = "stok-karti-sablonu.xlsx";
    private static final String TEMPLATE_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    @Inject
    private StStokImportService importService;

    @Getter
    private List<StStokImportRow> rows = new ArrayList<>();
    @Getter
    private String fileName;
    @Getter
    private StreamedContent template;

    /**
     * Sablon indirme dugmesine basildiginda calisir ve indirilecek dosyayi hazirlar.
     */
    public void prepareTemplate() {
        byte[] content = importService.createTemplate();
        template = DefaultStreamedContent.builder()
                .name(TEMPLATE_FILE_NAME)
                .contentType(TEMPLATE_CONTENT_TYPE)
                .stream(() -> new ByteArrayInputStream(content))
                .build();
    }

    /**
     * Yuklenen Excel dosyasini cozumler, dogrular ve onizleme listesini hazirlar.
     * Hatali satirlar listede isaretlenir; aktarim yalnizca gecerli satirlar icin yapilir.
     */
    public void upload(FileUploadEvent event) {
        UploadedFile file = event.getFile();
        if (file == null) {
            return;
        }
        try (InputStream inputStream = file.getInputStream()) {
            List<StStokImportRow> parsedRows = importService.parse(inputStream);
            if (parsedRows.isEmpty()) {
                rows = new ArrayList<>();
                fileName = null;
                FacesUtil.warningMessage("iceAktarBosDosya");
                return;
            }
            importService.validate(parsedRows);
            rows = parsedRows;
            fileName = file.getFileName();
            FacesUtil.addSuccessMessage(MessageFormat.format(FacesUtil.message("iceAktarOnizlemeHazir"),
                    rows.size(), getValidCount(), getInvalidCount()));
        } catch (IOException | RuntimeException ex) {
            log.error(null, ex);
            rows = new ArrayList<>();
            fileName = null;
            FacesUtil.errorMessage("iceAktarDosyaOkunamadi");
        }
    }

    /**
     * Onizlemedeki gecerli satirlari stok karti olarak kaydeder.
     */
    public void importRows() {
        long validCount = getValidCount();
        if (validCount == 0) {
            FacesUtil.warningMessage("iceAktarGecerliSatirYok");
            return;
        }
        try {
            long skippedCount = getInvalidCount();
            int created = importService.importRows(rows);
            rows = new ArrayList<>();
            fileName = null;
            String messageKey = skippedCount > 0 ? "stokIceAktarSonucAtlanan" : "stokIceAktarSonuc";
            FacesUtil.addSuccessMessage(MessageFormat.format(FacesUtil.message(messageKey), created, skippedCount));
            PrimeFaces.current().executeScript("PF('StStokImportDialog').hide()");
        } catch (Exception ex) {
            log.error(null, ex);
            FacesUtil.errorMessage(Constants.HATA_OLUSTU);
        }
    }

    /**
     * Onizleme listesini ve secili dosya bilgisini temizler.
     */
    public void clear() {
        rows = new ArrayList<>();
        fileName = null;
    }

    public long getValidCount() {
        return rows.stream().filter(StStokImportRow::isValid).count();
    }

    public long getInvalidCount() {
        return rows.size() - getValidCount();
    }
}
