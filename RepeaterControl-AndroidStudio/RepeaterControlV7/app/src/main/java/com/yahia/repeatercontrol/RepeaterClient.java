package com.yahia.repeatercontrol;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class RepeaterClient {

    private static final String STATIC_KEY = "RDpbLfCPsJZ7fiv";
    private static final String STATIC_DIC =
            "yLwVl0zKqws7LgKPRQ84Mdt708T1qQ3Ha7xv3H7NyU84p21BriUWBU43odz3iP4rBL3cD02KZci"
            + "XTysVXiV8ngg6vL48rPJyAUw0HurW20xqxv9aYb4M9wK1Ae0wlro510qXeU07kV57fQMc8L6aLg"
            + "MLwygtc0F10a0Dg70TOoouyFhdysuRMO51yY5ZlOZZLEal1h0t9YQW0Ko7oBwmCAHoic4HYbUy"
            + "VeU3sfQ1xtXcPcf1aT303wAQhv66qzW";

    private static final String ORIGIN = "http://tplinkrepeater.net";
    private static final String REFERER = "http://tplinkrepeater.net/";
    private static final MediaType TEXT_PLAIN = MediaType.parse("text/plain;charset=UTF-8");

    private static final RepeaterClient INSTANCE = new RepeaterClient();

    private final OkHttpClient client;
    private String baseUrl = "http://192.168.100.67";
    private String encodedSessionId = "";
    private String rawSessionId = "";

    private RepeaterClient() {
        this.client = new OkHttpClient.Builder()
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .writeTimeout(10, TimeUnit.SECONDS)
                .build();
    }

    public static RepeaterClient getInstance() {
        return INSTANCE;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public String getRawSessionId() {
        return rawSessionId;
    }

    public static String securityEncode(String a, String b, String dic) {
        StringBuilder out = new StringBuilder();
        int n = Math.max(a.length(), b.length());
        int s = dic.length();
        for (int i = 0; i < n; i++) {
            int u = i < a.length() ? a.charAt(i) : 187;
            int d = i < b.length() ? b.charAt(i) : 187;
            out.append(dic.charAt((u ^ d) % s));
        }
        return out.toString();
    }

    private static String urlEncodeSafe(String val) {
        try {
            return URLEncoder.encode(val, "UTF-8")
                    .replace("+", "%20")
                    .replace("%21", "!")
                    .replace("%27", "'")
                    .replace("%28", "(")
                    .replace("%29", ")")
                    .replace("%2A", "*");
        } catch (UnsupportedEncodingException e) {
            throw new RuntimeException(e);
        }
    }

    public static class Result {
        public final boolean success;
        public final int httpCode;
        public final String message;
        public final String rawBody;

        public Result(boolean success, int httpCode, String message, String rawBody) {
            this.success = success;
            this.httpCode = httpCode;
            this.message = message;
            this.rawBody = rawBody;
        }
    }

    public Result login(String inputBaseUrl, String password) throws IOException {
        this.baseUrl = inputBaseUrl.trim().replaceAll("/+$", "");
        String orgPwd = securityEncode(password, STATIC_KEY, STATIC_DIC);

        // Step 1: Request dynamic key and dictionary from 401 response
        Request challengeReq = new Request.Builder()
                .url(baseUrl + "/?code=7&asyn=1")
                .post(RequestBody.create(new byte[0], null))
                .header("Referer", REFERER)
                .header("Origin", ORIGIN)
                .build();

        String challengeBody;
        int challengeCode;
        try (Response resp = client.newCall(challengeReq).execute()) {
            challengeCode = resp.code();
            challengeBody = resp.body() != null ? resp.body().string() : "";
        }

        String[] lines = challengeBody.split("\r?\n");
        if (lines.length < 5) {
            return new Result(false, challengeCode,
                    "Unexpected challenge response (" + lines.length + " lines).", challengeBody);
        }

        String dynKey = lines[3];
        String dynDic = lines[4];
        String sessionId = securityEncode(orgPwd, dynKey, dynDic);
        String encodedId = urlEncodeSafe(sessionId);

        // Step 2: Activate session with calculated id
        Request loginReq = new Request.Builder()
                .url(baseUrl + "/?code=7&asyn=0&id=" + encodedId)
                .post(RequestBody.create(new byte[0], null))
                .header("Referer", REFERER)
                .header("Origin", ORIGIN)
                .build();

        try (Response resp = client.newCall(loginReq).execute()) {
            int code = resp.code();
            String body = resp.body() != null ? resp.body().string() : "";
            boolean ok = (code == 200) && body.trim().startsWith("00000");
            if (ok) {
                this.rawSessionId = sessionId;
                this.encodedSessionId = encodedId;
                return new Result(true, code, "Authenticated successfully.", body);
            }
            return new Result(false, code, "Authentication failed (HTTP " + code + ").", body);
        }
    }

    public Result saveWirelessSettings(String ssid, String pskSecret) throws IOException {
        if (encodedSessionId == null || encodedSessionId.isEmpty()) {
            return new Result(false, 0, "No active session. Please sign in first.", "");
        }

        String payload = "id 33|1,1,0\r\n"
                + "uUnit 0\r\n"
                + "cSsidPrefix \r\n"
                + "uRadiusIp 0.0.0.0\r\n"
                + "uRadiusGKUpdateIntvl 0\r\n"
                + "uPskGKUpdateIntvl 0\r\n"
                + "uKeyLength 0 0\r\n"
                + "cKeyVal 0 \r\n"
                + "uKeyLength 1 0\r\n"
                + "cKeyVal 1 \r\n"
                + "uKeyLength 2 0\r\n"
                + "cKeyVal 2 \r\n"
                + "uKeyLength 3 0\r\n"
                + "cKeyVal 3 \r\n"
                + "uRadiusPort 1812\r\n"
                + "uKeyType 1\r\n"
                + "uDefaultKey 1\r\n"
                + "bEnable 1\r\n"
                + "bBcastSsid 1\r\n"
                + "cSsid " + ssid + "\r\n"
                + "bSecurityEnable 1\r\n"
                + "uAuthType 3\r\n"
                + "uWEPSecOpt 3\r\n"
                + "uRadiusSecOpt 3\r\n"
                + "uPSKSecOpt 2\r\n"
                + "uRadiusEncryptType 4\r\n"
                + "uPSKEncryptType 3\r\n"
                + "cRadiusSecret \r\n"
                + "cPskSecret " + pskSecret + "\r\n"
                + "bSecCheck 0\r\n"
                + "bEnabled 1\r\n"
                + "cUsrPIN 40565521\r\n"
                + "bConfigured 0\r\n"
                + "bIsLocked 0\r\n";

        Request saveReq = new Request.Builder()
                .url(baseUrl + "/?code=1&asyn=0&id=" + encodedSessionId)
                .post(RequestBody.create(payload, TEXT_PLAIN))
                .header("Referer", REFERER)
                .header("Origin", ORIGIN)
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Accept", "text/plain, */*; q=0.01")
                .build();

        try (Response resp = client.newCall(saveReq).execute()) {
            int code = resp.code();
            String body = resp.body() != null ? resp.body().string() : "";
            boolean ok = (code == 200) && body.trim().startsWith("00000");
            return new Result(ok, code,
                    ok ? "Settings saved successfully." : "Save failed (HTTP " + code + ").",
                    body);
        }
    }
}
