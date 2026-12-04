# AGENTS.md — BYS (Bilgi Yönetim Sistemi)

Corporate web app for Gaziantep Metropolitan Municipality (social services). Java 17, Jakarta EE 11 (JSF 4.0 + PrimeFaces 15), Hibernate ORM 6.6 JPA,
SQL Server, JTA. Deployed as WAR to GlassFish 7.x or WebSphere Liberty.

## Modules

- Root `pom.xml` — parent POM (`packaging=pom`), version `1.0.0-SNAPSHOT`.
- `BilgiYonetimSistemi/` — WAR module, artifact `BilgiYonetimSistemi-1.29.0.war`. Java root package: `tr.bel.gaziantep.bysweb`.
    - `src/main/java/.../core/` — framework layer
    - `src/main/java/.../moduls/<modul>/` — feature modules (tabanlik, genel, engelsizler, stokyonetimi, ortezprotez, saglikhizmetleri,
      aktifyasam, ...). Each module has `service/*Service.java` beans and XHTML pages under `src/main/webapp/moduls/<modul>/` (
      `index/View/List/Create/Edit.xhtml`).
    - `src/main/java/.../webservice/` — external integrations (KPS SOAP, Mezarlik REST, GaziKart) and JWT REST API under `webservice/api/`.
    - `src/main/webapp/` — XHTML/Facelets, CSS, JasperReports `.jasper` files under `reportFiles/`.
- `leafmap/` — custom JSF component library JAR (`com.kurtomerfaruk:leafmap:1.0.0`, Leaflet.js-based), `src/main/java/com/kurtomerfaruk/leafmap/`.

## Build

Prerequisites: JDK 17, Apache Maven, SQL Server, Jakarta EE 11 application server.

```
mvn clean package
```

Run from repo root. Reactor builds `leafmap` first, then the WAR.

Outputs:

- `leafmap/target/leafmap-1.0.0.jar`
- `BilgiYonetimSistemi/target/BilgiYonetimSistemi-1.29.0.war`

Build notes:

- `jax-ws-maven-plugin` generates SOAP client sources from WSDL into `target/generated-sources/jaxws-wsimport` during the build. Do not hand-edit
  generated sources.
- `maven-dependency-plugin` copies `jakarta.jakartaee-api-11.0.0.jar` into `target/endorsed` at the `validate` phase.
- Lombok 1.18.34 is `provided` scope — enable annotation processing in your IDE.
- Build forces UTF-8 (`project.build.sourceEncoding`, compiler encoding). Dev machine locale may be `tr_TR`/Cp1254; keep resource files UTF-8.
- No test sources exist (`src/test` is absent). `mvn clean package` compiles only; there is no test suite to run.
- No CI workflows, no pre-commit config, no `opencode.json` in this repo.

## Deploy / run

1. Create a JNDI DataSource named **`BYS`** connected to SQL Server on GlassFish 7.x or WebSphere Liberty.
2. Deploy `BilgiYonetimSistemi-1.29.0.war`.
3. Create the external config file:
    - Windows: `C:\BYS\config\application.properties`
    - Mac: `/Users/omerfarukkurt/DisBirimler/config/application.properties`
    - Example content: `profile=test` (skips CAPTCHA).
4. App: `http://localhost:8080/BilgiYonetimSistemi/` — login page `giris.xhtml`.
5. REST API: `POST /api/auth/token` (JWT). Secured by IP whitelist, rate limiting, API logging filters.

## Database (important)

- `persistence.xml`: `hibernate.hbm2ddl.auto=validate`. Maven does **not** create or migrate the schema — it must already exist in SQL Server and
  match the JPA entities before deploy.
- Tabanlık module: `docs/test_senarios.md` references `BilgiYonetimSistemi/sql/tabanlik.sql` (not present in repo — obtain from the team), plus
  `SYYETKI` role grants and `SYTABLO`/`SYKOLON` rows, and a writable directory `C:\BYS\Tabanlik\Talep\`.
- External integrations call live SOAP/REST endpoints (KPS, Mezarlik, GaziKart); some may need credentials/network access.

## Verification

No automated tests exist. Verify manually or via test automation against an acceptance environment. Acceptance scenarios: `docs/test_senarios.md` (
Tabanlık end-to-end workflow, transitions, authorization matrix — e.g. `tabtalep:guncelle` for all workflow changes).

## Conventions

- XHTML pages use Facelets + PrimeFaces; navigation files are `index/View/List/Create/Edit.xhtml` per module.
- Service beans: `*Service.java` under each `moduls/<modul>/service/`.
- Message bundles: `src/main/resources/messages.properties`, `MessagePro.properties`.
- Reports: JasperReports `.jasper` files under `src/main/webapp/reportFiles/`.
-
    - **Naming: all Java identifiers (methods, variables, parameters, fields) must be in English.** Turkish names like `findBekleyenByTalep`,
      `hasMalzemeIstekBelgesi`, `uygula` are not used — prefer `findPendingByTalep`, `hasMaterialRequestDocument`, `apply`. This applies to new code
      and to methods touched/maintained in existing files. XHTML EL references and `messages.properties` keys must be kept in sync with any rename.
