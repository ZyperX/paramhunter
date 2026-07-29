package com.paramhunter.engine;

import com.paramhunter.engine.AnomalyDetector.AnomalyResult;
import com.paramhunter.engine.AnomalyDetector.Factors;
import com.paramhunter.engine.RequestSender.InjectionStyle;
import com.paramhunter.engine.RequestSender.RequestResult;
import com.paramhunter.engine.ResponseComparer.ResponseSignature;
import com.paramhunter.model.Finding;
import com.paramhunter.model.InjectionPoint;
import com.paramhunter.model.ScanConfig;

import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

public class ParamDiscoveryEngine {
    private final RequestSender sender;
    private final ScanConfig config;
    private volatile boolean running = false;
    private volatile boolean paused = false;
    private volatile boolean killed = false;
    private final Object pauseLock = new Object();

    private Consumer<String> logCallback;
    private Consumer<Finding> findingCallback;
    private Consumer<ProgressInfo> progressCallback;

    private int totalCandidates;
    private int testedCandidates;
    private int currentChunkIndex;
    private int totalChunks;

    public ParamDiscoveryEngine(RequestSender sender, ScanConfig config) {
        this.sender = sender;
        this.config = config;
    }

    public void setLogCallback(Consumer<String> callback) { this.logCallback = callback; }
    public void setFindingCallback(Consumer<Finding> callback) { this.findingCallback = callback; }
    public void setProgressCallback(Consumer<ProgressInfo> callback) { this.progressCallback = callback; }

    public boolean isRunning() { return running; }
    public boolean isPaused() { return paused; }

    public void pause() { this.paused = true; }
    public void resume() {
        this.paused = false;
        synchronized (pauseLock) { pauseLock.notifyAll(); }
    }
    public void stop() {
        this.killed = true;
        this.running = false;
        sender.kill();
        synchronized (pauseLock) { pauseLock.notifyAll(); }
    }

    public List<Finding> runDiscovery(List<String> wordlist) {
        this.running = true;
        this.killed = false;
        this.testedCandidates = 0;
        this.totalCandidates = wordlist.size();
        sender.reset();

        log("Starting parameter discovery with " + totalCandidates + " candidates");

        Factors factors = establishBaseline();
        if (factors == null) {
            log("ERROR: Failed to establish baseline. Target may be unreachable or unstable.");
            running = false;
            return Collections.emptyList();
        }
        log("Baseline established: status=" + factors.sameCode + ", body length="
                + (factors.sameBody != null ? factors.sameBody.length() : "N/A"));

        int chunkSize = config.isAutoChunkSize()
                ? ChunkSlicer.calculateChunkSize(totalCandidates, "GET".equalsIgnoreCase(config.getMethod()))
                : config.getChunkSize();

        List<String> confirmedParams = new ArrayList<>();
        List<String> remainingParams = new ArrayList<>(wordlist);

        while (!remainingParams.isEmpty() && !killed) {
            checkPaused();

            Map<String, String> params = CanaryGenerator.populateCanaryValues(remainingParams);
            List<Map<String, String>> chunks = ChunkSlicer.slice(params, Math.max(1,
                    ChunkSlicer.calculateChunkCount(remainingParams.size(), chunkSize)));

            totalChunks = chunks.size();
            currentChunkIndex = 0;

            log("Testing " + remainingParams.size() + " params in " + totalChunks + " chunks (size=" + chunkSize + ")");

            List<Map<String, String>> anomalousChunks = new ArrayList<>();

            ExecutorService executor = Executors.newFixedThreadPool(config.getConcurrency());
            List<Future<ChunkResult>> futures = new ArrayList<>();

            for (Map<String, String> chunk : chunks) {
                if (killed) break;
                checkPaused();

                currentChunkIndex++;
                futures.add(executor.submit(() -> testChunk(chunk)));
            }

            for (Future<ChunkResult> future : futures) {
                try {
                    ChunkResult result = future.get();
                    if (result != null && result.isAnomaly) {
                        anomalousChunks.add(result.params);
                    }
                    testedCandidates += result != null ? result.params.size() : 0;
                    updateProgress();
                } catch (Exception e) {
                    log("ERROR processing chunk: " + e.getMessage());
                }
            }
            executor.shutdown();

            if (anomalousChunks.isEmpty()) {
                log("No anomalous chunks found. Stopping.");
                break;
            }

            log("Found " + anomalousChunks.size() + " anomalous chunk(s), narrowing...");

            List<String> narrowedParams = narrowDown(anomalousChunks);

            if (narrowedParams.isEmpty()) {
                log("Narrowing did not yield individual params. Trying smaller chunks.");
                chunkSize = Math.max(1, chunkSize / 2);
                remainingParams = new ArrayList<>();
                for (Map<String, String> chunk : anomalousChunks) {
                    remainingParams.addAll(chunk.keySet());
                }
                continue;
            }

            log("Verifying " + narrowedParams.size() + " candidate(s)...");
            for (String paramName : narrowedParams) {
                if (killed) break;
                checkPaused();
                if (verifyParam(paramName)) {
                    confirmedParams.add(paramName);
                    Finding finding = buildFinding(paramName);
                    log("CONFIRMED: " + paramName);
                    if (findingCallback != null) {
                        findingCallback.accept(finding);
                    }
                } else {
                    log("NOT CONFIRMED (false positive): " + paramName);
                }
            }

            Set<String> remainingSet = new HashSet<>(remainingParams);
            remainingSet.removeAll(confirmedParams);
            remainingParams = new ArrayList<>(remainingSet);

            if (!remainingParams.isEmpty()) {
                log("Retrying " + remainingParams.size() + " remaining params with finer granularity");
                chunkSize = Math.max(1, chunkSize / 2);
            }
        }

        running = false;
        log("Discovery complete. Found " + confirmedParams.size() + " parameter(s).");
        return Collections.emptyList();
    }

