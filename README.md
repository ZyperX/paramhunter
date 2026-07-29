# ParamHunter — Burp Suite Parameter Discovery Extension

ParamHunter is a Burp Suite extension using the **Montoya API** that performs hidden/unknown HTTP parameter discovery against target endpoints. It ports **Arjun's** core detection methodology natively into Java — no shelling out to Python.

## Features

- **Multi-method injection**: GET query string, POST form-urlencoded, POST JSON body
- **Arjun-style detection**: Baseline stability checks, canary-based reflection detection, multi-factor response diffing
- **Chunked batch testing**: Test hundreds of parameters per request, then binary-search narrow to find exact hits
- **Bundled wordlists**: Small (~835), Medium (~10K), Large (~26K) — adapted from Arjun (MIT-licensed)
- **Swing UI**: Request editor, config panel, live console, sortable results table with detail viewers
- **Burp integration**: Context menu "Send to ParamHunter", "Send to Repeater", scope restriction

## Building

Prerequisites: Java 17+, Maven 3.8+

```bash
cd param-hunter
mvn clean package
```

The output JAR will be at `target/param-hunter-1.0.0.jar`.

## Loading into Burp Suite

1. Open Burp Suite → **Extender** → **Extensions** tab
2. Click **Add**
3. Extension Type: **Java**
4. Select the built JAR file
5. **Next** — ParamHunter tab will appear in the top-level tab bar

## Usage

1. Right-click any request (Proxy history, Repeater, Target site map) → **Send to ParamHunter**
2. Configure injection points, wordlist, and advanced options
3. Click **Start Scan**
4. Monitor progress in the Live Console tab
5. View findings in the Results tab — right-click to send to Repeater or export

## Detection Methodology

1. **Baseline** — Send the request 2-3 times, diff responses to establish stable factors (status, headers, body, redirect, line count, plaintext) and filter noisy regions
2. **Chunked testing** — Inject batches of candidate parameters (default 250 for GET, 500 for POST) with unique 6-digit canary values
3. **Multi-factor diff** — Compare each response against baseline on 7 factors; reflection of canary param name or value is a strong signal
4. **Binary-search narrowing** — Bisect anomalous batches recursively to isolate exact parameters
5. **Verification** — Re-test each candidate alone (2x) to confirm reproducibility

## License

ParamHunter itself is provided for legitimate security testing purposes. The bundled wordlist files are adapted from Arjun (MIT-licensed) — see NOTICE.md for attribution.
