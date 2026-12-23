CREATE TABLE IF NOT EXISTS usuarios (
 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 nome VARCHAR(60) NOT NULL,
 email VARCHAR(254) UNIQUE NOT NULL,
 senha VARCHAR(60) NOT NULL
);
CREATE TABLE IF NOT EXISTS categorias (id INTEGER PRIMARY KEY, nome VARCHAR(40) UNIQUE NOT NULL);
CREATE TABLE IF NOT EXISTS produtos (
 id INTEGER PRIMARY KEY, categoria INTEGER NOT NULL REFERENCES categorias,
 nome VARCHAR(100) NOT NULL, descricao TEXT NOT NULL, detalhes TEXT NOT NULL,
 selo VARCHAR(40) NOT NULL, preco DECIMAL(10,2) NOT NULL CHECK(preco>0),
 ativo BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE IF NOT EXISTS pedidos (
 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 usuario BIGINT NOT NULL REFERENCES usuarios,
 criado TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
 total DECIMAL(14,2) NOT NULL CHECK(total>0),
 status VARCHAR(30) NOT NULL
);
CREATE INDEX IF NOT EXISTS historico ON pedidos(usuario,id);
CREATE TABLE IF NOT EXISTS itens_pedido (
 pedido BIGINT REFERENCES pedidos, produto INTEGER REFERENCES produtos,
 nome VARCHAR(100) NOT NULL, quantidade INTEGER NOT NULL CHECK(quantidade BETWEEN 1 AND 10),
 preco DECIMAL(10,2) NOT NULL CHECK(preco>0), PRIMARY KEY(pedido,produto)
);
INSERT INTO categorias VALUES (1,'Cursos'),(2,'E-books'),(3,'Mentorias') ON CONFLICT DO NOTHING;
INSERT INTO produtos(id,categoria,nome,descricao,detalhes,selo,preco) VALUES
(1,1,'Curso Java do Zero','Do primeiro programa à orientação a objetos.','Pratique lógica, coleções e classes em exercícios progressivos. Ao final, organize um pequeno sistema em Java.','Mais vendido',129.90),
(2,1,'Java Spring Boot API','Crie uma API REST com banco de dados.','Modele recursos, valide requisições e conecte uma aplicação Spring Boot ao PostgreSQL. Inclui um projeto para o portfólio.','Projeto prático',179.90),
(3,2,'E-book Entrevistas Java','Revise conceitos com perguntas comentadas.','Prepare-se para processos seletivos com exemplos sobre tipos, interfaces, exceções e coleções. Formato digital em PDF.','Carreira',39.90),
(4,3,'Mentoria Java Jr.','Planeje seus estudos e revise seu currículo.','Encontro individual para avaliar seu portfólio, identificar lacunas e traçar um plano para a primeira vaga em Java.','Individual',249.90)
ON CONFLICT DO NOTHING;
