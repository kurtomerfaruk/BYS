package tr.bel.gaziantep.bysweb.moduls.ortezprotez.service;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import tr.bel.gaziantep.bysweb.core.utils.Constants;
import tr.bel.gaziantep.bysweb.core.utils.FacesUtil;
import tr.bel.gaziantep.bysweb.core.utils.StringUtil;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.dto.OrtFiyatTarifesiImportRow;
import tr.bel.gaziantep.bysweb.moduls.ortezprotez.entity.OrtFiyatTarifesi;

import java.io.*;
import java.math.BigDecimal;
import java.text.MessageFormat;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.35.0
 * @since 15.12.2026 14:48
 */
@Stateless
public class OrtFiyatTarifesiImportService implements Serializable {

    @Serial
    private static final long serialVersionUID = 2126825138853682088L;

    private static final String SHEET_TARIFF = "Fiyat Tarifesi";
    private static final String SHEET_GUIDE = "Kılavuz";

    private static final String FIELD_YEAR = "year";
    private static final String FIELD_PRICE = "price";
    private static final String FIELD_DESCRIPTION = "description";

    private static final String[] TEMPLATE_HEADERS = {"Yıl", "Fiyat", "Açıklama"};

    private static final int[] TEMPLATE_WIDTHS = {12, 28, 70};

    private static final int MIN_YEAR = 2000;
    private static final int MAX_YEAR = 2100;
    private static final int PRICE_MAX_LENGTH = 100;
    private static final int DESCRIPTION_MAX_LENGTH = 2000;

    private static final Map<String, String> HEADER_ALIASES = new HashMap<>();

    static {
        addAlias(FIELD_YEAR, "yil", "yil bilgisi", "year", "donem", "tarife yili");
        addAlias(FIELD_PRICE, "fiyat", "birim fiyat", "fiyat tl", "price", "tutar", "ucret", "hizmet bedeli");
        addAlias(FIELD_DESCRIPTION, "aciklama", "not", "notlar", "description", "detay");
    }

    private static void addAlias(String field, String... aliases) {
        for (String alias : aliases) {
            HEADER_ALIASES.put(normalizeText(alias), field);
        }
    }

    @Inject
    private OrtFiyatTarifesiService ortFiyatTarifesiService;

    @PersistenceContext(unitName = Constants.UNIT_NAME)
    private EntityManager em;

    /**
     * Ice aktarim sonucu: eklenen ve guncellenen kayit sayilari.
     */
    public record ImportResult(int created, int updated) {
    }

    /**
     * Kullaniciya indirilmek uzere bos fiyat tarifesi sablonu uretir.
     */
    public byte[] createTemplate() {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            CellStyle headerStyle = createHeaderStyle(workbook);
            Sheet sheet = workbook.createSheet(SHEET_TARIFF);
            Row headerRow = sheet.createRow(0);
            headerRow.setHeightInPoints(20);
            for (int i = 0; i < TEMPLATE_HEADERS.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(TEMPLATE_HEADERS[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, TEMPLATE_WIDTHS[i] * 256);
            }
            sheet.createFreezePane(0, 1);

            createGuideSheet(workbook, headerStyle);

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setBorderBottom(BorderStyle.THIN);
        return style;
    }

    private void createGuideSheet(Workbook workbook, CellStyle headerStyle) {
        Sheet sheet = workbook.createSheet(SHEET_GUIDE);
        Row headerRow = sheet.createRow(0);
        Cell firstHeader = headerRow.createCell(0);
        firstHeader.setCellValue("Alan");
        firstHeader.setCellStyle(headerStyle);
        Cell secondHeader = headerRow.createCell(1);
        secondHeader.setCellValue("Açıklama");
        secondHeader.setCellStyle(headerStyle);

        String[][] notes = {
                {"Yıl", "Zorunludur. 4 haneli yıl yazılmalıdır. Örnek: 2026"},
                {"Fiyat", "Zorunludur. Tutar veya aralık metin olarak yazılabilir. Örnek: 1250,50 veya 3.000 - 10.000"},
                {"Açıklama", "Serbest metin. Boş bırakılabilir."},
                {"Aktarım", "İlk satır başlık satırıdır. Başlıkları değiştirmeyiniz. "
                        + "Yıl ve açıklama aynı olan kayıt varsa yalnızca fiyat güncellenir; "
                        + "yıl aynı, açıklama farklı ise yeni kayıt eklenir."}
        };

        int rowIndex = 1;
        for (String[] note : notes) {
            Row row = sheet.createRow(rowIndex++);
            row.createCell(0).setCellValue(note[0]);
            row.createCell(1).setCellValue(note[1]);
        }
        sheet.setColumnWidth(0, 15 * 256);
        sheet.setColumnWidth(1, 90 * 256);
    }

    /**
     * Yuklenen Excel dosyasini cozumler. Deger dogrulamasi {@link #validate(List)} ile yapilir.
     */
    public List<OrtFiyatTarifesiImportRow> parse(InputStream inputStream) throws IOException {
        List<OrtFiyatTarifesiImportRow> rows = new ArrayList<>();
        try (Workbook workbook = WorkbookFactory.create(inputStream)) {
            if (workbook.getNumberOfSheets() == 0) {
                return rows;
            }
            Sheet sheet = workbook.getSheetAt(0);
            int headerRowIndex = findHeaderRow(sheet);
            Map<String, Integer> columns = headerRowIndex >= 0
                    ? resolveColumns(sheet.getRow(headerRowIndex)) : new HashMap<>();
            boolean headerless = columns.isEmpty();
            if (headerRowIndex < 0 && sheet.getLastRowNum() < 0) {
                return rows;
            }
            for (int i = headerRowIndex + 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }
                OrtFiyatTarifesiImportRow importRow = readRow(row, columns, headerless);
                if (isBlankRow(importRow)) {
                    continue;
                }
                rows.add(importRow);
            }
        }
        return rows;
    }

