package tr.bel.gaziantep.bysweb.moduls.ortezprotez.dto;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.ArrayList;
import java.util.List;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.35.0
 * @since 15.12.2026 14:45
 */
@Getter
@Setter
public class OrtFiyatTarifesiImportRow implements java.io.Serializable {

    @Serial
    private static final long serialVersionUID = 8962462998389140457L;

    private int rowNumber;

    private String yearText;
    private String priceText;
    private String description;

    private Integer year;

    /**
     * Ayni yil ve aciklama icin sistemde kayit varsa true olur; aktarimda yalnizca fiyat guncellenir.
     */
    private boolean update;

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