    private ChunkResult testChunk(Map<String, String> params) {
        if (killed) return null;
        checkPaused();

        Map<String, String> chunkMap = new LinkedHashMap<>(params);

        InjectionStyle style = getInjectionStyle();
        RequestResult result = sender.sendRequest(
                config.getMethod(), config.getUrl(), chunkMap,
                config.getHeaders(), config.getBody(), style, config.getTimeoutMs());

        if (result == null || result.statusCode == 0) {
            return new ChunkResult(false, chunkMap, false);
        }

        ResponseSignature sig = buildSignature(result);
        AnomalyResult anomaly = AnomalyDetector.compare(sig, currentFactors, chunkMap);

        if (anomaly.isAnomaly) {
            log("SIGNAL in chunk (" + chunkMap.size() + " params): " + anomaly.description);
            return new ChunkResult(true, chunkMap, true);
        }

        return new ChunkResult(false, chunkMap, false);
    }

    private List<String> narrowDown(List<Map<String, String>> anomalousChunks) {
        List<String> isolatedParams = new ArrayList<>();
        List<Map<String, String>> toNarrow = new ArrayList<>(anomalousChunks);

        while (!toNarrow.isEmpty() && !killed) {
            checkPaused();
            List<Map<String, String>> nextRound = new ArrayList<>();

            for (Map<String, String> group : toNarrow) {
                if (killed) break;
                checkPaused();

                if (group.size() == 1) {
                    isolatedParams.add(group.keySet().iterator().next());
                    continue;
                }

                int halfSize = Math.max(1, group.size() / 2);
                List<Map.Entry<String, String>> entries = new ArrayList<>(group.entrySet());
                Map<String, String> half1 = new LinkedHashMap<>();
                Map<String, String> half2 = new LinkedHashMap<>();

                int idx = 0;
                for (Map.Entry<String, String> entry : entries) {
                    if (idx < halfSize) half1.put(entry.getKey(), entry.getValue());
                    else half2.put(entry.getKey(), entry.getValue());
                    idx++;
                }

                ChunkResult r1 = testChunk(half1);
                if (r1 != null && r1.isAnomaly) nextRound.add(half1);

                ChunkResult r2 = testChunk(half2);
                if (r2 != null && r2.isAnomaly) nextRound.add(half2);

                if (!r1.isAnomaly && !r2.isAnomaly) {
                    String logEntry = "Both halves disappeared as anomalous for group of " + group.size()
                            + ", may be intermittent";
                    log(logEntry);
                }
            }
            toNarrow = nextRound;
        }

        return isolatedParams;
    }

    private boolean verifyParam(String paramName) {
        Map<String, String> singleParam = Map.of(paramName, CanaryGenerator.randomCanaryValue());
        int confirmCount = 0;
        int attempts = 2;

        for (int i = 0; i < attempts; i++) {
            if (killed) return false;
            checkPaused();

            InjectionStyle style = getInjectionStyle();
            RequestResult result = sender.sendRequest(
                    config.getMethod(), config.getUrl(), singleParam,
                    config.getHeaders(), config.getBody(), style, config.getTimeoutMs());

            if (result == null || result.statusCode == 0) continue;

            ResponseSignature sig = buildSignature(result);
            AnomalyResult anomaly = AnomalyDetector.compare(sig, currentFactors, singleParam);
            if (anomaly.isAnomaly) {
                confirmCount++;
            }
        }

        return confirmCount >= 1;
    }

    private Factors currentFactors;

