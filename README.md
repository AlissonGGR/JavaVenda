# DevJava Store 2.0

[Visitar a demonstração](https://devjava-store.onrender.com) · [Integração contínua](https://github.com/AlissonGGR/JavaVenda/actions)

Loja demonstrativa de cursos, livros digitais e mentorias Java, desenvolvida por Alisson Ramos. O projeto mostra como implementar uma compra autenticada com o servidor HTTP do JDK, uma interface sem framework e persistência relacional. Não há cobrança, entrega de conteúdo ou envio de e-mails.

**Na demonstração pública, use um apelido, um endereço fictício terminado em `@example.com` e uma senha exclusiva.** Contas e pedidos ficam em memória até o processo reiniciar. Suspensão, troca de instância e deploy podem apagar os dados. O primeiro acesso ao Render gratuito pode demorar.

## Experiência de compra

O catálogo permite pesquisar nome e descrição, filtrar por categoria e ordenar por preço ou nome. Cada produto tem uma página de detalhes. É possível alterar quantidades, remover itens e revisar o total antes de confirmar. O carrinho acompanha a autenticação na mesma sessão. A conta mostra número, data, status, itens e valores de cada pedido.

~~~mermaid
flowchart LR
  Início --> Catálogo --> Detalhes --> Carrinho
  Carrinho --> A{Entrou?}
  A -->|Sim| Checkout
  A -->|Não| Login[Login ou cadastro] --> Checkout
  Checkout --> Confirmação --> Histórico
~~~

## Arquitetura

Java 17, HttpServer do JDK, Maven, JDBC, H2, PostgreSQL, Gson, jBCrypt e JUnit 5. A interface usa HTML, CSS, JavaScript e ilustrações SVG locais.

~~~mermaid
flowchart TD
  Browser[Navegador] --> HTTP[HttpServer e Router]
  HTTP --> Assets[HTML, CSS, JS e SVG]
  HTTP --> Security[Sessões, CSRF e limites]
  HTTP --> Logic[Auth e Shopping]
  Logic --> Users[Users]
  HTTP --> Catalog[Catalog e Orders]
  Users --> JDBC[(PostgreSQL ou H2)]
  Catalog --> JDBC
~~~

| Diretório ou arquivo | Responsabilidade |
| --- | --- |
| src/main/java/com/devjavastore/App.java | Inicialização, porta e executor HTTP |
| controller, security | Rotas, respostas, cookies, origem, sessões e limites |
| model, service | Domínio, autenticação e cálculo de preços |
| repository | Consultas parametrizadas e gravação transacional |
| src/main/resources/db/V1.sql | Esquema inicial idempotente e quatro produtos |
| src/main/resources/static | Interface compartilhada pelas rotas da loja |
| src/test/java | Testes com servidor real em porta aleatória |
| .github/workflows/ci.yml | Compilação estrita, testes e verificação da imagem |

### Modelo relacional

~~~mermaid
erDiagram
  usuarios ||--o{ pedidos : realiza
  pedidos ||--|{ itens_pedido : contem
  categorias ||--o{ produtos : agrupa
  produtos ||--o{ itens_pedido : origina
~~~

O e-mail normalizado é único. Cada item guarda nome, preço unitário e quantidade na data da compra. A chave composta impede repetir o produto no mesmo pedido. O histórico usa um índice por usuário e pedido. Pedido e itens são gravados na mesma transação. Valores usam DECIMAL e BigDecimal.

## Execução local

Com Java 17 e Maven 3.9, na raiz do projeto, execute

~~~bash
mvn -B compile dependency:copy-dependencies -DincludeScope=runtime
java -cp 'target/classes:target/dependency/*' com.devjavastore.App
~~~

Abra http://localhost:8080. No Windows, use ponto e vírgula entre os caminhos do classpath. Como alternativa, com Docker, execute

~~~bash
docker build -t devjava .
docker run --rm -p 127.0.0.1:8080:8080 -e SECURE_COOKIES=false devjava
~~~

### Configuração

As variáveis são lidas do ambiente. O arquivo .env.example serve apenas como referência.

| Variável | Uso |
| --- | --- |
| PORT | Porta HTTP, padrão 8080, em todas as interfaces |
| SECURE_COOKIES | true na imagem para HTTPS. O Render também ativa esse modo automaticamente |
| JDBC_URL | Sem valor definido, usa H2 em memória e restringe os e-mails a example.com. Com PostgreSQL use jdbc:postgresql://host:5432/base e TLS verificado para conexões externas |
| DB_USER e DB_PASSWORD | Credenciais fornecidas pelo ambiente para PostgreSQL |
| DB_INIT | Por padrão executa V1 ao iniciar. Use false no PostgreSQL já preparado |
| TEST_DATABASE | URL JDBC de um PostgreSQL descartável para testes com DB_USER e DB_PASSWORD |

Para um banco permanente, aplique V1.sql com uma conta de migração. Use DB_INIT=false e uma conta de execução com acesso ao esquema, leitura nas cinco tabelas e inserção apenas em usuarios, pedidos e itens_pedido. Configure backups e valide a restauração antes de aceitar dados reais. Definir JDBC_URL desativa a restrição de domínio. Nunca use o banco de produção nos testes.

## Contrato HTTP e segurança

- GET /health responde OK. GET /api/products aceita q e category. GET /api/products/1 consulta um produto.
- GET /api/session fornece o carrinho, a identificação da conta e o token CSRF. O servidor usa SecureRandom, cookie HttpOnly, SameSite Strict, Secure em HTTPS e validade absoluta de 30 minutos. Login, cadastro e saída substituem a sessão. Sair limpa o carrinho.
- POST /api/register, /api/login, /api/logout, /api/cart e /api/checkout exigem formulário URL-encoded, até 4096 bytes, e X-CSRF-Token. A origem é conferida quando presente. O carrinho aceita apenas id e quantity, de 1 a 10, ou zero para remover. A confirmação exige corpo vazio e recalcula o pedido pelo catálogo.
- GET /api/orders usa exclusivamente a conta da sessão. As respostas usam no-store, CSP restritiva, proteção contra enquadramento e nosniff. A interface insere dados como texto.
- BCrypt com custo 12 e sal individual. Senhas exigem ao menos 10 caracteres e até 72 bytes UTF-8. Cinco falhas na janela de cinco minutos bloqueiam a conta por cinco minutos. Há limites adicionais de cadastro e tráfego de autenticação. Em HTTP local usa-se o endereço do socket. Em HTTPS há um limite agregado de 120 operações por cinco minutos, sem confiar em cabeçalhos de IP do cliente.

## Verificação e publicação

Execute `mvn -B verify` para a suíte H2. Com TEST_DATABASE, o fluxo de compra também roda em PostgreSQL e relê os pedidos após reiniciar o servidor HTTP. O Actions usa PostgreSQL 16 descartável, compila com avisos tratados como erros, executa JUnit, constrói a imagem e verifica saúde, página inicial, CSS, JavaScript e catálogo.

O serviço Docker devjava-store no Render acompanha main e verifica /health. A imagem multi-stage executa com UID 10001. Para reverter, selecione o último deploy funcional no painel do serviço e reverta a alteração no Git por novo commit. Uma reversão de imagem não restaura dados. A versão inicial está em a335ea5.

### Limitações e evolução

O [PostgreSQL gratuito do Render](https://render.com/docs/free) expira em 30 dias. A demonstração usa H2 temporário. Sessões, carrinhos e limites ficam em uma única instância, mesmo com PostgreSQL. O histórico ainda não tem paginação. Próximos passos incluem persistência gerenciada com backups, paginação, recuperação de conta e testes contínuos de navegação.