    private int findHeaderRow(Sheet sheet) {
        int last = Math.min(sheet.getLastRowNum(), 20);
        for (int i = 0; i <= last; i++) {
            Row row = sheet.getRow(i);
            if (row == null) {
                continue;
            }
            Map<String, Integer> columns = resolveColumns(row);
            if (columns.containsKey(FIELD_YEAR) || columns.size() >= 2) {
                return i;
            }
        }
        return -1;
    }

    private Map<String, Integer> resolveColumns(Row headerRow) {
        Map<String, Integer> columns = new HashMap<>();
        if (headerRow == null) {
            return columns;
        }
        for (Cell cell : headerRow) {
            String key = normalizeText(cellText(cell));
            if (key.isEmpty()) {
                continue;
            }
            String field = HEADER_ALIASES.get(key);
            if (field != null) {
                columns.putIfAbsent(field, cell.getColumnIndex());
            }
        }
        return columns;
    }

    private OrtFiyatTarifesiImportRow readRow(Row row, Map<String, Integer> columns, boolean headerless) {
        OrtFiyatTarifesiImportRow importRow = new OrtFiyatTarifesiImportRow();
        importRow.setRowNumber(row.getRowNum() + 1);
        importRow.setYearText(cellText(row, columnIndex(columns, FIELD_YEAR, 0, headerless)));
        importRow.setPriceText(cellText(row, columnIndex(columns, FIELD_PRICE, 1, headerless)));
        importRow.setDescription(cellText(row, columnIndex(columns, FIELD_DESCRIPTION, 2, headerless)));
        return importRow;
    }

    private int columnIndex(Map<String, Integer> columns, String field, int defaultIndex, boolean headerless) {
        if (columns.containsKey(field)) {
            return columns.get(field);
        }
        return headerless ? defaultIndex : -1;
    }

