package tr.bel.gaziantep.bysweb.moduls.stokyonetimi.service;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import tr.bel.gaziantep.bysweb.core.utils.Constants;
import tr.bel.gaziantep.bysweb.core.utils.FacesUtil;
import tr.bel.gaziantep.bysweb.core.utils.StringUtil;
import tr.bel.gaziantep.bysweb.moduls.stokyonetimi.dto.StStokImportRow;
import tr.bel.gaziantep.bysweb.moduls.stokyonetimi.entity.StBirim;
import tr.bel.gaziantep.bysweb.moduls.stokyonetimi.entity.StStok;
import tr.bel.gaziantep.bysweb.moduls.stokyonetimi.entity.StStokBarkod;
import tr.bel.gaziantep.bysweb.moduls.stokyonetimi.entity.StStokKategori;

import java.io.*;
import java.math.BigDecimal;
import java.text.MessageFormat;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Stok kartlarinin Excel dosyasindan ice aktarilmasi.
 * Sablon uretimi, dosya cozumleme, onizleme dogrulamasi ve aktarim islemlerini yurutur.
 *
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.34.0
 * @since 14.12.2026 08:36
 */
@Stateless
public class StStokImportService implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final String SHEET_STOK = "Stok Kartları";
    private static final String SHEET_KATEGORI = "Kategoriler";
    private static final String SHEET_BIRIM = "Birimler";
    private static final String SHEET_KILAVUZ = "Kılavuz";

    private static final String FIELD_MALZEME_KODU = "malzemeKodu";
    private static final String FIELD_STOK_KODU = "stokKodu";
    private static final String FIELD_STOK_ADI = "stokAdi";
    private static final String FIELD_MARKA = "marka";
    private static final String FIELD_MODEL = "model";
    private static final String FIELD_KATEGORI = "kategori";
    private static final String FIELD_BIRIM = "birim";
    private static final String FIELD_KDV = "kdvOrani";
    private static final String FIELD_KRITIK = "kritikStok";
    private static final String FIELD_BARKOD = "barkod";
    private static final String FIELD_SERI = "seriNoTakibi";
    private static final String FIELD_SKT = "sktTakibi";
    private static final String FIELD_ACIKLAMA = "aciklama";

    private static final List<String> TEMPLATE_FIELDS = List.of(
            FIELD_MALZEME_KODU, FIELD_STOK_KODU, FIELD_STOK_ADI, FIELD_MARKA, FIELD_MODEL,
            FIELD_KATEGORI, FIELD_BIRIM, FIELD_KDV, FIELD_KRITIK, FIELD_BARKOD,
            FIELD_SERI, FIELD_SKT, FIELD_ACIKLAMA);

    private static final String[] TEMPLATE_HEADERS = {
            "Malzeme Kodu", "Stok Kodu", "Stok Adı", "Marka", "Model", "Kategori", "Birim",
            "KDV Oranı", "Kritik Stok", "Barkod", "Seri No Takibi", "SKT Takibi", "Açıklama"};

    private static final int[] TEMPLATE_WIDTHS = {18, 18, 40, 20, 20, 25, 15, 12, 15, 20, 15, 15, 50};

    private static final Map<String, String> HEADER_ALIASES = new HashMap<>();

    private static final Set<String> TRUE_VALUES = Set.of("evet", "e", "true", "1", "var", "x", "yes");
    private static final Set<String> FALSE_VALUES = Set.of("hayir", "h", "false", "0", "yok", "no");

    static {
        addAlias(FIELD_MALZEME_KODU, "malzeme kodu", "malzeme kod", "malzeme kodu", "material code", "malzeme no");
        addAlias(FIELD_STOK_KODU, "stok kodu", "stok kod", "stok no", "stock code");
        addAlias(FIELD_STOK_ADI, "stok adi", "stok ad", "malzeme adi", "urun adi", "stock name");
        addAlias(FIELD_MARKA, "marka", "brand");
        addAlias(FIELD_MODEL, "model");
        addAlias(FIELD_KATEGORI, "kategori", "kategori adi", "urun grubu", "stok kategorisi", "grup", "category");
        addAlias(FIELD_BIRIM, "birim", "birim adi", "olcu birimi", "unit");
        addAlias(FIELD_KDV, "kdv", "kdv orani", "kdv oran", "vergi orani", "vat");
        addAlias(FIELD_KRITIK, "kritik stok", "kritik seviye", "kritik miktar", "critical stock");
        addAlias(FIELD_BARKOD, "barkod", "barkod no", "barcode");
        addAlias(FIELD_SERI, "seri no takibi", "seri takibi", "seri no takip", "seri no");
        addAlias(FIELD_SKT, "skt takibi", "skt takip", "son kullanma takibi", "son kullanma tarihi takibi");
        addAlias(FIELD_ACIKLAMA, "aciklama", "not", "notlar", "description");
    }

    private static void addAlias(String field, String... aliases) {
        for (String alias : aliases) {
            HEADER_ALIASES.put(normalizeText(alias), field);
        }
    }

    @Inject
    private StStokService stStokService;

    @PersistenceContext(unitName = Constants.UNIT_NAME)
    private EntityManager em;

    /**
     * Kullaniciya indirilmek uzere bos stok karti sablonu uretir.
     * Icerik: stok kartlari sayfasi, mevcut kategori/birim listeleri ve kilavuz.
     */
    public byte[] createTemplate() {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            CellStyle headerStyle = createHeaderStyle(workbook);
            Sheet sheet = workbook.createSheet(SHEET_STOK);
            Row headerRow = sheet.createRow(0);
            headerRow.setHeightInPoints(20);
            for (int i = 0; i < TEMPLATE_HEADERS.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(TEMPLATE_HEADERS[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, TEMPLATE_WIDTHS[i] * 256);
            }
            sheet.createFreezePane(0, 1);

            DataValidationHelper validationHelper = sheet.getDataValidationHelper();
            DataValidationConstraint yesNoConstraint = validationHelper.createExplicitListConstraint(new String[]{"Evet", "Hayır"});
            CellRangeAddressList yesNoRange = new CellRangeAddressList(1, 1000, 10, 11);
            DataValidation yesNoValidation = validationHelper.createValidation(yesNoConstraint, yesNoRange);
            yesNoValidation.setShowErrorBox(true);
            yesNoValidation.setSuppressDropDownArrow(true);
            sheet.addValidationData(yesNoValidation);

            createReferenceSheet(workbook, headerStyle, SHEET_KATEGORI, "Kod", "Ad",
                    em.createQuery("SELECT k FROM StStokKategori k WHERE k.aktif = true ORDER BY k.ad", StStokKategori.class)
                            .getResultList().stream()
                            .map(k -> new String[]{valueOrEmpty(k.getKod()), valueOrEmpty(k.getAd())})
                            .toList());

            createReferenceSheet(workbook, headerStyle, SHEET_BIRIM, "Kod", "Ad",
                    em.createQuery("SELECT b FROM StBirim b WHERE b.aktif = true ORDER BY b.ad", StBirim.class)
                            .getResultList().stream()
                            .map(b -> new String[]{valueOrEmpty(b.getKod()), valueOrEmpty(b.getAd())})
                            .toList());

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
        return style;
    }

    private void createReferenceSheet(Workbook workbook, CellStyle headerStyle, String sheetName,
                                      String firstHeader, String secondHeader, List<String[]> rows) {
        Sheet sheet = workbook.createSheet(sheetName);
        Row header = sheet.createRow(0);
        Cell first = header.createCell(0);
        first.setCellValue(firstHeader);
        first.setCellStyle(headerStyle);
        Cell second = header.createCell(1);
        second.setCellValue(secondHeader);
        second.setCellStyle(headerStyle);
        sheet.setColumnWidth(0, 20 * 256);
        sheet.setColumnWidth(1, 45 * 256);
        sheet.createFreezePane(0, 1);

        int rowIndex = 1;
        for (String[] values : rows) {
            Row row = sheet.createRow(rowIndex++);
            row.createCell(0).setCellValue(values[0]);
            row.createCell(1).setCellValue(values[1]);
        }
    }

    private void createGuideSheet(Workbook workbook, CellStyle headerStyle) {
        Sheet sheet = workbook.createSheet(SHEET_KILAVUZ);
        Row header = sheet.createRow(0);
        Cell first = header.createCell(0);
        first.setCellValue("Kolon");
        first.setCellStyle(headerStyle);
        Cell second = header.createCell(1);
        second.setCellValue("Açıklama");
        second.setCellStyle(headerStyle);
        sheet.setColumnWidth(0, 25 * 256);
        sheet.setColumnWidth(1, 90 * 256);

        String[][] notes = {
                {"Malzeme Kodu", "Tekil olmalıdır. Boş bırakılabilir; daha sonra stok kartı düzenlenerek girilebilir."},
                {"Stok Kodu", "Tekil olmalıdır. Boş bırakılabilir."},
                {"Stok Adı", "Zorunludur."},
                {"Kategori", "Sistemde kayıtlı kategori adı veya kodu yazılmalıdır. Boş bırakılabilir. (Kategoriler sayfasına bakınız)"},
                {"Birim", "Sistemde kayıtlı birim adı veya kodu yazılmalıdır. Boş bırakılabilir. (Birimler sayfasına bakınız)"},
                {"KDV Oranı", "0-100 arasında tam sayı olmalıdır. Boş bırakılabilir."},
                {"Kritik Stok", "Sıfır veya pozitif sayı olmalıdır. Boş bırakılabilir."},
                {"Barkod", "Tekil olmalıdır. Boş bırakılabilir."},
                {"Seri No Takibi", "Evet veya Hayır yazılmalıdır."},
                {"SKT Takibi", "Evet veya Hayır yazılmalıdır."},
                {"Açıklama", "Serbest metin."},
                {"Aktarım", "İlk satır başlık satırıdır. Başlıkları değiştirmeyiniz. Aktarım öncesi önizleme yapılır, hatalı satırlar aktarılmaz."}};

        int rowIndex = 1;
        for (String[] note : notes) {
            Row row = sheet.createRow(rowIndex++);
            row.createCell(0).setCellValue(note[0]);
            row.createCell(1).setCellValue(note[1]);
        }
    }

    /**
     * Yuklenen Excel dosyasini cozumler. Deger dogrulamasi {@link #validate(List)} ile yapilir.
     */
    public List<StStokImportRow> parse(InputStream inputStream) throws IOException {
        List<StStokImportRow> rows = new ArrayList<>();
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
                StStokImportRow importRow = readRow(row, columns, headerless);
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
            if (columns.containsKey(FIELD_STOK_ADI) || columns.size() >= 2) {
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

    private StStokImportRow readRow(Row row, Map<String, Integer> columns, boolean headerless) {
        StStokImportRow importRow = new StStokImportRow();
        importRow.setRowNumber(row.getRowNum());
        importRow.setMalzemeKodu(cellText(row, columnIndex(columns, FIELD_MALZEME_KODU, 0, headerless)));
        importRow.setStokKodu(cellText(row, columnIndex(columns, FIELD_STOK_KODU, 1, headerless)));
        importRow.setStokAdi(cellText(row, columnIndex(columns, FIELD_STOK_ADI, 2, headerless)));
        importRow.setMarka(cellText(row, columnIndex(columns, FIELD_MARKA, 3, headerless)));
        importRow.setModel(cellText(row, columnIndex(columns, FIELD_MODEL, 4, headerless)));
        importRow.setKategoriAdi(cellText(row, columnIndex(columns, FIELD_KATEGORI, 5, headerless)));
        importRow.setBirimAdi(cellText(row, columnIndex(columns, FIELD_BIRIM, 6, headerless)));
        importRow.setKdvOraniText(cellText(row, columnIndex(columns, FIELD_KDV, 7, headerless)));
        importRow.setKritikStokText(cellText(row, columnIndex(columns, FIELD_KRITIK, 8, headerless)));
        importRow.setBarkod(cellText(row, columnIndex(columns, FIELD_BARKOD, 9, headerless)));
        importRow.setSeriNoTakibiText(cellText(row, columnIndex(columns, FIELD_SERI, 10, headerless)));
        importRow.setSktTakibiText(cellText(row, columnIndex(columns, FIELD_SKT, 11, headerless)));
        importRow.setAciklama(cellText(row, columnIndex(columns, FIELD_ACIKLAMA, 12, headerless)));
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

    private boolean isBlankRow(StStokImportRow row) {
        return StringUtil.isBlank(row.getMalzemeKodu())
                && StringUtil.isBlank(row.getStokKodu())
                && StringUtil.isBlank(row.getStokAdi())
                && StringUtil.isBlank(row.getMarka())
                && StringUtil.isBlank(row.getModel())
                && StringUtil.isBlank(row.getKategoriAdi())
                && StringUtil.isBlank(row.getBirimAdi())
                && StringUtil.isBlank(row.getKdvOraniText())
                && StringUtil.isBlank(row.getKritikStokText())
                && StringUtil.isBlank(row.getBarkod())
                && StringUtil.isBlank(row.getSeriNoTakibiText())
                && StringUtil.isBlank(row.getSktTakibiText())
                && StringUtil.isBlank(row.getAciklama());
    }

    /**
     * Onizleme satirlarini veritabani ve is kurallari ile dogrular.
     * Hatali satirlar aktarilmaz; satir uzerinde hata mesajlari biriktirilir.
     */
    public void validate(List<StStokImportRow> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        Set<String> existingMalzemeKodlari = loadCodes("SELECT s.malzemeKodu FROM StStok s WHERE s.aktif = true AND s.malzemeKodu IS NOT NULL AND s.malzemeKodu <> ''");
        Set<String> existingStokKodlari = loadCodes("SELECT s.stokKodu FROM StStok s WHERE s.aktif = true AND s.stokKodu IS NOT NULL AND s.stokKodu <> ''");
        Set<String> existingStokAdlari = loadCodes("SELECT s.stokAdi FROM StStok s WHERE s.aktif = true AND s.stokAdi IS NOT NULL AND s.stokAdi <> ''");
        Set<String> existingBarkodlar = loadCodes("SELECT b.barkod FROM StStokBarkod b WHERE b.aktif = true AND b.barkod IS NOT NULL AND b.barkod <> ''");

        Map<String, StStokKategori> kategoriByAd = new HashMap<>();
        Map<String, StStokKategori> kategoriByKod = new HashMap<>();
        for (StStokKategori kategori : em.createQuery("SELECT k FROM StStokKategori k WHERE k.aktif = true", StStokKategori.class).getResultList()) {
            if (!StringUtil.isBlank(kategori.getAd())) {
                kategoriByAd.putIfAbsent(normalizeText(kategori.getAd()), kategori);
            }
            if (!StringUtil.isBlank(kategori.getKod())) {
                kategoriByKod.putIfAbsent(normalizeText(kategori.getKod()), kategori);
            }
        }

        Map<String, StBirim> birimByAd = new HashMap<>();
        Map<String, StBirim> birimByKod = new HashMap<>();
        for (StBirim birim : em.createQuery("SELECT b FROM StBirim b WHERE b.aktif = true", StBirim.class).getResultList()) {
            if (!StringUtil.isBlank(birim.getAd())) {
                birimByAd.putIfAbsent(normalizeText(birim.getAd()), birim);
            }
            if (!StringUtil.isBlank(birim.getKod())) {
                birimByKod.putIfAbsent(normalizeText(birim.getKod()), birim);
            }
        }

        Map<String, Long> malzemeKoduCounts = countOccurrences(rows, StStokImportRow::getMalzemeKodu);
        Map<String, Long> stokKoduCounts = countOccurrences(rows, StStokImportRow::getStokKodu);
        Map<String, Long> stokAdiCounts = countOccurrences(rows, StStokImportRow::getStokAdi);
        Map<String, Long> barkodCounts = countOccurrences(rows, StStokImportRow::getBarkod);

        for (StStokImportRow row : rows) {
            clean(row);

            if (StringUtil.isBlank(row.getStokAdi())) {
                row.addError(FacesUtil.message("iceAktarStokAdiZorunlu"));
            }
            validateLength(row, "Stok Adı", row.getStokAdi(), 200);

            String stokAdi = normalizeCode(row.getStokAdi());
            if (!stokAdi.isEmpty()) {
                if (existingStokAdlari.contains(stokAdi)) {
                    row.addError(format("iceAktarStokAdiMevcut", row.getStokAdi()));
                } else if (stokAdiCounts.getOrDefault(stokAdi, 0L) > 1) {
                    row.addError(format("iceAktarStokAdiTekrar", row.getStokAdi()));
                }
            }
            validateLength(row, "Marka", row.getMarka(), 100);
            validateLength(row, "Model", row.getModel(), 100);

            String malzemeKodu = normalizeCode(row.getMalzemeKodu());
            if (!malzemeKodu.isEmpty()) {
                validateLength(row, "Malzeme Kodu", row.getMalzemeKodu(), 50);
                if (existingMalzemeKodlari.contains(malzemeKodu)) {
                    row.addError(format("iceAktarMalzemeKoduMevcut", row.getMalzemeKodu()));
                } else if (malzemeKoduCounts.getOrDefault(malzemeKodu, 0L) > 1) {
                    row.addError(format("iceAktarMalzemeKoduTekrar", row.getMalzemeKodu()));
                }
            }

            String stokKodu = normalizeCode(row.getStokKodu());
            if (!stokKodu.isEmpty()) {
                validateLength(row, "Stok Kodu", row.getStokKodu(), 50);
                if (existingStokKodlari.contains(stokKodu)) {
                    row.addError(format("iceAktarStokKoduMevcut", row.getStokKodu()));
                } else if (stokKoduCounts.getOrDefault(stokKodu, 0L) > 1) {
                    row.addError(format("iceAktarStokKoduTekrar", row.getStokKodu()));
                }
            }

            String barkod = normalizeCode(row.getBarkod());
            if (!barkod.isEmpty()) {
                validateLength(row, "Barkod", row.getBarkod(), 50);
                if (existingBarkodlar.contains(barkod)) {
                    row.addError(format("iceAktarBarkodMevcut", row.getBarkod()));
                } else if (barkodCounts.getOrDefault(barkod, 0L) > 1) {
                    row.addError(format("iceAktarBarkodTekrar", row.getBarkod()));
                }
            }

            resolveKategori(row, kategoriByAd, kategoriByKod);
            resolveBirim(row, birimByAd, birimByKod);
            resolveKdvOrani(row);
            resolveKritikStok(row);
            resolveYesNo(row, "Seri No Takibi", row.getSeriNoTakibiText(), row::setSeriNoTakibi);
            resolveYesNo(row, "SKT Takibi", row.getSktTakibiText(), row::setSktTakibi);
        }
    }

    private void clean(StStokImportRow row) {
        row.setMalzemeKodu(trimToEmpty(row.getMalzemeKodu()));
        row.setStokKodu(trimToEmpty(row.getStokKodu()));
        row.setStokAdi(trimToEmpty(row.getStokAdi()));
        row.setMarka(trimToEmpty(row.getMarka()));
        row.setModel(trimToEmpty(row.getModel()));
        row.setKategoriAdi(trimToEmpty(row.getKategoriAdi()));
        row.setBirimAdi(trimToEmpty(row.getBirimAdi()));
        row.setKdvOraniText(trimToEmpty(row.getKdvOraniText()));
        row.setKritikStokText(trimToEmpty(row.getKritikStokText()));
        row.setBarkod(trimToEmpty(row.getBarkod()));
        row.setSeriNoTakibiText(trimToEmpty(row.getSeriNoTakibiText()));
        row.setSktTakibiText(trimToEmpty(row.getSktTakibiText()));
        row.setAciklama(trimToEmpty(row.getAciklama()));
    }

    private void validateLength(StStokImportRow row, String label, String value, int maxLength) {
        if (value != null && value.length() > maxLength) {
            row.addError(format("iceAktarUzunAlan", label, String.valueOf(maxLength)));
        }
    }

    private void resolveKategori(StStokImportRow row, Map<String, StStokKategori> byAd, Map<String, StStokKategori> byKod) {
        if (StringUtil.isBlank(row.getKategoriAdi())) {
            return;
        }
        String key = normalizeText(row.getKategoriAdi());
        StStokKategori kategori = byAd.get(key);
        if (kategori == null) {
            kategori = byKod.get(key);
        }
        if (kategori == null) {
            row.addError(format("iceAktarKategoriBulunamadi", row.getKategoriAdi()));
        } else {
            row.setKategoriId(kategori.getId());
        }
    }

    private void resolveBirim(StStokImportRow row, Map<String, StBirim> byAd, Map<String, StBirim> byKod) {
        if (StringUtil.isBlank(row.getBirimAdi())) {
            return;
        }
        String key = normalizeText(row.getBirimAdi());
        StBirim birim = byAd.get(key);
        if (birim == null) {
            birim = byKod.get(key);
        }
        if (birim == null) {
            row.addError(format("iceAktarBirimBulunamadi", row.getBirimAdi()));
        } else {
            row.setBirimId(birim.getId());
        }
    }

    private void resolveKdvOrani(StStokImportRow row) {
        if (StringUtil.isBlank(row.getKdvOraniText())) {
            return;
        }
        try {
            int value = parseDecimal(row.getKdvOraniText()).intValueExact();
            if (value < 0 || value > 100) {
                row.addError(FacesUtil.message("iceAktarKdvAralik"));
            } else {
                row.setKdvOrani(value);
            }
        } catch (ArithmeticException | NumberFormatException ex) {
            row.addError(format("iceAktarGecersizSayi", "KDV Oranı", row.getKdvOraniText()));
        }
    }

    private void resolveKritikStok(StStokImportRow row) {
        if (StringUtil.isBlank(row.getKritikStokText())) {
            return;
        }
        try {
            BigDecimal value = parseDecimal(row.getKritikStokText());
            if (value.compareTo(BigDecimal.ZERO) < 0) {
                row.addError(format("iceAktarNegatifOlamaz", "Kritik Stok"));
            } else {
                row.setKritikStok(value);
            }
        } catch (NumberFormatException ex) {
            row.addError(format("iceAktarGecersizSayi", "Kritik Stok", row.getKritikStokText()));
        }
    }

    private void resolveYesNo(StStokImportRow row, String label, String text, java.util.function.Consumer<Boolean> setter) {
        if (StringUtil.isBlank(text)) {
            setter.accept(Boolean.FALSE);
            return;
        }
        String normalized = normalizeText(text);
        if (TRUE_VALUES.contains(normalized)) {
            setter.accept(Boolean.TRUE);
        } else if (FALSE_VALUES.contains(normalized)) {
            setter.accept(Boolean.FALSE);
        } else {
            row.addError(format("iceAktarGecersizEvetHayir", label, text));
        }
    }

    private BigDecimal parseDecimal(String text) {
        String value = text.trim();
        if (value.contains(",") && value.contains(".")) {
            value = value.replace(".", "").replace(',', '.');
        } else if (value.contains(",")) {
            value = value.replace(',', '.');
        }
        return new BigDecimal(value);
    }

    /**
     * Gecerli satirlari yeni stok karti olarak kaydeder. Tek bir islem (transaction) icinde calisir.
     *
     * @return aktarilan kayit sayisi
     */
    public int importRows(List<StStokImportRow> rows) {
        if (rows == null || rows.isEmpty()) {
            return 0;
        }
        int created = 0;
        String nextMalzemeKodu = stStokService.getNextMalzemeKodu();
        Set<String> usedMalzemeKodlari = loadCodes("SELECT s.malzemeKodu FROM StStok s WHERE s.aktif = true AND s.malzemeKodu IS NOT NULL AND s.malzemeKodu <> ''");
        for (StStokImportRow row : rows) {
            if (row.isValid() && !StringUtil.isBlank(row.getMalzemeKodu())) {
                usedMalzemeKodlari.add(normalizeCode(row.getMalzemeKodu()));
            }
        }
        for (StStokImportRow row : rows) {
            if (!row.isValid()) {
                continue;
            }
            StStok stok = new StStok();
            String malzemeKodu = blankToNull(row.getMalzemeKodu());
            if (malzemeKodu == null) {
                malzemeKodu = nextAvailableMalzemeKodu(nextMalzemeKodu, usedMalzemeKodlari);
                usedMalzemeKodlari.add(normalizeCode(malzemeKodu));

                nextMalzemeKodu = stStokService.incrementMalzemeKodu(malzemeKodu);
            } else {
                malzemeKodu = malzemeKodu.trim();
            }
            stok.setMalzemeKodu(malzemeKodu);
            stok.setStokKodu(blankToNull(row.getStokKodu()));
            stok.setStokAdi(row.getStokAdi());
            stok.setMarka(blankToNull(row.getMarka()));
            stok.setModel(blankToNull(row.getModel()));
            stok.setKdvOrani(row.getKdvOrani());
            stok.setKritikStok(row.getKritikStok());
            stok.setSeriNoTakibi(row.isSeriNoTakibi());
            stok.setSktTakibi(row.isSktTakibi());
            stok.setAciklama(blankToNull(row.getAciklama()));
            if (row.getKategoriId() != null) {
                stok.setStStokKategori(em.getReference(StStokKategori.class, row.getKategoriId()));
            }
            if (row.getBirimId() != null) {
                stok.setStBirim(em.getReference(StBirim.class, row.getBirimId()));
            }
            if (!StringUtil.isBlank(row.getBarkod())) {
                StStokBarkod barkod = new StStokBarkod();
                barkod.setBarkod(row.getBarkod().trim());
                barkod.setStStok(stok);
                stok.getStokBarkodList().add(barkod);
            }
            em.persist(stok);
            created++;
        }
        em.flush();
        return created;
    }

    private String nextAvailableMalzemeKodu(String candidate, Set<String> usedCodes) {
        String next = candidate;
        int guard = 0;
        while (usedCodes.contains(normalizeCode(next)) && guard < 10000) {
            next = stStokService.incrementMalzemeKodu(next);
            guard++;
        }
        return next;
    }

    private Set<String> loadCodes(String query) {
        return em.createQuery(query, String.class)
                .getResultList()
                .stream()
                .map(this::normalizeCode)
                .filter(code -> !code.isEmpty())
                .collect(Collectors.toCollection(HashSet::new));
    }

    private Map<String, Long> countOccurrences(List<StStokImportRow> rows, Function<StStokImportRow, String> getter) {
        return rows.stream()
                .map(getter)
                .filter(value -> !StringUtil.isBlank(value))
                .map(this::normalizeCode)
                .filter(code -> !code.isEmpty())
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
    }

    private String normalizeCode(String value) {
        return value == null ? "" : value.trim().toLowerCase(Constants.LOCALE);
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

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private String blankToNull(String value) {
        return StringUtil.isBlank(value) ? null : value.trim();
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }

    private String format(String key, Object... arguments) {
        return MessageFormat.format(FacesUtil.message(key), arguments);
    }
}