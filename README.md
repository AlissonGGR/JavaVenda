# DevJava Store

Projeto de site de vendas simples em Java para portfolio.

## O que este projeto mostra

- Backend em Java puro com `HttpServer` (sem framework)
- Rotas HTTP (`/`, `/api/products`, `/checkout`)
- Frontend com HTML, CSS e JavaScript
- Simulacao de carrinho e finalizacao de pedido
- Organizacao para publicar no GitHub e usar em entrevistas

## Como rodar

1. Compile:

```bash
javac -d bin src/App.java
```

2. Execute:

```bash
java -cp bin App
```

3. Abra no navegador:

`http://localhost:8080`

## Estrutura

- `src/App.java`: servidor HTTP, rotas e conteudo da pagina
- `bin/`: arquivos compilados

## Ideias para melhorar (proximos commits)

- Persistir pedidos em banco (H2 ou PostgreSQL)
- Migrar para Spring Boot
- Criar autenticacao de usuario
- Adicionar testes unitarios
- Fazer deploy em Render/Railway

## Licenca

Uso livre para estudo e portfolio.