    private String cellText(Row row, int index) {
        if (index < 0) {
            return "";
        }
        Cell cell = row.getCell(index, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        return cellText(cell);
    }

    private String cellText(Cell cell) {
        if (cell == null) {
            return "";
        }
        CellType type = cell.getCellType() == CellType.FORMULA
                ? cell.getCachedFormulaResultType() : cell.getCellType();
        return switch (type) {
            case STRING -> cell.getStringCellValue().trim();
            case NUMERIC -> DateUtil.isCellDateFormatted(cell)
                    ? new DataFormatter(Constants.LOCALE).formatCellValue(cell).trim()
                    : BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
            case BOOLEAN -> cell.getBooleanCellValue() ? "Evet" : "Hayır";
            default -> "";
        };
    }

    private boolean isBlankRow(OrtFiyatTarifesiImportRow row) {
        return StringUtil.isBlank(row.getYearText())
                && StringUtil.isBlank(row.getPriceText())
                && StringUtil.isBlank(row.getDescription());
    }

    /**
     * Onizleme satirlarini is kurallari ve veritabani ile dogrular.
     * Hatali satirlar aktarilmaz; satir uzerinde hata mesajlari biriktirilir.
     */
    public void validate(List<OrtFiyatTarifesiImportRow> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        for (OrtFiyatTarifesiImportRow row : rows) {
            resolveYear(row);
        }

        Map<String, Long> keyCounts = rows.stream()
                .filter(row -> row.getYear() != null)
                .map(row -> tariffKey(row.getYear(), row.getDescription()))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        Set<String> existingKeys = ortFiyatTarifesiService.findAllActive().stream()
                .map(tarife -> tariffKey(tarife.getYil(), tarife.getAciklama()))
                .collect(Collectors.toSet());

        for (OrtFiyatTarifesiImportRow row : rows) {
            resolvePrice(row);
            if (row.getYear() != null) {
                String key = tariffKey(row.getYear(), row.getDescription());
                row.setUpdate(existingKeys.contains(key));
                if (keyCounts.getOrDefault(key, 0L) > 1) {
                    row.addError(format("fiyatTarifesiKayitTekrar", row.getYear(),
                            StringUtil.isBlank(row.getDescription()) ? "-" : row.getDescription().trim()));
                }
            }
            if (!StringUtil.isBlank(row.getDescription())
                    && row.getDescription().length() > DESCRIPTION_MAX_LENGTH) {
                row.addError(format("iceAktarUzunAlan", FacesUtil.message("aciklamaText"), DESCRIPTION_MAX_LENGTH));
            }
        }
    }

    /**
     * Tarife kaydinin benzersizlik anahtari: yil + aciklama.
     */
    private String tariffKey(Integer year, String description) {
        String normalizedDescription = StringUtil.isBlank(description) ? "" : description.trim();
        return year + "|" + normalizedDescription;
    }

    private void resolveYear(OrtFiyatTarifesiImportRow row) {
        if (StringUtil.isBlank(row.getYearText())) {
            row.addError(FacesUtil.message("yilZorunlu"));
            return;
        }
        try {
            int year = parseDecimal(row.getYearText()).intValueExact();
            if (year < MIN_YEAR || year > MAX_YEAR) {
                row.addError(format("yilGecersiz", row.getYearText()));
            } else {
                row.setYear(year);
            }
        } catch (ArithmeticException | NumberFormatException ex) {
            row.addError(format("yilGecersiz", row.getYearText()));
        }
    }

    private void resolvePrice(OrtFiyatTarifesiImportRow row) {
        if (StringUtil.isBlank(row.getPriceText())) {
            row.addError(FacesUtil.message("fiyatZorunlu"));
            return;
        }
        String price = row.getPriceText().trim();
        if (price.length() > PRICE_MAX_LENGTH) {

            row.addError(format("iceAktarUzunAlan", FacesUtil.message("fiyatText"), PRICE_MAX_LENGTH));
        } else {

            row.setPriceText(price);
        }
    }

    private BigDecimal parseDecimal(String text) {
        String value = text.trim().replace(" ", "");
        if (value.contains(",") && value.contains(".")) {
            value = value.replace(".", "").replace(',', '.');
        } else if (value.contains(",")) {
            value = value.replace(',', '.');
        }
        return new BigDecimal(value);
    }

    /**
     * Gecerli satirlari kaydeder. Yil ve aciklama ayni olan kayit varsa yalnizca
     * fiyat guncellenir, yoksa yeni kayit eklenir. Tek bir islem (transaction) icinde calisir.
     */
    public ImportResult importRows(List<OrtFiyatTarifesiImportRow> rows) {
        if (rows == null || rows.isEmpty()) {
            return new ImportResult(0, 0);
        }
        int created = 0;
        int updated = 0;
        for (OrtFiyatTarifesiImportRow row : rows) {
            if (!row.isValid()) {
                continue;
            }
            String description = blankToNull(row.getDescription());
            String price = row.getPriceText().trim();
            OrtFiyatTarifesi tarife = ortFiyatTarifesiService.findByYearAndDescription(row.getYear(), description);
            if (tarife == null) {
                tarife = new OrtFiyatTarifesi();
                tarife.setYil(row.getYear());
                tarife.setFiyat(price);
                tarife.setAciklama(description);
                em.persist(tarife);
                created++;
            } else {
                tarife.setFiyat(price);
                em.merge(tarife);
                updated++;
            }
        }
        em.flush();
        return new ImportResult(created, updated);
    }

    private String blankToNull(String value) {
        return StringUtil.isBlank(value) ? null : value.trim();
    }

    private static String normalizeText(String value) {
        if (value == null) {
            return "";
        }
        String text = value.trim().toLowerCase(Constants.LOCALE);
        text = text.replace('ı', 'i')
                .replace('ş', 's')
                .replace('ğ', 'g')
                .replace('ü', 'u')
                .replace('ö', 'o')
                .replace('ç', 'c')
                .replace('â', 'a')
                .replace('î', 'i')
                .replace('û', 'u');
        return text.replaceAll("[^a-z0-9]+", " ").trim();
    }

    private String format(String key, Object... arguments) {
        return MessageFormat.format(FacesUtil.message(key), arguments);
    }
}
