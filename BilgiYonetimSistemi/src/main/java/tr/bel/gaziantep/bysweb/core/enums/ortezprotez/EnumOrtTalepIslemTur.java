package tr.bel.gaziantep.bysweb.core.enums.ortezprotez;

import lombok.Getter;
import tr.bel.gaziantep.bysweb.core.enums.BaseEnum;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.34.0
 * @since 15.12.2026 09:46
 */
@Getter
public enum EnumOrtTalepIslemTur implements BaseEnum {
    ORTEZ("Ortez"),
    PROTEZ("Protez"),
    TADILAT("Tadilat");

    private final String label;

    EnumOrtTalepIslemTur(String label) {
        this.label = label;
    }

    @Override
    public String getDisplayValue() {
        return label;
    }
}
