package tr.bel.gaziantep.bysweb.core.enums.ortezprotez;

import lombok.Getter;
import tr.bel.gaziantep.bysweb.core.enums.BaseEnum;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.35.0
 * @since 16.12.2026 13:03
 */
@Getter
public enum EnumOrtOdemeSekli implements BaseEnum {

    KREDI_KARTI("Kredi Kartı"),
    HAVALE("Havale");

    private final String label;

    EnumOrtOdemeSekli(String label) {
        this.label = label;
    }

    @Override
    public String getDisplayValue() {
        return label;
    }
}
