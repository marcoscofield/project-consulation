package com.project.consulation.controller;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import java.io.*;
import java.net.*;
import java.util.Arrays;

public class OpenAIConnectivityCheck {

    private static void print(String s) { System.out.println(s); }

    public static void main(String[] args) {
        String host = "api.openai.com";
        int port = 443;
        String testUrl = "https://api.openai.com/v1/models";
        String apiKey = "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"; // 推荐从环境变量读取
        if (apiKey == null) {
            print("[WARN] 环境变量 OPENAI_API_KEY 未设置，测试时会收到 401/403（只要能连上就 OK）");
        }

        try {
            print("--- Java 版本 ---");
            print(System.getProperty("java.version"));
            print(System.getProperty("os.name") + " " + System.getProperty("os.version"));

            print("\n--- DNS 解析 ---");
            InetAddress[] addrs = InetAddress.getAllByName(host);
            for (InetAddress a : addrs) print("Resolved: " + a.getHostAddress());

            print("\n--- TCP 直连测试 (socket connect) ---");
            testTcpConnect(host, port, 10000);

            print("\n--- HttpsURLConnection 直接请求（默认）---");
            testHttpsRequest(testUrl, apiKey, null, 15000, 15000);

            print("\n--- 尝试 HTTP 代理（127.0.0.1:7897） - change to your proxy if needed ---");
            Proxy httpProxy = new Proxy(Proxy.Type.HTTP, new InetSocketAddress("127.0.0.1", 7897));
            testHttpsRequest(testUrl, apiKey, httpProxy, 15000, 15000);

            print("\n--- 尝试 SOCKS proxy（127.0.0.1:1080） - change to your proxy if needed ---");
            Proxy socksProxy = new Proxy(Proxy.Type.SOCKS, new InetSocketAddress("127.0.0.1", 1080));
            testHttpsRequest(testUrl, apiKey, socksProxy, 15000, 15000);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void testTcpConnect(String host, int port, int timeoutMs) {
        try (Socket sock = new Socket()) {
            sock.connect(new InetSocketAddress(host, port), timeoutMs);
            print("TCP connect OK -> " + host + ":" + port);
        } catch (Exception e) {
            print("TCP connect FAILED: " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }
    }

    private static void testHttpsRequest(String urlStr, String apiKey, Proxy proxy, int connectTimeout, int readTimeout) {
        HttpsURLConnection conn = null;
        try {
            // 强制 TLS1.2
            SSLContext sc = SSLContext.getInstance("TLSv1.2");
            sc.init(null, null, null);
            SSLSocketFactory tls12Factory = sc.getSocketFactory();

            URL url = new URL(urlStr);
            if (proxy == null) {
                conn = (HttpsURLConnection) url.openConnection();
            } else {
                conn = (HttpsURLConnection) url.openConnection(proxy);
            }

            conn.setSSLSocketFactory(tls12Factory); // 强制 TLS1.2
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(connectTimeout);
            conn.setReadTimeout(readTimeout);
            conn.setDoInput(true);

            if (apiKey != null && !apiKey.isEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer " + apiKey);
            }
            conn.connect();

            int code = conn.getResponseCode();
            print("HTTP status: " + code);
            InputStream in = (code < 400) ? conn.getInputStream() : conn.getErrorStream();
            BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            String line = br.readLine();
            print("Response first line (or error): " + (line == null ? "<empty>" : line));
            br.close();
        } catch (Exception e) {
            print("Https request FAILED: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            // 打印堆栈最后几行帮助定位
            StackTraceElement[] st = e.getStackTrace();
            if (st != null && st.length > 0) {
                print("Top stack:");
                for (int i = 0; i < Math.min(6, st.length); i++) {
                    print("  at " + st[i].toString());
                }
            }
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
