# LICENSE STATUS — Diversify

**Repository:** https://github.com/davidviola63/Diversify  
**Original inventory branch:** `main`  
**Original inventory date:** 2026-12-21  
**FOSSA analysis:** 2026-12-24 (Diversify-SSE, main_sse)  
**License policy rescan:** 2026-12-29 (Passing)  
**Status:** Adoption of a project-wide license deferred pending verification of rights and permissions.

## 1. Origin and scope

This repository is a GitHub fork of `firewolf98/Diversify`:
https://github.com/firewolf98/Diversify

At the original review date, the parent repository was not publicly accessible (GitHub returned HTTP 404). A 404 response alone does not establish whether the repository was deleted, made private, or otherwise restricted. The fork's GitHub metadata identifies the parent repository, and GitHub reports no recognized project-wide license for the fork. No `LICENSE` file was identified in the root of branch `main`.

The backend `diversify-be/pom.xml` contains an empty `<licenses><license/></licenses>` declaration. This is **not** an effective license grant.

## 2. Rights and permissions

Some original Diversify developers are not members of the current Sustainable Software Engineering (SSE) team. Team membership alone does not establish who holds the rights to earlier contributions. The SSE team has therefore deferred the adoption of a project-wide license while it verifies the rights and permissions applicable to the inherited code.

Two questions remain open. The first is whether existing agreements cover modifying the code and sharing the repository for the course assessment. The second is whether the team can grant others permission to reuse and redistribute the entire project under a common license. Permission for the course alone would not establish permission to license the project to others.

The source code is **not presumed to be public domain** merely because it was publicly accessible or did not have a license file. Copyright and other applicable rights remain with their respective rightsholders, including contributors to the original project and contributors to this fork, subject to any applicable agreements.

GitHub's platform permissions for viewing and forking a public repository are distinct from a general license to use, modify, redistribute, or sublicense its code outside those platform permissions. The unavailability of the parent repository at the time of review does not eliminate existing copyrights.

**No project-wide open-source license is granted by this document.** The current repository owner must not be presumed to own all underlying intellectual property.

## 3. What can be licensed

- **Inherited source:** do not apply a blanket MIT, Apache-2.0, GPL, or other license to inherited code without authorization from the relevant rightsholders or another valid legal basis.
- **New contributions:** contributors may choose terms for contributions over which they have sufficient rights, but this does not automatically relicense inherited code.
- **Third-party dependencies:** retain their separate licenses, independent of the status of the project's own code. Their inventory is recorded in [`THIRD_PARTY_LICENSES.md`](THIRD_PARTY_LICENSES.md).

If all necessary rightsholders authorize a unified license, add its complete canonical text to a new `LICENSE` file, identify the appropriate copyright holders, and update this status document. Check whether university or project agreements affect rights ownership.

## 4. Review evidence

- Fork and parent metadata: https://api.github.com/repos/davidviola63/Diversify
- Reviewed repository: https://github.com/davidviola63/Diversify/tree/main
- Backend Maven metadata: https://github.com/davidviola63/Diversify/blob/main/diversify-be/pom.xml
- Dependency inventory: [`THIRD_PARTY_LICENSES.md`](THIRD_PARTY_LICENSES.md)
- General background: https://choosealicense.com/no-permission/

## 5. Outstanding actions

1. Identify the original contributors and relevant rightsholders using the project history and any university or project agreements. Preserve authorship records.
2. Check which permissions cover the SSE modifications and sharing the repository for assessment. Seek written confirmation where the scope is unclear.
3. Before adopting a project-wide license, verify authority to license all covered contributions and obtain any missing permissions from the relevant rightsholders. Record the decision here.
4. Review third-party terms independently if the delivery changes, particularly before publishing Docker images.

## 6. Dependency review on 24 December 2026

FOSSA CLI 3.24.1 scanned the Java backend, Angular frontend and Python chatbot. It reported **82 dependencies and 60 licenses**. Of the 18 license findings, 3 were denied by the configured policy and 15 were flagged for review. None concerned the detected backend dependencies. Scan depth was limited and the Maven analysis returned four warnings, so indirect dependencies may be missing.

The team delivers a GitHub repository link. The repository contains the application source, Dockerfiles and Compose configuration. When recipients build the chatbot image, Docker runs pip to install the listed Python packages, including TensorFlow, into their local image. The team supplies neither prebuilt images nor copies of those Python packages.

Publishing a ready-to-run image would also distribute the components present in that image. Before doing so, inspect the final image, identify the included versions and check which notices, license texts and source materials must accompany them.

The manual review moved all 18 licensing issues (3 Denied and 15 Flagged) to **Ignored**, leaving **0 active licensing issues**. On 29 December 2026, the team ran **Run policy scan** on the same revision analyzed on 24 December. The **License scan** badge changed from **Failing** to **Passing**. The inventory remained at 82 dependencies and 60 licenses.

This result reflects the configured licensing policy and the recorded ignore decisions for this revision. It does not certify legal compliance or resolve outstanding questions about rights to the original code.

The [decision record](THIRD_PARTY_LICENSES.md#8-fossa-review) groups the findings by rationale. Eleven concerned components installed during the build, two concerned test files and three concerned datasets or documentation. The OpenLayers finding was a false positive. NumPy's OPL-1.0 attribution remains unresolved and was ignored provisionally.

These decisions leave the licensing status of the inherited code unchanged. The team still needs to establish which rightsholders can authorize a common license for the repository.

## 7. Software Bill of Materials

The [SPDX 2.3 SBOM](sbom.spdx.json) exported from FOSSA on 28 December 2026 identifies Diversify-SSE and the 82 dependencies detected in the reviewed revision. The project entry accounts for the additional package in the inventory. See [inventory scope and validation limits](THIRD_PARTY_LICENSES.md#9-software-bill-of-materials) for details.

The SBOM records component information. Its CC0-1.0 data license applies to the SPDX data and does not assign a license to Diversify or its dependencies. The project's own licensing status remains pending.

**Disclaimer:** This technical record does not replace permission from rightsholders or legal advice.
