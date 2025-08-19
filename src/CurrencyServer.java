import org.apache.xmlrpc.WebServer;
import com.sun.net.httpserver.HttpServer;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

public class CurrencyServer
{
    private final Map<String, Double> rates = new HashMap<>();

    public CurrencyServer()
    {
        rates.put("USD", 41.40);
        rates.put("EUR", 48.50);
        rates.put("GBP", 55.90);
    }

    public double getRate(String code)
    {
        if (code == null) return -1;
        Double r = rates.get(code.trim().toUpperCase());
        return r == null ? -1 : r;
    }

    public static void main(String[] args)
    {
        try
        {
            CurrencyServer handler = new CurrencyServer();

            System.out.println("Старт XML-RPC (порт 8080)...");
            WebServer xml = new WebServer(8080);
            xml.addHandler("currency", handler);
            xml.start();

            System.out.println("Старт HTML (порт 8081)...");
            HttpServer http = HttpServer.create(new InetSocketAddress(8081), 0);

            http.createContext("/", ex ->
            {
                try
                {
                    byte[] page = Files.readAllBytes(Paths.get("web/page.html"));
                    ex.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
                    ex.sendResponseHeaders(200, page.length);
                    try (OutputStream os = ex.getResponseBody()) { os.write(page); }
                }
                catch (Exception e)
                {
                    byte[] msg = "HTML-сторінку не знайдено (web/page.html)".getBytes(StandardCharsets.UTF_8);
                    ex.sendResponseHeaders(404, msg.length);
                    try (OutputStream os = ex.getResponseBody()) { os.write(msg); }
                }
            });

            http.createContext("/style.css", ex -> {
                try
                {
                    byte[] css = Files.readAllBytes(Paths.get("web/style.css"));
                    ex.getResponseHeaders().add("Content-Type", "text/css; charset=utf-8");
                    ex.sendResponseHeaders(200, css.length);
                    try (OutputStream os = ex.getResponseBody()) { os.write(css); }
                }
                catch (Exception e)
                {
                    ex.sendResponseHeaders(404, -1);
                }
            });

            http.createContext("/rate", ex ->
            {
                if (!"POST".equalsIgnoreCase(ex.getRequestMethod()))
                {
                    ex.sendResponseHeaders(405, -1);
                    return;
                }

                String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

                String code = "";
                for (String p : body.split("&"))
                {
                    String[] kv = p.split("=", 2);
                    if (kv.length == 2 && kv[0].equals("code"))
                    {
                        code = URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
                    }
                }

                double rate = handler.getRate(code);
                String content = (rate < 0)
                        ? "<p class='error'>Валюта не знайдена.</p>"
                        : "<p><b>Курс " + code.toUpperCase() + " = " + rate + " грн</b></p>";

                String html = """
                        <!doctype html>
                        <html lang="uk">
                        <head>
                          <meta charset="utf-8">
                          <title>Курс валют — результат</title>
                          <link rel="stylesheet" href="/style.css">
                        </head>
                        <body>
                          <header><h1>Курс валют</h1></header>
                          <main>
                            <a href="/" class="btn-back">← Назад</a>
                            %s
                          </main>
                        </body>
                        </html>
                        """.formatted(content);

                byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
                ex.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
                ex.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
            });

            http.start();
            System.out.println("HTML → http://localhost:8081");
        }
        catch (Exception e)
        {
            System.err.println("Помилка сервера: " + e.getMessage());
        }
    }
}

