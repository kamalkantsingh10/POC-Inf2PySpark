---
title: Addendum — Informatica and ODI to PySpark brief
created: 2026-11-26
---

# Addendum — detail for the PRD and architecture

## A. Public test corpus (web research, 2026-11-26)

Licence matters: the OBIEE samples had none, which left our right to use them unsettled. Prefer the licensed ones.

| Source | Format | Content | Licence |
|---|---|---|---|
| github.com/RedPillAnalytics/checkmate-examples | ODI 12.2.1 Smart Export (`<SunopsisExport>`) | 17 mappings, 2 reusable mappings, 1 package, 1 load plan, 5 models | Apache-2.0 |
| github.com/RedPillAnalytics/checkmate-odi | ODI 12c | 197 XML files: 17 MAP, 4 REUMAP, 3 PACK, 15 SCEN, 1 LP, 2 KM, 13 UFN, 15 VAR, 6 SEQ, models, topology | none |
| github.com/codep-ai/informatica-to-dbt | PowerCenter | `sample_exports/FINANCE_DW.xml`, `SALES_DW.xml` | Apache-2.0 |
| github.com/cyphou/InformaticaToFabric | PowerCenter + IICS | 16 XML (mappings, 2 workflows, a session), `.prm` parameter files | MIT (README) |
| github.com/Barry2904/Informatica | PowerCenter 10.x (`REPOSITORY_VERSION="189.98"`) | ~32 mappings + ~32 workflows with sessions; SCD1/2, lookup, router, aggregator, joiner | none |
| github.com/wilvk/infa2td | PowerCenter | ~60 XML including stress cases (Source Qualifier overrides, Java transform, HTTP), 3 workflows | unclear |
| github.com/diegolasso148/OracleDataIntegrator | ODI 12c | mostly topology; 4 MAP, 2 KM | none |

ODI object codes: MAP mapping, REUMAP reusable mapping, PACK package, SCEN scenario, LP load plan, KM knowledge module, UFN user function, VAR variable, SEQ sequence.

## B. Format documentation

- **PowerCenter:** exports conform to `powrmart.dtd`, which ships with the PowerCenter Client and changes by release. Public copies exist (for example autodidacticon/informatica-powercenter-automation), but their version is unknown.
- **ODI 12c:** no public schema. The export is a generic `Object class=… / Field name type` serialisation of the repository's SNP_* tables (SnpMapping, SnpMapComp, SnpMapAttr, SnpMapExpr, SnpMapRef, SnpMapConn, SnpPhyNode, SnpDeploySpec, SnpPackage, SnpLoadPlan and others). Treat it as reverse-engineered. Rittman Mead's repository-query posts are the best public description.

## C. Landscape (for positioning only, not a dependency)

- **Databricks Lakebridge** (absorbed BladeBridge in 2025): PowerCenter coverage is reported, but the official list is unclear. It targets Databricks and does not cover ODI.
- **Impetus LeapLogic** (commercial): Informatica and ODI to Databricks. Fabric support is claimed unofficially.
- **Informatica PC2CDI:** PowerCenter to IDMC, not Spark. PowerCenter 10.5 standard support ended on 31 Mar 2026.
- **Microsoft:** no first-party Informatica or ODI converter for Fabric. Partners offer them: Bitwise, Kanerika FLIP, Sonata IntelliConvert, and Data Integrity Services for ODI.
- **Open source:** cyphou/InformaticaToFabric (MIT) generates Fabric PySpark notebooks and Data Pipeline JSON. It is the closest comparable project, but immature. No open-source ODI-to-PySpark converter was found.
