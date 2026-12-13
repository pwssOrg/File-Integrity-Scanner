# File-Integrity Scanner Backend (FIM Engine)
This repository contains the backend service for the File Integrity Scanner system. It provides file integrity verification using cryptographic hash functions and detects unauthorized modifications and file corruption, ensuring reliable integrity checks for local systems.

## What is a File Integrity Scanner?
A file integrity scanner computes cryptographic hashes of files and monitors them for changes over time. It detects tampering, corruption, or unauthorized modifications to critical system and user files.

## What is a Cryptographic Hash?
A cryptographic hash is a one-way mathematical function that converts data into a fixed-size value known as a hash or digest. Even the smallest change to a file results in a completely different hash value, making hashes useful for integrity verification and tamper detection.

## Key Features
Different hashing algorithms are supported to allow flexibility between performance and cryptographic strength depending on use case requirements.

- **Hashing Algorithms:**
  - SHA-256
  - SHA-3 (256-bit)
  - BLAKE2b (512-bit)

- **Database Storage:** Uses PostgreSQL to store file hashes along with the date of the scan and other relevant file metadata.

- **Local Operation:** The scanner runs exclusively on the user's local machine. No remote services are required, ensuring full local control over data and integrity verification.


![File Integrity Scanner Image](https://github.com/pwssOrg/File-Integrity-Scanner/blob/master/.github/assets/images/640x486.jpg?raw=true)

---

🛡️ **Zero spyware. Zero tracking. Full respect for your privacy.**

## Basic Setup Instructions (for developers)

### Requirements

- **PostgreSQL**
- **SSL password**


### Technology Stack

- Spring Boot 4.2.0
- PostgreSQL

### Steps

1. Install and configure PostgreSQL on your system.
2. Get the database scripts from the [PWSS DB repository](https://github.com/pwssOrg/File-Integrity-Database).
3. Start the database and the Spring application using the provided Make scripts.

## API Documentation

The REST API is documented with OpenAPI annotations on the controllers. The generated docs are turned off by default (`springdoc.api-docs.enabled: false` in `application.yaml`). Set the flag to `true` in a development environment to browse them in Swagger UI.

All endpoints are served under the context path `/api` on port `15400`, and need the `AUTHORIZED` authority unless stated otherwise.

### Search for files by checksum

`POST /api/summary/file/search/checksum`

Searches the scan summaries for a checksum and returns the files they belong to, ordered by path. Several files can share one hash, and each file is listed once, however many scans recorded it.

The checksum can be sent with or without an algorithm prefix, and letter case is ignored. `sha256:F1426DB2796FA6E5...` and `f1426db2796fa6e5...` give the same result. Accepted prefixes: `sha256`, `sha-256`, `sha3`, `sha3-256`, `sha-3 (256)`, `blake2b`.

Request body:

| Field        | Type   | Required | Description |
|--------------|--------|----------|-------------|
| `checksum`   | string | yes      | The hash in hex, with or without an algorithm prefix. |
| `searchMode` | string | no       | `SINGLE_HASH` (default, faster) searches one hash column. `ALL_HASHES` (slower) searches the SHA-256, SHA-3 and BLAKE2b columns in one query; any prefix is ignored. |
| `algorithm`  | string | no       | `SHA256`, `SHA3` or `BLAKE2B`: the column for `SINGLE_HASH`. If left out, the prefix is used, else `SHA256`. If it disagrees with the prefix, the request is rejected. Ignored for `ALL_HASHES`. |
| `limit`      | number | no       | The maximum number of files to return, 1-1000. Defaults to 100. |

Example: search one hash.

```json
{
  "checksum": "sha256:F1426DB2796FA6E56071B2D7E0A6A1C3C2E3A4B5C6D7E8F9A0B1C2D3E4F5A6B7"
}
```

Example: search all hashes.

```json
{
  "checksum": "F1426DB2796FA6E56071B2D7E0A6A1C3C2E3A4B5C6D7E8F9A0B1C2D3E4F5A6B7",
  "searchMode": "ALL_HASHES",
  "limit": 50
}
```

Responses:

| Status | Meaning |
|--------|---------|
| `200`  | A JSON array of the matching files (`id`, `path`, `basename`, `directory`, `size`, `mtime`). |
| `400`  | The checksum is not hex, is shorter than 32 or longer than 256 characters, or has an unknown prefix. Also returned when `algorithm` disagrees with the prefix, when `limit` is out of range, or when the input fails validation. |
| `401`  | The user does not have the `AUTHORIZED` authority. |
| `404`  | No file matches the checksum. |

Performance: each search is one database query. The matching scan summaries are found in a subquery and only the files are returned, so no duplicate rows are loaded. The checksum columns have no indexes in the current schema, so each search scans the `checksum` table. On large databases, add these indexes in the [PWSS DB repository](https://github.com/pwssOrg/File-Integrity-Database):

```sql
CREATE INDEX idx_checksum_sha256    ON checksum (checksum_sha256);
CREATE INDEX idx_checksum_sha3      ON checksum (checksum_sha3);
CREATE INDEX idx_checksum_blake_2b  ON checksum (checksum_blake_2b);
CREATE INDEX idx_scan_summary_checksum_id ON scan_summary (checksum_id);
```

With all three checksum indexes in place, PostgreSQL can combine them for `ALL_HASHES` searches (a bitmap OR).

## Workflow Badges

[![Build Scan](https://github.com/pwssOrg/File-Integrity-Scanner/actions/workflows/build.yml/badge.svg)](https://github.com/pwssOrg/File-Integrity-Scanner/actions/workflows/build.yml)
[![SCA Scan - File Integrity Scanner](https://github.com/pwssOrg/File-Integrity-Scanner/actions/workflows/snyk-scan.yml/badge.svg)](https://github.com/pwssOrg/File-Integrity-Scanner/actions/workflows/snyk-scan.yml)

## Contact Information

For questions, support, or contributions:

- **Peter** — [@pwgit-create](https://github.com/pwgit-create)
- **Stefan** — [@lilstiffy](https://github.com/lilstiffy)

### Discussion Forum

Please visit our discussion forum for project-related documentation and discussions: [Project Discussion
Forum](https://github.com/orgs/pwssOrg/discussions/categories/file-integrity-scanner)

---

## Related Repositories

### [PWSS Release Repository](https://github.com/pwssOrg/PWSS-Release-File-Integrity-Scanner)

User-focused distribution of the Integrity Hash platform for Windows and Linux systems.

Designed for non-developers and system administrators who want a simplified installation and local file integrity monitoring experience without manually configuring backend services ▶️
<p align="center">
  <a href="https://youtu.be/DcZYuQVOpCQ">
    <img src="https://img.youtube.com/vi/DcZYuQVOpCQ/maxresdefault.jpg" alt="Titta på videon" width="100%" max-width="600px">
  </a>
</p>
Features:

* Easy setup
* Local-only operation
* PostgreSQL integration
* Multi-algorithm hashing support
* Privacy-focused design
---


## System Architecture

The system is split into backend services, a GUI client, shared PWSS libraries, and a user-ready distribution package. This modular architecture enables independent development of core security logic, user interface components, and deployment tooling for both technical and non-technical users. Each component can be developed and deployed independently while maintaining a shared security and hashing standard through the PWSS libraries.

### Components

- **[Core Backend (FIM Engine)](https://github.com/pwssOrg/File-Integrity-Scanner#components)** – Handles hashing, integrity verification, and monitoring logic  
- **[GUI Application](https://github.com/pwssOrg/File-Integrity-GUI#integrity-hash-java-swing-frontend)** – User interface for managing scans and viewing results  
- **[PWSS Libraries](https://github.com/search?q=topic:pwss-library+org:pwssOrg&type=repositories)** – Shared components used across all PWSS projects  
- **[Database Layer](https://github.com/pwssOrg/File-Integrity-Database#database-repository)** – PostgreSQL database schemas and audit infrastructure

### Architecture diagram
This repository represents the backend layer of the File Integrity Scanner system and implements the core FIM engine.
```
GUI → Local Backend → PostgreSQL
          ↓
   PWSS Libraries (dependency)
```
