# DevJava Store

Protótipo de comércio eletrônico com servidor HTTP nativo do Java, sem frameworks externos.

## Funcionalidades

- Catálogo de produtos com interface web.
- API HTTP para consulta de produtos.
- Carrinho e finalização simulada de pedidos.

## Tecnologias

Java 17+, HTML, CSS e JavaScript. O servidor utiliza o módulo nativo jdk.httpserver.

## Execução

Com o JDK instalado, execute na raiz do repositório:

~~~bash
javac -encoding UTF-8 -d bin src/App.java
java -cp bin App
~~~

Acesse http://localhost:8080.

## Rotas

| Caminho | Finalidade |
| --- | --- |
| / | Interface da loja |
| /api/products | Catálogo de produtos |
| /checkout | Finalização simulada |
| /style.css | Estilos |
| /script.js | Interações da interface |

## Estrutura

- src/App.java: servidor, manipuladores HTTP e interface.
- bin/: arquivos compilados.

O sistema é uma demonstração local, sem processamento real de pagamentos. Persistência, autenticação e testes automatizados são possibilidades de evolução.
