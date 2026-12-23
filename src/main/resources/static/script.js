"use strict";
const root = document.documentElement;
const themeKey = "devjava.theme";
let main, nav;
let theme = matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light";
try {
  const saved = localStorage.getItem(themeKey);
  if (saved === "dark" || saved === "light") theme = saved;
} catch {
  // O navegador pode bloquear o armazenamento local.
}
root.dataset.theme = theme;

const $ = (s) => document.querySelector(s),
  path = location.pathname,
  params = new URLSearchParams(location.search);
const money = (n) =>
  n.toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
let state, products, user, timer;
function notice(message) {
  const box = $("#notice");
  box.hidden = false;
  box.textContent = message;
  clearTimeout(timer);
  timer = setTimeout(() => (box.hidden = true), 5000);
}
function el(tag, cls, ...children) {
  const node = document.createElement(tag);
  node.className = cls;
  for (const child of children)
    if (child != null) {
      if (child instanceof Node) node.append(child);
      else {
        const text = document.createTextNode("");
        text.textContent = child;
        node.append(text);
      }
    }
  return node;
}
const div = (cls, ...kids) => el("div", cls, ...kids),
  row = (...kids) => div("row", ...kids),
  actions = (...kids) => div("actions", ...kids),
  p = (text) => el("p", "", text),
  title = (text) => el("h1", "", text);
