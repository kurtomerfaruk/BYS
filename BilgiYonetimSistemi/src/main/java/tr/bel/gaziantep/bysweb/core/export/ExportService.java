package tr.bel.gaziantep.bysweb.core.export;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.*;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import net.sf.jasperreports.engine.design.*;
import net.sf.jasperreports.engine.export.JRCsvExporter;
import net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter;
import net.sf.jasperreports.engine.type.HorizontalTextAlignEnum;
import net.sf.jasperreports.engine.type.ModeEnum;
import net.sf.jasperreports.engine.type.TextAdjustEnum;
import net.sf.jasperreports.engine.type.VerticalTextAlignEnum;
import net.sf.jasperreports.export.*;
import org.primefaces.component.datatable.DataTable;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.SortMeta;
import org.primefaces.model.SortOrder;
import tr.bel.gaziantep.bysweb.core.enums.bys.EnumRaporTuru;
import tr.bel.gaziantep.bysweb.core.enums.sistemyonetimi.EnumSyVeriTipi;
import tr.bel.gaziantep.bysweb.core.service.EnumService;
import tr.bel.gaziantep.bysweb.core.utils.*;
import tr.bel.gaziantep.bysweb.moduls.genel.dtos.GnlRaporDto;
import tr.bel.gaziantep.bysweb.moduls.genel.dtos.GnlRaporKolonDto;
import tr.bel.gaziantep.bysweb.moduls.sistemyonetimi.entity.SyKolon;
import tr.bel.gaziantep.bysweb.moduls.sistemyonetimi.entity.SyKullaniciKolon;
import tr.bel.gaziantep.bysweb.moduls.sistemyonetimi.entity.SyTablo;

import java.io.ByteArrayOutputStream;
import java.io.Serial;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.*;

/**
 * @author Omer Faruk KURT kurtomerfaruk@gmail.com
 * @version 1.33.0
 * @since 9.12.2026 15:30
 */
@Stateless
@Slf4j
public class ExportService implements java.io.Serializable {


    @Serial
    private static final long serialVersionUID = -4223762380552358325L;

    @Inject
    private EnumService enumService;

    @PersistenceContext(unitName = Constants.UNIT_NAME)
    private EntityManager em;

    public byte[] export(EnumRaporTuru reportType, DataTable dataTable, List<SyKullaniciKolon> kullaniciKolons, Class<?> itemClass) {
        try {
            // 1. Dinamik JPQL oluştur
            String jpql = buildDynamicJPQL(dataTable, kullaniciKolons, itemClass);
            if (jpql == null) {
                return null;
            }
            Query query = em.createQuery(jpql);

            System.out.println(jpql);

            // 2. Filtre parametrelerini bind et
            Map<String, FilterMeta> filter = dataTable.getFilterByAsMap();
            filter.entrySet().removeIf(entry -> entry.getValue().getFilterValue() == null);
            bindParameters(query, filter, kullaniciKolons, itemClass);

            // 3. Sorguyu çalıştır
            List<Object[]> results = query.getResultList();
            if (results.isEmpty()) {
                return null;
            }

            // 5. Sonuçları Map listesine çevir
            List<Map<String, Object>> data = convertResultsToMap(results, kullaniciKolons);

            // 6. GnlRaporDto oluştur (kullaniciKolons'tan)
            GnlRaporDto raporDto = buildRaporDtoFromKullaniciKolons(kullaniciKolons, reportType);

            // 7. Mevcut generateReport ile rapor üret
            return generateReport(data, raporDto);

        } catch (Exception e) {
            log.error("Dinamik rapor oluşturma hatası", e);
            throw new RuntimeException("Rapor oluşturulurken hata: " + e.getMessage(), e);
        }
    }

