# THIRD-PARTY LICENSES — Diversify

**Repository:** https://github.com/davidviola63/Diversify  
**Original inventory branch:** `main`  
**Original inventory date:** 2026-12-21  
**FOSSA analysis:** 2026-12-24 (Diversify-SSE, main_sse)  
**License policy rescan:** 2026-12-29 (Passing)  
**Review method:** repository dependency manifests, npm lockfile metadata and manual review of FOSSA license findings. **This is a technical inventory and scoped review, not a complete legal compliance audit.**

## 1. Scope and interpretation

This inventory covers *declared direct dependencies* in the Java backend (`pom.xml`), Angular frontend (`package.json`), and Python chatbot (`requirements.txt`), plus an aggregate analysis of transitive npm package license fields in `diversify-fe/package-lock.json`. It does not assert that a full set of Maven/Python transitives, resolved artifacts, embedded assets, or shipping NOTICE texts has been audited.

Licenses listed for Java and Python packages are based on upstream projects unless stated otherwise; the versions in the SBOM describe the scan and may differ from a fresh build. Frontend versions and license expressions are taken directly from the repository's npm lockfile, which reflects a locked dependency graph—not necessarily the binaries deployed. 'OR', 'AND', and uncommon license expressions must be interpreted accurately, not simplified to MIT.


**This file does not license Diversify's original code.** See [`LICENSE_STATUS.md`](LICENSE_STATUS.md). A license value is an inventory finding, **not** an assertion that all compliance obligations have been satisfied.