function link(url, label, cls = "") {
  let a = el("a", cls, label);
  a.href = url;
  return a;
}
function picture(id) {
  let img = el("img", "");
  img.src = "/images/" + id + ".svg";
  img.alt = "";
  return img;
}
const icons = {
  moon: "M20.8 14A9 9 0 0 1 10 3.2 9 9 0 1 0 20.8 14Z",
  sun: "M17 12a5 5 0 1 1-10 0 5 5 0 1 1 10 0ZM12 2v2m0 16v2M2 12h2m16 0h2M5 5l1.4 1.4m11.2 11.2L19 19M5 19l1.4-1.4M17.6 6.4 19 5",
  cart: "M2 3h3l3 13h11l3-10H6M10 20a1 1 0 1 1-2 0 1 1 0 1 1 2 0M20 20a1 1 0 1 1-2 0 1 1 0 1 1 2 0",
  menu: "M3 5h18M3 12h18M3 19h18",
  arrow: "M4 12h16m-7-7 7 7-7 7",
  trash: "M3 6h18M9 6V3h6v3M6 6l1 15h10l1-15M10 10v7m4-7v7",
};
function icon(name) {
  let svg = document.createElementNS("http://www.w3.org/2000/svg", "svg"),
    line = document.createElementNS(svg.namespaceURI, "path");
  svg.setAttribute("viewBox", "0 0 24 24");
  svg.setAttribute("aria-hidden", "true");
  line.setAttribute("d", icons[name]);
  svg.append(line);
  return svg;
}
function button(label, fn, cls = "", aria) {
  let b = el("button", cls, label);
  b.type = "button";
  if (aria) b.setAttribute("aria-label", aria);
  b.onclick = async () => {
    b.disabled = true;
    try {
      await fn(b);
    } catch (e) {
      notice(e.message);
    } finally {
      b.disabled = false;
    }
  };
  return b;
}
async function api(route, data) {
  let response = await fetch(
    "/api/" + route,
    data
      ? {
          method: "POST",
          headers: { "X-CSRF-Token": state.csrf },
          body: new URLSearchParams(data),
        }
      : {},
  );
  let json = await response.json();
  if (!response.ok) throw Error(json.error || "Tente novamente.");
  return json;
}
function themeButton() {
  const toggle = el("button", "icon theme");
  toggle.type = "button";
  function render() {
    const dark = root.dataset.theme === "dark";
    toggle.replaceChildren(icon(dark ? "sun" : "moon"));
    toggle.title = dark ? "Ativar tema claro" : "Ativar tema escuro";
    toggle.setAttribute("aria-label", toggle.title);
  }
  toggle.onclick = () => {
    root.dataset.theme = root.dataset.theme === "dark" ? "light" : "dark";
    render();
    try {
      localStorage.setItem(themeKey, root.dataset.theme);
    } catch {
      // A troca ainda funciona nesta página.
    }
  };
  render();
  return toggle;
}
function header() {
  user = state.user[0];
  let brand = link("/", el("b", "", "</>"), "brand");
  brand.append("DevJava", el("span", "", "Store"));
  let count = state.cart.items.reduce((sum, i) => sum + i.quantity, 0);
  let basket = link("/carrinho", icon("cart"), "icon");
  basket.append(String(count));
  basket.setAttribute("aria-label", "Carrinho, " + count + " itens");
  let menu = button(
    icon("menu"),
    (b) => b.setAttribute("aria-expanded", nav.classList.toggle("open")),
    "icon menu",
    "Menu",
  );
  menu.setAttribute("aria-expanded", "false");
  nav.replaceChildren(
    brand,
    div(
      "links",
      link("/", "Início", path === "/" ? "active" : ""),
      link(
        "/produtos",
        "Produtos",
        path.startsWith("/produto") ? "active" : "",
      ),
    ),
    themeButton(),
    basket,
    user
      ? actions(
          link("/conta", "Minha conta"),
          button(
            "Sair",
            async () => {
              await api("logout", {});
              location.assign("/");
            },
            "soft",
          ),
        )
      : actions(
          link("/entrar", "Entrar"),
          link("/cadastro", "Cadastrar", "btn"),
        ),
    menu,
  );
}
async function change(id, quantity) {
  state = await api("cart", { id, quantity });
  header();
  if (path === "/carrinho") basketPage(false);
  else notice("Produto adicionado ao carrinho.");
}
function add(id, amount = 1) {
  let current = state.cart.items.find((i) => i.id === id)?.quantity || 0;
  if (current + amount > 10) throw Error("Limite de 10 unidades por produto.");
  return change(id, current + amount);
}
function grid(items) {
  if (!items.length)
    return p(
      "Nenhum produto encontrado. Experimente outro termo ou categoria.",
    );
  return div(
    "grid",
    ...items.map((x) => {
      let url = "/produto?id=" + x.id,
        cover = link(url, picture(x.id));
      cover.append(el("span", "badge", x.badge));
      return el(
        "article",
        "card",
        cover,
        div(
          "info",
          el("small", "", x.category),
          el("h3", "", link(url, x.name)),
          p(x.description),
          row(
            el("span", "price", money(x.price)),
            button(
              icon("cart"),
              () => add(x.id),
              "icon",
              "Adicionar " + x.name + " ao carrinho",
            ),
          ),
        ),
      );
    }),
  );
}
const categories = () => [...new Set(products.map((x) => x.category))];
function home() {
  let cta = link("/produtos", "Explorar produtos", "btn");
  cta.append(icon("arrow"));
  main.replaceChildren(
    div(
      "hero",
      el(
        "article",
        "",
        el("small", "", "//  Formação em Java"),
        el("h1", "", "Seu próximo nível ", el("strong", "", "começa em Java.")),
        p(
          "Cursos, e-books e mentorias para escrever código melhor e avançar na carreira.",
        ),
        cta,
      ),
      picture("hero"),
    ),
    el(
      "section",
      "",
      row(
        el("h2", "", "Produtos em destaque"),
        link("/produtos", "Ver todos →"),
      ),
      grid(products),
    ),
    el(
      "section",
      "",
      row(
        el("h2", "", "Categorias"),
        actions(
          ...categories().map((c) =>
            link("/produtos?categoria=" + encodeURIComponent(c), c, "btn soft"),
          ),
        ),
      ),
    ),
    div(
      "benefits",
      el("b", "", "✓ Aprendizado prático"),
      el("b", "", "✓ Conteúdo em português"),
      el("b", "", "✓ Compra simulada, sem cobrança"),
    ),
  );
}
function field(type, name, label) {
  let f = el("input", "");
  f.type = type;
  f.name = name;
  f.placeholder = label;
  f.setAttribute("aria-label", label);
  return f;
}
function select(label, options) {
  let f = el("select", "", ...options.map((o) => el("option", "", o)));
  f.setAttribute("aria-label", label);
  return f;
}
function catalog() {
  const q = field("search", "q", "Buscar por nome ou descrição"),
    cat = select("Categoria", ["Todas as categorias", ...categories()]),
    sort = select("Ordenar por", [
      "Destaques",
      "Menor preço",
      "Maior preço",
      "Nome",
    ]),
    results = div("");
  if (categories().includes(params.get("categoria")))
    cat.value = params.get("categoria");
  function filter() {
    let list = products.filter(
      (x) =>
        (!cat.selectedIndex || x.category === cat.value) &&
        (x.name + " " + x.description)
          .toLowerCase()
          .includes(q.value.trim().toLowerCase()),
    );
    if (sort.selectedIndex)
      list.sort(
        [
          null,
          (a, b) => a.price - b.price,
          (a, b) => b.price - a.price,
          (a, b) => a.name.localeCompare(b.name, "pt-BR"),
        ][sort.selectedIndex],
      );
    results.replaceChildren(grid(list));
  }
  q.oninput = cat.onchange = sort.onchange = filter;
  filter();
  main.replaceChildren(
    title("Produtos"),
    div("actions filters", q, cat, sort),
    results,
  );
}
function quantity(n) {
  let f = field("number", "quantity", "Quantidade");
  f.min = 1;
  f.max = 10;
  f.value = n;
  return f;
}
function detail() {
  let x = products.find((x) => String(x.id) === params.get("id"));
  if (!x) return empty("Produto indisponível");
  let n = quantity(1);
  main.replaceChildren(
    div(
      "panel detail",
      picture(x.id),
      div(
        "",
        link("/produtos", "← Produtos", "back"),
        p(x.category + " · Disponível"),
        title(x.name),
        p(x.details),
        el("h2", "", money(x.price)),
        el("br", ""),
        actions(
          n,
          button("Adicionar ao carrinho", () => {
            if (n.reportValidity() && n.value) return add(x.id, +n.value);
          }),
        ),
      ),
    ),
  );
}
function empty(message) {
  main.replaceChildren(
    div("panel", title(message), link("/produtos", "Explorar produtos", "btn")),
  );
}
function summary(cart, edit = false) {
  return div(
    "",
    ...cart.items.map((i) => {
      let qty = quantity(i.quantity);
      qty.onchange = async () => {
        try {
          if (!qty.value || !qty.reportValidity())
            throw Error("Escolha de 1 a 10 unidades.");
          await change(i.id, +qty.value);
        } catch (e) {
          qty.value = i.quantity;
          notice(e.message);
        }
      };
      return div(
        "row line",
        picture(i.id),
        div("", el("b", "", i.name), p(money(i.price) + " por unidade")),
        edit ? qty : "× " + i.quantity,
        el("b", "", money(i.price * i.quantity)),
        edit
          ? button(
              icon("trash"),
              () => change(i.id, 0),
              "icon",
              "Remover " + i.name,
            )
          : null,
      );
    }),
    row(el("b", "", "Total"), el("span", "price", money(cart.total))),
  );
}
const login = "/entrar?retorno=checkout";
function basketPage(checkout) {
  if (checkout && !user) return location.replace(login);
  if (!state.cart.items.length) return empty("Seu carrinho está vazio");
  main.replaceChildren(
    title(checkout ? "Confirmar pedido" : "Meu carrinho"),
    div(
      "panel",
      checkout ? p(user.name + " · " + user.email) : null,
      summary(state.cart, !checkout),
      el("hr", ""),
      p("Compra simulada. Nenhum pagamento será realizado."),
      row(
        link("/produtos", "Continuar comprando"),
        checkout
          ? button("Confirmar compra simulada", async () => {
              let order = await api("checkout", {});
              location.replace("/confirmacao?id=" + order.id);
            })
          : link(user ? "/checkout" : login, "Finalizar compra", "btn"),
      ),
    ),
  );
}
function auth(signup) {
  const returning = params.get("retorno") === "checkout",
    name = field("text", "name", "Apelido"),
    mail = field(
      "email",
      "email",
      state.demo ? "apelido@example.com" : "E-mail",
    ),
    pw = field("password", "password", "Senha");
  name.maxLength = 60;
  name.minLength = 2;
  mail.maxLength = 254;
  pw.minLength = 10;
  pw.maxLength = 72;
  pw.autocomplete = signup ? "new-password" : "current-password";
  name.required = mail.required = pw.required = true;
  let submit = el("button", "", signup ? "Criar conta" : "Entrar"),
    error = p("");
  error.setAttribute("role", "alert");
  let form = el(
    "form",
    "",
    title(signup ? "Criar conta" : "Entrar"),
    state.demo
      ? p(
          "Demonstração temporária. Use apelido, e-mail fictício @example.com e uma senha exclusiva. Os dados são apagados ao reiniciar.",
        )
      : null,
    signup ? el("label", "", "Apelido", name) : null,
    el("label", "", "E-mail", mail),
    el("label", "", "Senha", pw),
    row(
      button(
        "Mostrar senha",
        (b) => {
          pw.type = pw.type === "password" ? "text" : "password";
          b.textContent =
            pw.type === "text" ? "Ocultar senha" : "Mostrar senha";
        },
        "soft",
      ),
    ),
    p("Mínimo de 10 caracteres e máximo de 72 bytes."),
    error,
    submit,
    link(
      (signup ? "/entrar" : "/cadastro") +
        (returning ? "?retorno=checkout" : ""),
      signup ? "Já tenho conta" : "Criar uma conta",
    ),
  );
  form.onsubmit = async (e) => {
    e.preventDefault();
    submit.disabled = true;
    try {
      await api(signup ? "register" : "login", new FormData(form));
      location.replace(returning ? "/checkout" : "/conta");
    } catch (e) {
      error.textContent = e.message;
      submit.disabled = false;
    }
  };
  main.replaceChildren(form);
}
async function historyPage(confirm) {
  if (!user) return location.replace("/entrar");
  let orders = await api("orders");
  if (confirm) orders = orders.filter((o) => String(o.id) === params.get("id"));
  if (confirm && !orders.length) return empty("Pedido não encontrado");
  main.replaceChildren(
    title(confirm ? "Pedido confirmado" : "Minha conta"),
    p(user.name + " · " + user.email),
    confirm
      ? link("/conta", "Ver meus pedidos →", "back")
      : el("h2", "", "Meus pedidos"),
    el("br", ""),
    ...orders.map((o) =>
      div(
        "panel",
        row(el("h3", "", "Pedido #" + o.id), el("b", "", o.status)),
        p(new Date(o.date).toLocaleString("pt-BR") + " · Compra simulada"),
        summary(o.cart),
      ),
    ),
    orders.length ? null : p("Você ainda não tem pedidos."),
  );
}
async function load() {
  [state, products] = await Promise.all([api("session"), api("products")]);
  header();
  await {
    "/": home,
    "/produtos": catalog,
    "/produto": detail,
    "/carrinho": () => basketPage(false),
    "/entrar": () => auth(false),
    "/cadastro": () => auth(true),
    "/checkout": () => basketPage(true),
    "/conta": () => historyPage(false),
    "/confirmacao": () => historyPage(true),
  }[path]();
  document.title = ($("h1")?.textContent || "Loja") + " | DevJava Store";
}
window.onpageshow = (e) => {
  if (e.persisted) location.reload();
};
document.addEventListener("DOMContentLoaded", () => {
  main = $("main");
  nav = $("nav");
  load().catch((e) =>
    main.replaceChildren(p(e.message), link("/", "Voltar ao início")),
  );
});