    private void bindParameters(Query query, Map<String, FilterMeta> filter, List<SyKullaniciKolon> kullaniciKolons, Class<?> itemClass) throws Exception {
        int paramIndex = 0;

        for (Map.Entry<String, FilterMeta> entry : filter.entrySet()) {
            FilterMeta filterMeta = entry.getValue();
            Object filterValue = filterMeta.getFilterValue();
            if (filterValue == null) continue;

            // Hangi kolona ait filtre olduğunu bul
            String filterField = filterMeta.getField();
            SyKullaniciKolon matchingKolon = kullaniciKolons.stream()
                    .filter(k -> k.getSyKolon().getFilterProperty().equals(filterField))
                    .findFirst()
                    .orElse(null);

            if (matchingKolon == null) continue;

            SyKolon kolon = matchingKolon.getSyKolon();

            // Match mode'u al (PrimeFaces FilterMeta'dan veya SyKullaniciKolon'dan)
            String matchMode = filterMeta.getMatchMode() != null ? filterMeta.getMatchMode().toString() : "EQUALS";
            if (matchingKolon.getFiltreEslesmeModu() != null) {
                matchMode = matchingKolon.getFiltreEslesmeModu().name();
            }

            // Değeri match mode'a göre dönüştür (LIKE pattern'ler için)
            Object valueForQuery = convertFilterValueForMatchMode(filterValue, matchMode);

            Object clss = Function.getFieldType(itemClass, filterField);

            Object convertedValue = convertParameterValue(
                    valueForQuery.toString(),
                    kolon.getTip(),
                    ((Class<?>) clss).getName()
            );

            // BETWEEN özel durumu - iki parametre gerektirir
            if ("BETWEEN".equalsIgnoreCase(matchMode) || "NOT_BETWEEN".equalsIgnoreCase(matchMode)) {
                // FilterMeta value'su genelde "start,end" formatındadır
                String[] betweenValues = filterValue.toString().split(",");
                if (betweenValues.length == 2) {
                    Object startVal = convertParameterValue(
                            betweenValues[0].trim(), kolon.getTip(),
                            kolon.getFiltreAnahtari() != null ? kolon.getFiltreAnahtari().name() : null
                    );
                    Object endVal = convertParameterValue(
                            betweenValues[1].trim(), kolon.getTip(),
                            kolon.getFiltreAnahtari() != null ? kolon.getFiltreAnahtari().name() : null
                    );
                    query.setParameter("param" + paramIndex + "_start", startVal);
                    query.setParameter("param" + paramIndex + "_end", endVal);
                }
            } else if ("IN".equalsIgnoreCase(matchMode) || "NOT_IN".equalsIgnoreCase(matchMode)) {
                // IN için liste gerekebilir
                if (convertedValue instanceof List) {
                    query.setParameter("param" + paramIndex, convertedValue);
                } else {
                    // Tek değer olarak gönder
                    query.setParameter("param" + paramIndex, convertedValue);
                }
            } else {
                query.setParameter("param" + paramIndex, convertedValue);
            }
            paramIndex++;
        }
    }

    private List<Map<String, Object>> convertResultsToMap(List<Object[]> results, List<SyKullaniciKolon> kullaniciKolons) {
        List<Map<String, Object>> mapList = new ArrayList<>();

        if (results == null || results.isEmpty() || kullaniciKolons == null || kullaniciKolons.isEmpty()) {
            return mapList;
        }

        // Sadece görünür kolonları al
        List<SyKullaniciKolon> visibleKolons = kullaniciKolons.stream()
                .filter(SyKullaniciKolon::isGorunurluk)
                .toList();

        for (Object[] rowArray : results) {
            Map<String, Object> rowMap = new HashMap<>();
            int columnCount = Math.min(visibleKolons.size(), rowArray.length);

            for (int i = 0; i < columnCount; i++) {
                SyKullaniciKolon kolon = visibleKolons.get(i);
                String alanAdi = kolon.getSyKolon().getColumnProperty();
                rowMap.put(alanAdi, rowArray[i]);
            }
            mapList.add(rowMap);
        }

        return mapList;
    }

    private GnlRaporDto buildRaporDtoFromKullaniciKolons(List<SyKullaniciKolon> kullaniciKolons, EnumRaporTuru reportType) {
        GnlRaporDto dto = new GnlRaporDto();
        dto.setRaporTuru(reportType);
        dto.setModulAdi(kullaniciKolons.isEmpty() ? "Rapor" : kullaniciKolons.get(0).getSyKolon().getSyTablo().getTabloAdi());
        dto.setKullaniciId(Util.getSyKullanici() != null ? Util.getSyKullanici().getId() : 0);
        dto.setRaporTarihi(LocalDate.now());

        List<GnlRaporKolonDto> kolonDtos = new ArrayList<>();
        for (SyKullaniciKolon kk : kullaniciKolons) {
            if (!kk.isGorunurluk()) continue;

            SyKolon kolon = kk.getSyKolon();
            GnlRaporKolonDto kolonDto = new GnlRaporKolonDto();
            kolonDto.setAlanAdi(kolon.getColumnProperty());
            kolonDto.setGorunurAdi(kolon.getBaslik());
            kolonDto.setVeriTipi(kolon.getTip());
            kolonDto.setGenislik(kk.getGenislik());
            kolonDtos.add(kolonDto);
        }
        dto.setKolonlar(kolonDtos);
        return dto;
    }

