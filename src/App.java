import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class App {
    private static final int PORT = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
    private static final AtomicInteger ORDER_SEQUENCE = new AtomicInteger(1000);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private record Product(int id, String name, String description, double price, String badge) {
    }

    private static final List<Product> PRODUCTS = Arrays.asList(
            new Product(1, "Curso Java do Zero", "Formacao completa para entrar no mercado.", 129.90, "Mais vendido"),
            new Product(2, "Java Spring Boot API", "Projeto real de API REST com banco de dados.", 179.90, "Portfolio"),
            new Product(3, "Ebook Entrevistas Java", "Perguntas tecnicas e respostas para entrevistas.", 39.90, "Carreira"),
            new Product(4, "Mentoria Java Jr", "Plano de estudos e revisao de curriculo.", 249.90, "Novo")
    );

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", PORT), 0);
        server.createContext("/health", exchange -> {
            if (!"GET".equals(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }
            sendResponse(exchange, 200, "text/plain; charset=UTF-8", "OK".getBytes(StandardCharsets.UTF_8));
        });
        server.createContext("/", new HomeHandler());
        server.createContext("/style.css", new CssHandler());
        server.createContext("/script.js", new JsHandler());
        server.createContext("/api/products", new ProductsApiHandler());
        server.createContext("/checkout", new CheckoutHandler());
        server.setExecutor(null);
        server.start();

        System.out.printf("Servidor iniciado em http://localhost:%d%n", PORT);
    }

    private static class HomeHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }

            String html = """
                    <!doctype html>
                    <html lang="pt-BR">
                    <head>
                      <meta charset="UTF-8" />
                      <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                      <title>DevJava Store | Loja Simples em Java</title>
                      <link rel="stylesheet" href="/style.css" />
                    </head>
                    <body>
                      <header class="hero">
                        <div class="container">
                          <p class="eyebrow">Projeto de Portfolio Java</p>
                          <h1>DevJava Store</h1>
                          <p>Site de vendas simples feito em Java puro, sem framework, ideal para publicar no GitHub e mostrar base de backend + frontend.</p>
                          <div class="hero-actions">
                            <a class="button" href="#produtos">Ver produtos</a>
                            <a class="button button-secondary" href="#checkout">Comprar agora</a>
                          </div>
                        </div>
                      </header>

                      <main class="container">
                        <section id="produtos" class="catalogo">
                          <div class="section-title">
                            <h2>Produtos</h2>
                            <p>Adicione itens no carrinho e finalize uma compra simulada. Use somente dados ficticios. Nenhum pagamento real sera realizado.</p>
                          </div>
                          <div id="product-grid" class="grid"></div>
                        </section>

                        <section class="checkout-card" id="checkout">
                          <h2>Finalizar compra</h2>
                          <form action="/checkout" method="post" id="checkout-form">
                            <label>
                              Nome completo
                              <input type="text" name="customerName" placeholder="Cliente Teste" maxlength="120" required>
                            </label>
                            <label>
                              Email
                              <input type="email" name="customerEmail" placeholder="teste@example.com" maxlength="254" required>
                            </label>
                            <label>
                              Itens selecionados
                              <input type="text" name="cart" id="cart-input" placeholder="Nenhum item selecionado" required readonly>
                            </label>
                            <button type="submit">Concluir pedido</button>
                          </form>
                        </section>
                      </main>

                      <a class="quick-buy" href="#checkout">Ir para compra</a>

                      <footer>
                        <div class="container footer-content">
                          <p>Feito com Java + HttpServer | Demonstracao sem pagamentos</p>
                          <p id="cart-total">Total: R$ 0,00</p>
                        </div>
                      </footer>

                      <script src="/script.js"></script>
                    </body>
                    </html>
                    """;

            sendResponse(exchange, 200, "text/html; charset=UTF-8", html.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static class CssHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }

            String css = """
                    :root {
                      --bg: #f8f5ef;
                      --surface: #fffdf9;
                      --ink: #1f2421;
                      --accent: #0d5c63;
                      --accent-2: #44a1a0;
                      --line: #d9d3c7;
                    }

                    * { box-sizing: border-box; }
                    body {
                      margin: 0;
                      font-family: "Segoe UI", Tahoma, sans-serif;
                      color: var(--ink);
                      background: radial-gradient(circle at top right, #e2f2ef, var(--bg));
                    }

                    .container {
                      width: min(1000px, 92%);
                      margin: 0 auto;
                    }

                    .hero {
                      padding: 72px 0 56px;
                      background: linear-gradient(130deg, #0f766e, #115e59);
                      color: #f5fffe;
                    }

                    .hero h1 { margin: 8px 0; font-size: clamp(2rem, 4vw, 3rem); }
                    .eyebrow { text-transform: uppercase; letter-spacing: 0.1em; font-size: 0.8rem; opacity: 0.9; }

                    .button {
                      display: inline-block;
                      margin-top: 16px;
                      background: #ffd166;
                      color: #222;
                      padding: 10px 16px;
                      border-radius: 10px;
                      font-weight: 600;
                      text-decoration: none;
                    }

                    .hero-actions {
                      display: flex;
                      gap: 10px;
                      flex-wrap: wrap;
                    }

                    .button-secondary {
                      background: #ffffff;
                    }

                    .confirmation { padding: 40px 0; }
                    .catalogo { padding: 36px 0 16px; }
                    .section-title h2 { margin-bottom: 8px; }
                    .section-title p { margin-top: 0; color: #4b5a58; }

                    .grid {
                      display: grid;
                      gap: 14px;
                      grid-template-columns: repeat(auto-fit, minmax(210px, 1fr));
                    }

                    .card {
                      background: var(--surface);
                      border: 1px solid var(--line);
                      border-radius: 14px;
                      padding: 16px;
                      box-shadow: 0 8px 24px rgba(0,0,0,0.05);
                    }

                    .badge {
                      display: inline-block;
                      padding: 4px 8px;
                      font-size: 0.75rem;
                      border-radius: 999px;
                      background: #def4f2;
                      color: #0b4f53;
                      margin-bottom: 8px;
                    }

                    .price { font-size: 1.3rem; font-weight: 700; margin: 10px 0; }

                    .actions {
                      display: grid;
                      gap: 8px;
                    }

                    .card button, .checkout-card button {
                      width: 100%;
                      border: 0;
                      background: var(--accent);
                      color: #fff;
                      padding: 10px 12px;
                      border-radius: 10px;
                      cursor: pointer;
                      font-weight: 600;
                    }

                    .card .buy-now {
                      background: var(--accent-2);
                    }

                    .checkout-card {
                      background: #fff;
                      margin: 24px 0 54px;
                      border: 1px solid var(--line);
                      border-radius: 14px;
                      padding: 20px;
                    }

                    form {
                      display: grid;
                      gap: 12px;
                    }

                    label {
                      display: grid;
                      gap: 5px;
                      font-weight: 600;
                    }

                    input {
                      width: 100%;
                      border: 1px solid #c8c0b2;
                      border-radius: 8px;
                      padding: 10px;
                      font: inherit;
                    }

                    footer {
                      border-top: 1px solid #d9d3c7;
                      background: #f4efe5;
                      padding: 16px 0;
                    }

                    .footer-content {
                      display: flex;
                      gap: 16px;
                      justify-content: space-between;
                      align-items: center;
                      flex-wrap: wrap;
                    }

                    .quick-buy {
                      position: fixed;
                      right: 16px;
                      bottom: 16px;
                      background: #ffd166;
                      color: #222;
                      font-weight: 700;
                      text-decoration: none;
                      padding: 10px 14px;
                      border-radius: 999px;
                      box-shadow: 0 6px 20px rgba(0, 0, 0, 0.25);
                    }
                    """;

            sendResponse(exchange, 200, "text/css; charset=UTF-8", css.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static class JsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }

            String js = """
                    const cart = [];

                    const brl = new Intl.NumberFormat('pt-BR', {
                      style: 'currency',
                      currency: 'BRL'
                    });

                    async function loadProducts() {
                      const response = await fetch('/api/products');
                      const products = await response.json();
                      const grid = document.getElementById('product-grid');

                      products.forEach((product) => {
                        const card = document.createElement('article');
                        card.className = 'card';
                        card.innerHTML = `
                          <span class="badge">${product.badge}</span>
                          <h3>${product.name}</h3>
                          <p>${product.description}</p>
                          <p class="price">${brl.format(product.price)}</p>
                          <div class="actions">
                            <button type="button" class="add-cart">Adicionar ao carrinho</button>
                            <button type="button" class="buy-now">Comprar agora</button>
                          </div>
                        `;

                        const addButton = card.querySelector('.add-cart');
                        const buyNowButton = card.querySelector('.buy-now');
                        addButton.addEventListener('click', () => addToCart(product));
                        buyNowButton.addEventListener('click', () => buyNow(product));
                        grid.appendChild(card);
                      });
                    }

                    function addToCart(product) {
                      cart.push(product);
                      updateCartUI();
                    }

                    function buyNow(product) {
                      cart.length = 0;
                      cart.push(product);
                      updateCartUI();
                      goToCheckout();
                    }

                    function updateCartUI() {
                      const cartInput = document.getElementById('cart-input');
                      const totalLabel = document.getElementById('cart-total');

                      if (cart.length === 0) {
                        cartInput.value = '';
                        totalLabel.textContent = 'Total: R$ 0,00';
                        return;
                      }

                      const names = cart.map((p) => p.name).join(', ');
                      const total = cart.reduce((sum, p) => sum + p.price, 0);

                      cartInput.value = names;
                      totalLabel.textContent = `Total: ${brl.format(total)}`;
                    }

                    function goToCheckout() {
                      const checkout = document.getElementById('checkout');
                      const nameInput = document.querySelector('input[name="customerName"]');
                      checkout.scrollIntoView({ behavior: 'smooth', block: 'start' });
                      setTimeout(() => nameInput.focus(), 350);
                    }

                    loadProducts();
                    """;

            sendResponse(exchange, 200, "application/javascript; charset=UTF-8", js.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static class ProductsApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }

            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < PRODUCTS.size(); i++) {
                Product p = PRODUCTS.get(i);
                json.append(String.format(Locale.US,
                        "{\"id\":%d,\"name\":\"%s\",\"description\":\"%s\",\"price\":%.2f,\"badge\":\"%s\"}",
                        p.id(), escapeJson(p.name()), escapeJson(p.description()), p.price(), escapeJson(p.badge())));
                if (i < PRODUCTS.size() - 1) {
                    json.append(",");
                }
            }
            json.append("]");

            sendResponse(exchange, 200, "application/json; charset=UTF-8", json.toString().getBytes(StandardCharsets.UTF_8));
        }
    }

    private static class CheckoutHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }

            String type = exchange.getRequestHeaders().getFirst("Content-Type");
            if (type == null || !type.split(";", 2)[0].trim().equalsIgnoreCase("application/x-www-form-urlencoded")) {
                sendResponse(exchange, 415, "text/plain; charset=UTF-8", "Formato invalido".getBytes(StandardCharsets.UTF_8));
                return;
            }
            byte[] body = exchange.getRequestBody().readNBytes(8193);
            if (body.length > 8192) {
                sendResponse(exchange, 413, "text/plain; charset=UTF-8", "Pedido muito grande".getBytes(StandardCharsets.UTF_8));
                return;
            }
            Map<String, String> fields;
            try {
                fields = parseForm(new String(body, StandardCharsets.UTF_8));
            } catch (IllegalArgumentException e) {
                sendResponse(exchange, 400, "text/plain; charset=UTF-8", "Formulario invalido".getBytes(StandardCharsets.UTF_8));
                return;
            }

            String customerName = fields.getOrDefault("customerName", "").trim();
            String customerEmail = fields.getOrDefault("customerEmail", "").trim();
            String cartItems = fields.getOrDefault("cart", "").trim();

            if (customerName.isBlank() || customerName.length() > 120 ||
                    customerEmail.length() > 254 || !customerEmail.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") ||
                    cartItems.isBlank() || cartItems.length() > 2000 ||
                    Arrays.stream(cartItems.split(", ", -1)).anyMatch(name ->
                            PRODUCTS.stream().noneMatch(product -> product.name().equals(name)))) {
                sendResponse(exchange, 400, "text/plain; charset=UTF-8", "Dados do pedido invalidos".getBytes(StandardCharsets.UTF_8));
                return;
            }
            int orderId = ORDER_SEQUENCE.incrementAndGet();
            String now = LocalDateTime.now().format(DATE_FORMAT);

            String response = """
                    <!doctype html>
                    <html lang="pt-BR">
                    <head>
                      <meta charset="UTF-8" />
                      <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                      <title>Pedido confirmado</title>
                      <link rel="stylesheet" href="/style.css" />
                    </head>
                    <body>
                      <main class="container confirmation">
                        <section class="checkout-card">
                          <h1>Pedido confirmado</h1>
                          <p>Obrigado, %s.</p>
                          <p><strong>Numero do pedido:</strong> #%d</p>
                          <p><strong>Data:</strong> %s</p>
                          <p><strong>Email:</strong> %s</p>
                          <p><strong>Itens:</strong> %s</p>
                          <a class="button" href="/">Voltar para a loja</a>
                        </section>
                      </main>
                    </body>
                    </html>
                    """.formatted(
                    escapeHtml(customerName),
                    orderId,
                    escapeHtml(now),
                    escapeHtml(customerEmail),
                    escapeHtml(cartItems)
            );

            sendResponse(exchange, 200, "text/html; charset=UTF-8", response.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void sendMethodNotAllowed(HttpExchange exchange) throws IOException {
        sendResponse(exchange, 405, "text/plain; charset=UTF-8", "Metodo nao permitido".getBytes(StandardCharsets.UTF_8));
    }

    private static void sendResponse(HttpExchange exchange, int statusCode, String contentType, byte[] data) throws IOException {
        Headers headers = exchange.getResponseHeaders();
        headers.set("Content-Type", contentType);
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("X-Frame-Options", "DENY");
        headers.set("Referrer-Policy", "no-referrer");
        headers.set("Cache-Control", "no-store");
        headers.set("Content-Security-Policy", "default-src 'none'; script-src 'self'; style-src 'self'; connect-src 'self'; img-src 'self'; form-action 'self'; base-uri 'none'; frame-ancestors 'none'");
        exchange.sendResponseHeaders(statusCode, data.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(data);
        }
    }

    private static Map<String, String> parseForm(String formData) {
        Map<String, String> fields = new HashMap<>();
        if (formData == null || formData.isBlank()) {
            return fields;
        }

        String[] pairs = formData.split("&");
        for (String pair : pairs) {
            String[] keyValue = pair.split("=", 2);
            String key = decode(keyValue[0]);
            String value = keyValue.length > 1 ? decode(keyValue[1]) : "";
            fields.put(key, value);
        }
        return fields;
    }

    private static String decode(String text) {
        return URLDecoder.decode(text, StandardCharsets.UTF_8);
    }

    private static String escapeHtml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private static String escapeJson(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }
}