See the [SPDX inventory](sbom.spdx.json) for the scanned versions. The [FOSSA review](#8-fossa-review) covers all three modules. It records the versions identified during the scan separately from the earlier inventory. See [LICENSE_STATUS.md](LICENSE_STATUS.md) for the licensing status of Diversify itself.

## 2. Backend — Maven / Java

Source: [`diversify-be/pom.xml`](https://github.com/davidviola63/Diversify/blob/main/diversify-be/pom.xml). Project parent `spring-boot-starter-parent:3.4.0`; Java 21.

| Maven artifact (`groupId` unless noted) | Version in manifest | Upstream project license | Scope |
|---|---|---|---|
| `org.springframework.boot:spring-boot-starter-data-mongodb` | Spring Boot parent 3.4.0 | Apache-2.0 | runtime |
| `org.springframework.boot:spring-boot-starter-web` | Spring Boot parent 3.4.0 | Apache-2.0 | runtime |
| `org.springframework.boot:spring-boot-starter-security` | Spring Boot parent 3.4.0 | Apache-2.0 | runtime |
| `org.projectlombok:lombok` | Version managed by Maven parent | MIT (upstream; confirm artifact) | optional/build |
| `io.jsonwebtoken:jjwt-api` | 0.11.5 | Apache-2.0 | runtime |
| `io.jsonwebtoken:jjwt-impl` | 0.11.5 | Apache-2.0 | runtime |
| `io.jsonwebtoken:jjwt-jackson` | 0.11.5 | Apache-2.0 | runtime |
| `org.apache.pdfbox:pdfbox` | 2.0.29 | Apache-2.0 | runtime |
| `org.springframework.boot:spring-boot-starter-test` | Spring Boot parent 3.4.0 | Apache-2.0 | test |
| `org.mockito:mockito-core` | Version managed by Maven parent | MIT (upstream; confirm artifact) | test |

**Important:** Maven parent-managed dependency versions are *not* shown here as fixed versions unless explicitly declared. To enumerate exact direct/transitive versions, run `mvn dependency:tree` in `diversify-be` using the intended build environment. The Spring Boot parent may select many additional libraries. `pom.xml` contains an empty project `<licenses>` block, which is not a license grant.

## 3. Frontend — npm / Angular

Sources: [`package.json`](https://github.com/davidviola63/Diversify/blob/main/diversify-fe/package.json) and [`package-lock.json`](https://github.com/davidviola63/Diversify/blob/main/diversify-fe/package-lock.json). Versions/identifiers below are the *actual lockfile entries*, not just semver ranges.

| Direct package | Locked version | Lockfile license | Scope |
|---|---|---|---|
| `@angular/animations` | `19.0.0` | `MIT` | runtime |
| `@angular/cdk` | `19.0.3` | `MIT` | runtime |
| `@angular/common` | `19.0.0` | `MIT` | runtime |
| `@angular/compiler` | `19.0.0` | `MIT` | runtime |
| `@angular/core` | `19.0.0` | `MIT` | runtime |
| `@angular/forms` | `19.0.0` | `MIT` | runtime |
| `@angular/material` | `19.0.3` | `MIT` | runtime |
| `@angular/platform-browser` | `19.0.0` | `MIT` | runtime |
| `@angular/platform-browser-dynamic` | `19.0.0` | `MIT` | runtime |
| `@angular/router` | `19.0.0` | `MIT` | runtime |
| `jspdf` | `2.5.2` | `MIT` | runtime |
| `ngx-paypal` | `11.0.0` | `MIT` | runtime |
| `ol` | `10.3.1` | `BSD-2-Clause` | runtime |
| `rxjs` | `7.8.1` | `Apache-2.0` | runtime |
| `tslib` | `2.8.1` | `0BSD` | runtime |
| `zone.js` | `0.15.0` | `MIT` | runtime |
| `@angular-devkit/build-angular` | `19.0.1` | `MIT` | development |
| `@angular/cli` | `19.0.1` | `MIT` | development |
| `@angular/compiler-cli` | `19.0.0` | `MIT` | development |
| `@types/jasmine` | `5.1.4` | `MIT` | development |
| `@types/ol` | `6.5.3` | `MIT` | development |
| `cypress` | `13.17.0` | `MIT` | development |
| `jasmine-core` | `5.4.0` | `MIT` | development |
| `karma` | `6.4.4` | `MIT` | development |
| `karma-chrome-launcher` | `3.2.0` | `MIT` | development |
| `karma-coverage` | `2.2.1` | `MIT` | development |
| `karma-jasmine` | `5.1.0` | `MIT` | development |
| `karma-jasmine-html-reporter` | `2.1.0` | `MIT` | development |
| `typescript` | `5.6.3` | `Apache-2.0` | development |

### npm transitive and direct inventory (aggregate)

The lockfile (`lockfileVersion: 3`) contains **1,223** package entries under `node_modules/` with a nonempty `license` field. The following counts are **package entries**, not unique license categories or distributions; they include runtime *and* development tooling. These are as declared by npm metadata, with no independent check of every package's installed `LICENSE` file.

| Exact license field in lockfile | Package entries |
|---|---:|
| `MIT` | 950 |
| `ISC` | 166 |
| `Apache-2.0` | 39 |
| `BSD-3-Clause` | 24 |
| `BSD-2-Clause` | 22 |
| `BlueOak-1.0.0` | 5 |
| `(MIT OR Apache-2.0)` | 2 |
| `CC0-1.0` | 2 |
| `Unlicense` | 2 |
| `Python-2.0` | 1 |
| `CC-BY-4.0` | 1 |
| `(MPL-2.0 OR Apache-2.0)` | 1 |
| `(AFL-2.1 OR BSD-3-Clause)` | 1 |
| `(BSD-3-Clause OR GPL-2.0)` | 1 |
| `(MIT AND Zlib)` | 1 |
| `MIT OR SEE LICENSE IN FEEL-FREE.md` | 1 |
| `CC-BY-3.0` | 1 |
| `0BSD` | 1 |
| `(MIT OR CC0-1.0)` | 1 |
| `MIT AND BSD-3-Clause` | 1 |

**Attention to review:** license expressions involving `GPL-2.0`, `MPL-2.0`, `AFL-2.1`, Creative Commons licenses, `Python-2.0`, composite licenses, or non-SPDX text require package-level confirmation. Their presence in the **entire build lockfile** does not establish that those packages are included in, linked to, or distributed with the production artifact. Identify the specific package(s), actual scope and distribution mode before making compatibility claims. No license field was missing in the 1,223 npm package entries; this is **metadata coverage only**, not 100% legal compliance.

## 4. Chatbot — Python / pip

Source: [`diversify-chatbot/requirements.txt`](https://github.com/davidviola63/Diversify/blob/main/diversify-chatbot/requirements.txt). `~=` denotes a compatible-release requirement, **not** an exact installed version; `Not pinned` means no version constraint in the repository file.

| Declared requirement | Version constraint | Upstream license / review note |
|---|---|---|
| `numpy` | `Not pinned` | BSD-3-Clause |
| `tensorflow` | `Not pinned` | Apache-2.0 |
| `spacy` | `~=3.8.2` | MIT |
| `pip` | `~=23.2.1` | MIT; bundled notices to check |
| `wheel` | `~=0.41.2` | MIT |
| `protobuf` | `~=5.29.0` | BSD-3-Clause |
| `Jinja2` | `~=3.1.4` | BSD-3-Clause |
| `setuptools` | `~=68.2.0` | MIT project metadata; bundled notices to check |
| `packaging` | `~=24.2` | Apache-2.0 OR BSD-2-Clause (verify installed release) |
| `typing_extensions` | `~=4.12.2` | PSF-2.0 and other notices (verify distribution) |
| `nltk` | `Not pinned` | Apache-2.0 |
| `textblob` | `Not pinned` | MIT |
| `scikit-learn` | `Not pinned` | BSD-3-Clause |
| `keras` | `Not pinned` | Apache-2.0 |
| `Flask` | `Not pinned` | BSD-3-Clause |
| `Flask-Cors` | `Not pinned` | MIT (upstream; verify installed release) |

**Python limitation:** `requirements.txt` contains no complete pip lockfile. The Python dependencies' *actual resolved versions and transitives cannot be established from the repo alone*. Generate a locked inventory in a clean, reproducible environment, inspect installed `*.dist-info/licenses` and `METADATA`, and check vendored third-party notices. For `pip`, `wheel`, `setuptools` and `packaging`, installation/build tooling may not be shipped with the application; whether it is part of the deliverable should be recorded.

## 5. License compliance and notices

- **MIT, BSD, ISC and similar permissive licenses:** generally require preservation of applicable copyright, permission and disclaimer texts when distributing covered copies. Exact obligations follow each package's license.
- **Apache-2.0:** preserve license/copyright notices, identify required changes when applicable, and include relevant upstream `NOTICE` content when required by the license.
- **0BSD and other permissive exceptions:** obligations differ by license; do not assume MIT-style requirements.
- **Copyleft, dual-license, composite and CC expressions:** review the actual package, selected license alternative where permitted, and how the artifact is used/distributed.
- **Embedded third-party material:** check frontend `public/` images, icons, fonts, datasets, model weights, downloaded assets and vendored code separately. `package-lock.json` does not document the legal status of these items.

At present, **complete third-party license texts, copyright holders and package-specific NOTICE files have not been independently collected**. Before redistribution, produce a package-level attribution bundle, preserve applicable upstream license texts/notices and check deployable artifacts. This file is an *inventory and review checklist*, not a final attribution bundle.

## 6. Reproducible free audit without FOSSA Reports

### Frontend (PowerShell from repo root)

```powershell
cd diversify-fe
npm ci
npm ls --all --json > ..\npm-dependency-tree.json
npx --yes license-checker --json > ..\npm-licenses.json
```

`license-checker` is a third-party tool; verify its maintenance/security and check license conclusions against installed files. `npm ci` can run dependency lifecycle scripts: run it in a trusted, isolated environment. To examine production scope separately, use `npm ls --omit=dev --all` and compare against the production build.

### Backend (PowerShell)

```powershell
cd diversify-be
mvn dependency:tree -DoutputFile=../maven-dependency-tree.txt
```

Inspect Maven artifact POM license metadata and JAR `META-INF/LICENSE*` / `META-INF/NOTICE*`. These must be checked for both direct and transitive resolved dependencies.

### Chatbot (PowerShell / virtual environment)

```powershell
cd diversify-chatbot
py -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe -m pip freeze > ../python-resolved-requirements.txt
.\.venv\Scripts\python.exe -m pip list --format=json > ../python-installed-packages.json
```

Check package metadata and license files for the exact installed versions. Treat unpinned dependencies as a reproducibility concern. These commands do not produce a legally complete attribution report automatically.

## 7. Upstream licensing evidence (representative sources)

- Spring Boot: https://github.com/spring-projects/spring-boot/blob/main/LICENSE.txt
- Spring Security: https://github.com/spring-projects/spring-security/blob/main/LICENSE.txt
- JJWT: https://github.com/jwtk/jjwt
- Apache PDFBox: https://github.com/apache/pdfbox/blob/trunk/LICENSE.txt
- Lombok: https://github.com/projectlombok/lombok/blob/master/LICENSE
- Angular: https://github.com/angular/angular/blob/main/LICENSE
- Angular Material: https://github.com/angular/components/blob/main/LICENSE
- RxJS: https://github.com/ReactiveX/rxjs
- jsPDF: https://github.com/parallax/jsPDF/blob/master/LICENSE
- OpenLayers: https://github.com/openlayers/openlayers/blob/main/LICENSE.md
- TensorFlow: https://github.com/tensorflow/tensorflow/blob/master/LICENSE
- spaCy: https://github.com/explosion/spaCy/blob/master/LICENSE
- NumPy: https://github.com/numpy/numpy/blob/main/doc/source/license.rst
- scikit-learn: https://github.com/scikit-learn/scikit-learn/blob/main/COPYING
- Flask: https://github.com/pallets/flask
- Jinja2: https://github.com/pallets/jinja
- Keras: https://github.com/keras-team/keras/blob/master/LICENSE
- NLTK: https://github.com/nltk/nltk/blob/develop/LICENSE.txt
- pip: https://github.com/pypa/pip
- setuptools: https://github.com/pypa/setuptools
- packaging: https://github.com/pypa/packaging
- protobuf: https://github.com/protocolbuffers/protobuf
- typing_extensions: https://github.com/python/typing_extensions/blob/main/LICENSE

Upstream `main`/`master` pages may differ from historical packaged releases; **specific released artifact license and notice files take precedence**. Do not copy upstream license content without confirming it applies to the installed version.

## 8. FOSSA review

FOSSA CLI 3.24.1 scanned the Java backend, Angular frontend and Python chatbot. It reported **82 dependencies and 60 licenses**. Of the 18 license findings, 3 were denied by the configured policy and 15 were flagged for review. None concerned the detected backend dependencies. Scan depth was limited and the Maven analysis returned four warnings, so indirect dependencies may be missing.

The team checked each package version, compared declared licenses with the available file matches and identified the material covered by each notice. The decisions below group findings by the reason for ignoring them.

### Delivery and Docker builds

The team delivers a GitHub repository link. The repository contains the application source, Dockerfiles and Compose configuration. When recipients build the chatbot image, Docker runs pip to install the listed Python packages, including TensorFlow, into their local image. The team supplies neither prebuilt images nor copies of those Python packages.

Publishing a ready-to-run image would also distribute the components present in that image. Before doing so, inspect the final image, identify the included versions and check which notices, license texts and source materials must accompany them.

### Datasets and documentation (3 denied)

**Keras 3.16.0 and NLTK 3.10.4.** Keras provides a function to download MNIST, a collection of handwritten digit images. Its documentation refers to the dataset's `CC-BY-SA-3.0` license. NLTK provides a reader for Sinica Treebank, a collection of Chinese sentences. The reader cites the collection's `CC-BY-NC-SA-2.5` license. Having these functions available does not mean the datasets are included in Diversify.

**NumPy 2.5.5.** The `CC-BY-SA-3.0` reference appeared in NEP 12, a technical proposal describing how NumPy could handle missing data.

The review found neither dataset nor the technical proposal in the delivered repository. The team therefore ignored all three alerts for this delivery. Reassess them if any of these materials are added.

### Flagged findings (15)

The 15 flagged findings concerned TensorFlow (8), pip (3), NumPy (3) and OpenLayers (1). The following decisions apply to the delivery described above.

#### Components installed during the build (11 findings)

Eight findings concerned TensorFlow and three concerned pip. The team ignored these eleven findings because the repository supplies neither package copies nor prebuilt images containing them. Reassess them before distributing a built image.

**TensorFlow 2.22.1 (8 findings).** TensorFlow includes code from several projects and a file listing third-party license notices. FOSSA scans both, so a single component can generate more than one finding.

- **DUCC (2).** DUCC supports scientific computing. FOSSA matched `GPL-2.0-only` in the license file and third-party notices. The source headers also allow later GPL versions, which produced a separate `GPL-2.0-or-later` finding.
- **BoringSSL (2).** This component supports secure communications. FOSSA identified `openssl-nokia-psk-contribution` and `openssl-ssleay` in its headers and source files. The latter also appeared in the third-party notices.
- **Eigen and the TensorFlow runtime (1).** The `MPL-2.0` match covered files used for matrix and vector operations and for running TensorFlow.
- **LLVM (1).** LLVM provides compilation and optimization tools. Its headers and notices reference `Apache-2.0 WITH LLVM-exception`. The exception relaxes certain redistribution conditions for portions embedded during compilation.
- **Matplotlib and Autoconf (2).** The two matches came from the third-party notices file. One referred to Matplotlib, a plotting library. The other concerned Autoconf, which automates configuration before compilation, and its GPL exception (`GPL-2.0-with-autoconf-exception`).

**pip 23.2.1 (3 findings).** The Python package installer includes two libraries that account for all three findings. **chardet** detects text encodings. FOSSA identified the LGPL 2.1 text in its license file (`LGPL-2.1-only`) and a notice allowing later versions in its source files (`LGPL-2.1-or-later`). The third finding concerned the `MPL-2.0` notice in **certifi**, which supplies certificates for secure connections.

#### Build system tests (2 findings)

**NumPy 2.5.5.** FOSSA identified `GPL-2.0-or-later` and `LGPL-2.1-or-later` in files belonging to the same test in Meson, the tool used to build NumPy. The test checks whether a previously observed build problem recurs. Both findings were ignored because the files under `vendored-meson/meson/test cases/common/294 systemd regression/` are absent from the Diversify delivery.

#### Unresolved attribution (1 finding)

**NumPy 2.5.5.** FOSSA listed the Open Public License (`OPL-1.0`) as declared but identified no corresponding file. Six documents found during the review refer to the **Open Publication License**. Despite the similar names, these are distinct licenses, so those documents do not explain the alert.

The team provisionally ignored this finding because the current delivery does not include a copy of NumPy. The attribution remains unresolved. Before redistributing NumPy, verify which files, if any, the Open Public License covers.

#### False positive (1 finding)

**OpenLayers 10.3.1.** FOSSA associated `gpl-2.0-plus-geoserver` with references to GeoServer in `source/wms.js` and `source/wms.d.ts`. Both files list GeoServer as a server that OpenLayers can communicate with to display maps. The name identifies a configuration option. The team therefore classified the attribution of GeoServer's license to these files as a false positive. The `ol` package declares `BSD-2-Clause`.

### Outcome and follow-up

The manual review moved all 18 licensing issues (3 Denied and 15 Flagged) to **Ignored**, leaving **0 active licensing issues**. On 29 December 2026, the team ran **Run policy scan** on the same revision analyzed on 24 December. The **License scan** badge changed from **Failing** to **Passing**. The inventory remained at 82 dependencies and 60 licenses.

This result reflects the configured licensing policy and the recorded ignore decisions for this revision. It does not certify legal compliance or resolve outstanding questions about rights to the original code.

Reassess affected findings when package versions, included materials or delivery methods change. See [project licensing status](LICENSE_STATUS.md).

## 9. Software Bill of Materials

FOSSA exported the [SBOM](sbom.spdx.json) on 28 December 2026 in SPDX 2.3 JSON format for the revision reviewed on 24 December. The 83 package entries include Diversify-SSE itself and 82 dependencies (57 npm, 16 pip and 9 Maven). The document records package identifiers, versions, license information and relationships. The earlier inventory above describes the dependency declarations and lockfile available at the time of review.

Use the SBOM to identify a component and version, then consult [the review decisions](#8-fossa-review) for the context of a license match. For example, the OpenLayers entry declares BSD-2-Clause while the export retains the GeoServer reference. Ignoring an alert in FOSSA leaves the underlying license evidence available for review.

The export describes the source scan. It cannot establish the exact contents of a Docker image. Regenerate the inventory after dependency changes and compare it with the previous version. If images are published, inspect the final artifacts separately.

### Export checks

The publication copy removes the personal email from the creator and project supplier fields, retains FOSSA as the tool, moves `documentDescribes` to the document level and assigns a unique URI. Package versions, license data and relationships are unchanged. The copy passes the [SPDX 2.3 JSON schema](https://github.com/spdx/spdx-spec/blob/v2.3/schemas/spdx-schema.json) check. All relationship endpoints resolve to existing identifiers.

The export sets `filesAnalyzed` to true but omits package verification codes. The six file records are notices. They cannot establish complete package contents, so no verification codes were inferred. Schema validation alone does not establish full SPDX conformance or licensing compliance.