    private Object convertParameterValue(String value, EnumSyVeriTipi type, String lookupEnumClass) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        try {
            switch (type) {
                case ENUM:
                    if (lookupEnumClass != null && !lookupEnumClass.isEmpty()) {
                        return enumService.convertToEnum(lookupEnumClass, value);
                    }
                    return value;

                case MULTI_ENUM:
                    if (lookupEnumClass != null && !lookupEnumClass.isEmpty()) {
                        List<Object> enumList = new ArrayList<>();
                        String[] values = value.split(",");
                        for (String val : values) {
                            enumList.add(enumService.convertToEnum(lookupEnumClass, val.trim()));
                        }
                        return enumList;
                    }
                    return Arrays.asList(value.split(","));
                case INTEGER:
                    return Integer.parseInt(value);
                case LONG:
                    return Long.parseLong(value);
                case DOUBLE:
                    return Double.parseDouble(value);
                case BOOLEAN:
                    return Boolean.parseBoolean(value);
                case DATE:
                    SimpleDateFormat sdf = new SimpleDateFormat(FacesUtil.message("tarihFormat"));
                    return sdf.parse(value);
                case DATE_TIME:
                    SimpleDateFormat sdf2 = new SimpleDateFormat(FacesUtil.message("tarihSaatFormat"));
                    return sdf2.parse(value);
                default:
                    return value;
            }
        } catch (Exception e) {
            log.warn("Parametre dönüşüm hatası: {}", e.getMessage());
            return value;
        }
    }

    private String buildDynamicJPQL(DataTable dataTable, List<SyKullaniciKolon> kullaniciKolons, Class<?> itemClass) {
        Map<String, FilterMeta> filter = dataTable.getFilterByAsMap();
        filter.entrySet().removeIf(entry -> entry.getValue().getFilterValue() == null);
        Map<String, SortMeta> sort = dataTable.getSortByAsMap();
        sort.entrySet().removeIf(entry -> entry.getValue().getOrder() == SortOrder.UNSORTED);
        StringBuilder jpql = new StringBuilder("SELECT ");

        // Orijinal listeyi değiştirmemek için kopyala
        List<SyKullaniciKolon> visibleKolons = kullaniciKolons.stream()
                .filter(SyKullaniciKolon::isGorunurluk)
                .toList();

        // JOIN'leri takip etmek için kullanılan table seti
        Set<String> addedTables = new HashSet<>();

        if (visibleKolons.isEmpty()) {
            return null;
        }

        SyTablo tablo = visibleKolons.get(0).getSyKolon().getSyTablo();

        for (int i = 0; i < visibleKolons.size(); i++) {
            SyKullaniciKolon kolon = visibleKolons.get(i);
            if (!kolon.getSyKolon().getColumnProperty().contains(".")) {
                jpql.append(StringUtil.toCamelCase(tablo.getTabloAdi())).append(".");
            }
            jpql.append(kolon.getSyKolon().getColumnProperty());
            if (i < visibleKolons.size() - 1) {
                jpql.append(", ");
            }
        }


        if (tablo == null) {
            return null;
        }

        jpql.append(" FROM ").append(tablo.getTabloAdi()).append(" ").append(StringUtil.toCamelCase(tablo.getTabloAdi()));

//        // ManyToOne ilişkilerini tespit et ve JOIN ekle
//        Field[] fields = itemClass.getDeclaredFields();
//        for (Field field : fields) {
//            if (field.isAnnotationPresent(ManyToOne.class)) {
//                String fieldName = field.getName();
//                String type = field.getType().getSimpleName();
//
//                // Aynı entiteyi daha önce eklemedik kontrolü
//                boolean alreadyAdded = jpql.toString().contains(" JOIN " + itemClass.getSimpleName());
//                if (!alreadyAdded) {
//                    jpql.append(" JOIN ").append(type).append(" ").append(fieldName);
//                }
//            }
//        }

        // Eklenen JOIN yollarını takip et
        Map<String, String> joinedPaths = new LinkedHashMap<>();

// Görünür kolonlardaki ilişkileri tara
        for (SyKullaniciKolon kolon : visibleKolons) {

            String property = kolon.getSyKolon().getColumnProperty();

            buildJoins(
                    property,
                    itemClass,
                    StringUtil.toCamelCase(tablo.getTabloAdi()),
                    jpql,
                    joinedPaths
            );
        }

        if (!filter.isEmpty()) {
            jpql.append(" WHERE ").append(StringUtil.toCamelCase(tablo.getTabloAdi())).append(".aktif=true ");
            String buildSql = buildWhereCondition(filter, visibleKolons);
            if (StringUtil.isNotBlank(buildSql)) {
                jpql.append(" AND ").append(buildWhereCondition(filter, visibleKolons));
            }

        }

        // ORDER BY ekle
        if (!sort.isEmpty()) {
            jpql.append(" ORDER BY ");
            List<String> orderClauses = new ArrayList<>();
            for (Map.Entry<String, SortMeta> entry : sort.entrySet()) {
                String field = entry.getValue().getField();
                SortOrder order = entry.getValue().getOrder();
                String direction = order == SortOrder.ASCENDING ? "ASC" : "DESC";

                // Nested path (örn: gnlKisi.gnlIlce.tanim) içermiyorsa JOIN'leri ekle
                if (field != null && field.contains(".")) {
                    String[] segments = field.split("\\.");
                    // Her segment için tablo JOIN'i ekle (MAIN tablodan başlayarak)
                    for (int i = 1; i < segments.length; i++) {
                        String segment = segments[i];
                        // Segment'in ilk harfini büyütüp table name oluştur
                        String tableName = segment.substring(0, 1).toUpperCase() + segment.substring(1);
                        if (!addedTables.contains(tableName)) {
                            jpql.append(" JOIN ").append(tableName);
                            addedTables.add(tableName);
                        }
                    }
                    // Kolon property'yi kullan (tam yol ile)
                    SyKullaniciKolon matchingKolon = visibleKolons.stream()
                            .filter(k -> k.getSyKolon().getColumnProperty().equals(field))
                            .findFirst()
                            .orElse(null);
                    if (matchingKolon != null) {
                        orderClauses.add(matchingKolon.getSyKolon().getColumnProperty() + " " + direction);
                    } else {
                        // Eşleşme yoksa düz field'ı kullan ama zaten JOIN'ler eklenmiş
                        orderClauses.add(field + " " + direction);
                    }
                } else {
                    // Normal field - existing logic
                    SyKullaniciKolon matchingKolon = visibleKolons.stream()
                            .filter(k -> k.getSyKolon().getFilterProperty().equals(field)
                                    || k.getSyKolon().getColumnProperty().equals(field)
                                    || k.getSyKolon().getSortProperty().equals(field))
                            .findFirst()
                            .orElse(null);
                    if (matchingKolon != null) {
                        orderClauses.add(matchingKolon.getSyKolon().getColumnProperty() + " " + direction);
                    } else {
                        orderClauses.add(field + " " + direction);
                    }
                }
            }
            jpql.append(String.join(", ", orderClauses));
        }

        return jpql.toString();
    }

