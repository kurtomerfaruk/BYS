package tr.bel.gaziantep.bysweb.moduls.stokyonetimi.dto;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Excel'den stok karti ice aktarma onizleme satiri.
 * Ham metin alanlari dosyadan okunur, dogrulama sonrasi cozulen alanlar doldurulur.
 *
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.34.0
 * @since 14.12.2026 08:35
 */
@Getter
@Setter
public class StStokImportRow implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private int rowNumber;

    private String malzemeKodu;
    private String stokKodu;
    private String stokAdi;
    private String marka;
    private String model;
    private String kategoriAdi;
    private String birimAdi;
    private String kdvOraniText;
    private String kritikStokText;
    private String barkod;
    private String seriNoTakibiText;
    private String sktTakibiText;
    private String aciklama;

    private Integer kategoriId;
    private Integer birimId;
    private Integer kdvOrani;
    private BigDecimal kritikStok;
    private boolean seriNoTakibi;
    private boolean sktTakibi;

    private boolean valid = true;
    private final List<String> errors = new ArrayList<>();

    public void addError(String error) {
        if (error != null && !error.isBlank() && !errors.contains(error)) {
            errors.add(error);
        }
        valid = errors.isEmpty();
    }

    public String getMessage() {
        return String.join("; ", errors);
    }
}