    private Factors establishBaseline() {
        int retries = config.getStableBaselineRetries();

        for (int attempt = 0; attempt < retries && !killed; attempt++) {
            checkPaused();
            log("Establishing baseline (attempt " + (attempt + 1) + "/" + retries + ")");

            String canaryParam = CanaryGenerator.randomCanaryParamName();
            String canaryValue = CanaryGenerator.randomCanaryValue();
            Map<String, String> canary = Map.of(canaryParam, canaryValue);

            InjectionStyle style = getInjectionStyle();

            RequestResult r1 = sender.sendRequest(
                    config.getMethod(), config.getUrl(), canary,
                    config.getHeaders(), config.getBody(), style, config.getTimeoutMs());
            if (r1 == null || r1.statusCode == 0) {
                log("Baseline request 1 failed");
                continue;
            }

            if (r1.statusCode == 400 || r1.statusCode == 413 || r1.statusCode == 429
                    || r1.statusCode == 503) {
                log("Target returned " + r1.statusCode + " — possible rate limiting or bad request");
            }

            RequestResult r2 = sender.sendRequest(
                    config.getMethod(), config.getUrl(), canary,
                    config.getHeaders(), config.getBody(), style, config.getTimeoutMs());
            if (r2 == null || r2.statusCode == 0) continue;

            ResponseSignature sig1 = buildSignature(r1);
            ResponseSignature sig2 = buildSignature(r2);

            Factors factors = AnomalyDetector.define(sig1, sig2, canaryParam, canaryValue, Collections.emptyList());

            String zzufParam = CanaryGenerator.randomCanaryParamName();
            String zzufValue = CanaryGenerator.randomCanaryValue();
            Map<String, String> zzuf = Map.of(zzufParam, zzufValue);

            boolean stable = true;
            for (int i = 0; i < 2; i++) {
                RequestResult r3 = sender.sendRequest(
                        config.getMethod(), config.getUrl(), zzuf,
                        config.getHeaders(), config.getBody(), style, config.getTimeoutMs());
                if (r3 == null) continue;

                ResponseSignature sig3 = buildSignature(r3);
                AnomalyResult anomaly = AnomalyDetector.compare(sig3, factors, zzuf);
                if (anomaly.isAnomaly && anomaly.reason != null) {
                    String reason = anomaly.reason;
                    log("Factor instability detected: " + reason + " — removing from baseline");

                    switch (reason) {
                        case "status_code_change": factors.sameCode = null; break;
                        case "headers_changed": factors.sameHeaders = null; break;
                        case "redirect_changed": factors.sameRedirect = null; break;
                        case "body_changed": factors.sameBody = null; break;
                        case "line_count_changed": factors.sameLineCount = null; break;
                        case "plaintext_changed": factors.samePlainText = null; break;
                        case "line_missing": factors.linesDiff = null; break;
                        default: log("Unhandled factor: " + reason); break;
                    }
                }
            }

            if (factors.hasAnyDefined()) {
                this.currentFactors = factors;
                return factors;
            }

            log("All factors unstable — retrying baseline");
        }

        return null;
    }

    private ResponseSignature buildSignature(RequestResult result) {
        if (result == null) return null;

        List<String> headerNames = ResponseComparer.extractHeaderNames(result.headers);
        String plainText = ResponseComparer.stripHtmlTags(result.body);
        int lineCount = result.body != null ? result.body.split("\n", -1).length : 0;
        List<String> words = ResponseComparer.extractWords(result.body);

        return new ResponseSignature(
                result.statusCode, result.contentLength, headerNames,
                result.redirectUrl, result.body, plainText,
                lineCount, Collections.emptyList(), words
        );
    }

    private InjectionStyle getInjectionStyle() {
        List<InjectionPoint> enabled = config.getEnabledInjectionPoints();

        if (enabled.contains(InjectionPoint.JSON)) return InjectionStyle.JSON_BODY;
        if (enabled.contains(InjectionPoint.BODY)) return InjectionStyle.FORM_BODY;
        return InjectionStyle.QUERY_STRING;
    }

    private Finding buildFinding(String paramName) {
        InjectionPoint ip = InjectionPoint.QUERY;
        if (config.getEnabledInjectionPoints().contains(InjectionPoint.JSON)) ip = InjectionPoint.JSON;
        else if (config.getEnabledInjectionPoints().contains(InjectionPoint.BODY)) ip = InjectionPoint.BODY;

        return new Finding(paramName, ip, "reflection+batch_diff", 90,
                200, 0, config.getUrl(), "");
    }

    private void log(String message) {
        if (logCallback != null) {
            logCallback.accept(message);
        }
    }

    private void updateProgress() {
        if (progressCallback != null) {
            progressCallback.accept(new ProgressInfo(totalCandidates, testedCandidates,
                    currentChunkIndex, totalChunks));
        }
    }

    private void checkPaused() {
        while (paused && !killed) {
            try {
                synchronized (pauseLock) { pauseLock.wait(100); }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private static class ChunkResult {
        final boolean isAnomaly;
        final Map<String, String> params;
        final boolean requestFailed;

        ChunkResult(boolean isAnomaly, Map<String, String> params, boolean requestFailed) {
            this.isAnomaly = isAnomaly;
            this.params = params;
            this.requestFailed = requestFailed;
        }
    }

    public static class ProgressInfo {
        public final int total;
        public final int tested;
        public final int currentBatch;
        public final int totalBatches;

        public ProgressInfo(int total, int tested, int currentBatch, int totalBatches) {
            this.total = total;
            this.tested = tested;
            this.currentBatch = currentBatch;
            this.totalBatches = totalBatches;
        }
    }
}