//    private void buildJoins(
//            String propertyPath,
//            Class<?> rootClass,
//            String rootAlias,
//            StringBuilder jpql,
//            Map<String, String> joinedPaths) {
//
//        String[] properties = propertyPath.split("\\.");
//
//        String currentAlias = rootAlias;
//        Class<?> currentClass = rootClass;
//
//        StringBuilder currentPath = new StringBuilder();
//
//        for (String property : properties) {
//
//            Field field = findField(currentClass, property);
//
//            if (field == null) {
//                break;
//            }
//
//            boolean relation =
//                    field.isAnnotationPresent(ManyToOne.class)
//                            || field.isAnnotationPresent(OneToOne.class)
//                            || field.isAnnotationPresent(OneToMany.class)
//                            || field.isAnnotationPresent(ManyToMany.class);
//
//            if (!relation) {
//                break;
//            }
//
//            if (!currentPath.isEmpty()) {
//                currentPath.append(".");
//            }
//
//            currentPath.append(property);
//
//            String path = currentPath.toString();
//
//            String alias = joinedPaths.get(path);
//
//            if (alias == null) {
//
//                // Alias olarak sadece ilişki alanının adını kullan
//                alias = property;
//
//                jpql.append(" LEFT JOIN ")
//                        .append(currentAlias)
//                        .append(".")
//                        .append(property)
//                        .append(" ")
//                        .append(alias);
//
//                joinedPaths.put(path, alias);
//            }
//
//            currentAlias = alias;
//
//            if (Collection.class.isAssignableFrom(field.getType())) {
//                currentClass = getCollectionGenericType(field);
//            } else {
//                currentClass = field.getType();
//            }
//        }
//    }

    private void buildJoins(
            String propertyPath,
            Class<?> rootClass,
            String rootAlias,
            StringBuilder jpql,
            Map<String, String> joinedPaths) {

        String[] properties = propertyPath.split("\\.");

        String currentAlias = rootAlias;
        Class<?> currentClass = rootClass;

        StringBuilder currentPath = new StringBuilder();

        for (String property : properties) {

            Field field = findField(currentClass, property);

            if (field == null) {
                break;
            }

            boolean relation =
                    field.isAnnotationPresent(ManyToOne.class)
                            || field.isAnnotationPresent(OneToOne.class)
                            || field.isAnnotationPresent(OneToMany.class)
                            || field.isAnnotationPresent(ManyToMany.class);

            if (!relation) {
                break;
            }

            if (!currentPath.isEmpty()) {
                currentPath.append(".");
            }

            currentPath.append(property);

            String path = currentPath.toString();

            String alias = joinedPaths.get(path);

            if (alias == null) {

                // Benzersiz alias oluştur
                alias = generateAlias(
                        property,
                        rootAlias,
                        joinedPaths
                );

                jpql.append(" LEFT JOIN ")
                        .append(currentAlias)
                        .append(".")
                        .append(property)
                        .append(" ")
                        .append(alias);

                joinedPaths.put(path, alias);
            }

            currentAlias = alias;

            if (Collection.class.isAssignableFrom(field.getType())) {
                currentClass = getCollectionGenericType(field);
            } else {
                currentClass = field.getType();
            }
        }
    }

    private String generateAlias(
            String property,
            String rootAlias,
            Map<String, String> joinedPaths) {

        Set<String> usedAliases = new HashSet<>();

        // Ana alias
        usedAliases.add(rootAlias);

        // Daha önce oluşturulan aliaslar
        usedAliases.addAll(joinedPaths.values());

        String alias = property;

        if (usedAliases.contains(alias)) {

            int index = 1;

            while (usedAliases.contains(property + index)) {
                index++;
            }

            alias = property + index;
        }

        return alias;
    }

    private Field findField(Class<?> clazz, String fieldName) {

        while (clazz != null && clazz != Object.class) {

            try {
                return clazz.getDeclaredField(fieldName);
            } catch (NoSuchFieldException e) {
                clazz = clazz.getSuperclass();
            }
        }

        return null;
    }

    private Class<?> getCollectionGenericType(Field field) {

        ParameterizedType type =
                (ParameterizedType) field.getGenericType();

        return (Class<?>) type.getActualTypeArguments()[0];
    }

    private String buildWhereCondition(Map<String, FilterMeta> filter, List<SyKullaniciKolon> visibleKolons) {

        StringJoiner conditions = new StringJoiner(" AND ");
        int index = 0;

        for (Map.Entry<String, FilterMeta> entry : filter.entrySet()) {

            String field = entry.getValue().getField();
            Object value = entry.getValue().getFilterValue();

            if (value == null) {
                continue;
            }

            // Kolonun filtre eşleşme modunu al
            String operator = "=";
            SyKullaniciKolon matchingKolon = visibleKolons.stream()
                    .filter(k -> k.getSyKolon().getFilterProperty().equals(field))
                    .findFirst()
                    .orElse(null);
            if (matchingKolon != null && matchingKolon.getSyKolon().getFiltreEslesmeModu() != null) {
                operator = matchingKolon.getSyKolon().getFiltreEslesmeModu().name();
            }

            conditions.add(buildWhereCondition(field, operator, index++));
        }

        return conditions.toString();
    }

    private String buildWhereCondition(String field, String operator, int index) {

        // PrimeFaces MatchMode enum değerlerini JPQL'e çevir
        return switch (operator.toUpperCase()) {
            case "BETWEEN" -> field + " BETWEEN :param" + index + "_start AND :param" + index + "_end";
            case "IN" -> field + " IN (:param" + index + ")";
            case "NOT_IN" -> field + " NOT IN (:param" + index + ")";
            case "STARTS_WITH" -> field + " LIKE :param" + index;
            case "ENDS_WITH" -> field + " LIKE :param" + index;
            case "CONTAINS" -> field + " LIKE :param" + index;
            case "NOT_CONTAINS" -> field + " NOT LIKE :param" + index;
            case "EXACT", "EQUALS" -> field + " = :param" + index;
            case "NOT_EXACT", "NOT_EQUALS" -> field + " != :param" + index;
            case "GREATER_THAN" -> field + " > :param" + index;
            case "GREATER_THAN_EQUALS" -> field + " >= :param" + index;
            case "LESS_THAN" -> field + " < :param" + index;
            case "LESS_THAN_EQUALS" -> field + " <= :param" + index;
            default -> field + " = :param" + index;
        };
    }

    private Object convertFilterValueForMatchMode(Object value, String operator) {
        if (value == null) return null;
        String strValue = value.toString();

        return switch (operator.toUpperCase()) {
            case "STARTS_WITH" -> strValue + "%";
            case "ENDS_WITH" -> "%" + strValue;
            case "CONTAINS" -> "%" + strValue + "%";
            case "NOT_CONTAINS" -> "%" + strValue + "%";
            default -> value;
        };
    }

    public byte[] generateReport(List<Map<String, Object>> data, GnlRaporDto raporIstek) {
        try {
            JasperDesign jasperDesign = createDynamicJasperDesign(raporIstek, data);

            JasperReport jasperReport = JasperCompileManager.compileReport(jasperDesign);

            Map<String, Object> parameters = prepareReportParameters(raporIstek);
            JRDataSource dataSource = new JRMapCollectionDataSource((Collection<Map<String, ?>>) (Collection<?>) data);


            JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, parameters, dataSource);

            return exportReport(jasperPrint, raporIstek.getRaporTuru());

        } catch (JRException e) {
            throw new RuntimeException("JasperReport hatası: " + e.getMessage(), e);
        }
    }


    private JasperDesign createDynamicJasperDesign(GnlRaporDto raporIstek, List<Map<String, Object>> data) throws JRException {

        JasperDesign design = new JasperDesign();
        design.setName("dynamic_report");
        design.setPageWidth(595);
        design.setPageHeight(842);
        design.setColumnWidth(555);
        design.setLeftMargin(20);
        design.setRightMargin(20);
        design.setTopMargin(20);
        design.setBottomMargin(20);

        design.setQuery(new JRDesignQuery());

        JRDesignBand header = new JRDesignBand();
        header.setHeight(30);
        design.setTitle(header);

        JRDesignStaticText headerSeq = new JRDesignStaticText();
        headerSeq.setX(0);
        headerSeq.setY(5);
        headerSeq.setWidth(50);
        headerSeq.setHeight(15);
        headerSeq.setHorizontalTextAlign(HorizontalTextAlignEnum.LEFT);
        headerSeq.setText("Sıra No");
        headerSeq.setMode(ModeEnum.TRANSPARENT);
        headerSeq.setPdfEncoding(Constants.CP1254);
        addLine(headerSeq);

        header.addElement(headerSeq);

        JRDesignBand detailBand = new JRDesignBand();
        detailBand.setHeight(15);

        JRDesignTextField sequenceField = new JRDesignTextField();
        sequenceField.setX(0);
        sequenceField.setY(0);
        sequenceField.setWidth(50);
        sequenceField.setHeight(15);
        sequenceField.setHorizontalTextAlign(HorizontalTextAlignEnum.LEFT);
        sequenceField.setVerticalTextAlign(VerticalTextAlignEnum.MIDDLE);
        sequenceField.setMode(ModeEnum.TRANSPARENT);

        addLine(sequenceField);

        sequenceField.setExpression(new JRDesignExpression("$V{REPORT_COUNT}"));

        detailBand.addElement(sequenceField);

        JRDesignSection detailSection = (JRDesignSection) design.getDetailSection();
        detailSection.addBand(detailBand);

        int xPos = 50;
        int columnWidth = 505 / raporIstek.getKolonlar().size();
        Map<String, Object> val = data.get(0);
        for (GnlRaporKolonDto kolon : raporIstek.getKolonlar()) {

            JRDesignField field = new JRDesignField();
            field.setName(kolon.getAlanAdi());
            Object valueClass = val.get(kolon.getAlanAdi());
            field.setValueClass(valueClass == null ? String.class : valueClass.getClass());
            design.addField(field);

            JRDesignStaticText headerText = new JRDesignStaticText();
            headerText.setX(xPos);
            headerText.setY(5);
            headerText.setWidth(columnWidth);
            headerText.setHeight(15);
            headerText.setHorizontalTextAlign(HorizontalTextAlignEnum.LEFT);
            headerText.setVerticalTextAlign(VerticalTextAlignEnum.MIDDLE);
            headerText.setText(kolon.getGorunurAdi());
            headerText.setPdfEncoding(Constants.CP1254);

            addLine(headerText);

            header.addElement(headerText);

            JRDesignTextField text = new JRDesignTextField();
            text.setX(xPos);
            text.setY(0);
            text.setWidth(columnWidth);
            text.setHeight(15);
            text.setHorizontalTextAlign(HorizontalTextAlignEnum.LEFT);
            text.setVerticalTextAlign(VerticalTextAlignEnum.MIDDLE);
            text.setTextAdjust(TextAdjustEnum.STRETCH_HEIGHT);
            text.setExpression(new JRDesignExpression("$F{" + kolon.getAlanAdi() + "}"));
            text.setBlankWhenNull(true);
            text.setPdfEncoding(Constants.CP1254);

            addLine(text);

            detailBand.addElement(text);

            xPos += columnWidth;
        }

        return design;
    }

    public void addLine(JRDesignTextField text) {
        JRLineBox detailBox = text.getLineBox();
        detailBox.getPen().setLineWidth(0.5f);
    }

    public void addLine(JRDesignStaticText text) {
        JRLineBox detailBox = text.getLineBox();
        detailBox.getPen().setLineWidth(0.5f);
    }

    private Map<String, Object> prepareReportParameters(GnlRaporDto raporIstek) {
        Map<String, Object> parameters = new HashMap<>();

        parameters.put("REPORT_TITLE", raporIstek.getModulAdi() + " Raporu");
        parameters.put("USER_ID", raporIstek.getKullaniciId());
        parameters.put("REPORT_DATE", LocalDate.now());
        parameters.put("COLUMN_COUNT", raporIstek.getKolonlar().size());

        if (raporIstek.getParametreMap() != null) {
            parameters.putAll(raporIstek.getParametreMap());
        }

        return parameters;
    }


    private byte[] exportReport(JasperPrint jasperPrint, EnumRaporTuru outputType) throws JRException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        if (outputType.equals(EnumRaporTuru.XLS)) {
            JRXlsxExporter exporter = new JRXlsxExporter();
            exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
            exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(outputStream));

            SimpleXlsxReportConfiguration configuration = new SimpleXlsxReportConfiguration();
            configuration.setOnePagePerSheet(false);
            configuration.setDetectCellType(true);
            configuration.setCollapseRowSpan(true);
            configuration.setWhitePageBackground(false);
            exporter.setConfiguration(configuration);
            exporter.exportReport();
        } else if (outputType.equals(EnumRaporTuru.CSV)) {
            JRCsvExporter exporter = new JRCsvExporter();
            exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
            exporter.setExporterOutput(new SimpleWriterExporterOutput(outputStream));
            SimpleCsvExporterConfiguration configuration = new SimpleCsvExporterConfiguration();
            configuration.setWriteBOM(Boolean.TRUE);
            exporter.setConfiguration(configuration);
            exporter.exportReport();
        } else {
            JasperExportManager.exportReportToPdfStream(jasperPrint, outputStream);
        }
        return outputStream.toByteArray();
    }
}
