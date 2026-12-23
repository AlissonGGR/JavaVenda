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

## Hospedagem online

O servidor aceita a variável de ambiente `PORT` (padrão 8080) e escuta em todas as interfaces. O Dockerfile compila o Java original e executa a aplicação como usuário sem privilégios.

Para publicar no Render, conecte o repositório GitHub em [New Blueprint](https://dashboard.render.com/blueprints/new) e aplique o arquivo `render.yaml`, que define um Web Service Docker no plano gratuito. A URL pública é fornecida pelo Render após o deploy.

A rota `/health` responde OK para verificação de disponibilidade. O workflow Java CI compila o código e testa o catálogo, recursos estáticos, checkout e validação de entradas.

O checkout é exclusivamente demonstrativo: use nome e e-mail fictícios. Não há pagamento, envio de e-mail nem persistência de pedidos. O serviço gratuito pode suspender por inatividade.
