-- Schema do Gerenciador de Eventos (SQLite).
-- Executado por InicializadorBanco a cada abertura: todos os comandos são idempotentes.
-- As chaves estrangeiras são ligadas em toda conexão aberta (Conexao.abrir).

PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS usuario (
   id          INTEGER PRIMARY KEY AUTOINCREMENT,
   nome        TEXT    NOT NULL CHECK (length(trim(nome)) > 0),
   login       TEXT    NOT NULL UNIQUE COLLATE NOCASE,
   senha_hash  TEXT    NOT NULL,
   perfil      TEXT    NOT NULL CHECK (perfil IN ('ADMINISTRADOR','AUTOR','VISUALIZADOR')),
   ativo       INTEGER NOT NULL DEFAULT 1 CHECK (ativo IN (0,1)),
   criado_em   TEXT    NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS evento (
   id          INTEGER PRIMARY KEY AUTOINCREMENT,
   nome        TEXT    NOT NULL CHECK (length(trim(nome)) > 0),
   data        TEXT    NOT NULL,              -- ISO yyyy-MM-dd
   local       TEXT    NOT NULL CHECK (length(trim(local)) > 0),
   descricao   TEXT,
   autor_id    INTEGER NOT NULL REFERENCES usuario(id),
   criado_em   TEXT    NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS midia (
   id             INTEGER PRIMARY KEY AUTOINCREMENT,
   evento_id      INTEGER NOT NULL REFERENCES evento(id) ON DELETE CASCADE,
   tipo           TEXT    NOT NULL CHECK (tipo IN ('IMAGEM','VIDEO')),
   nome_original  TEXT    NOT NULL,
   tipo_mime      TEXT    NOT NULL,
   tamanho        INTEGER NOT NULL CHECK (tamanho > 0),
   sha256         TEXT    NOT NULL,
   miniatura      BLOB,                       -- só imagens
   criado_em      TEXT    NOT NULL DEFAULT (datetime('now'))
);

-- Conteúdo binário separado: listar mídias não carrega vídeos inteiros na memória.
CREATE TABLE IF NOT EXISTS midia_conteudo (
   midia_id  INTEGER PRIMARY KEY REFERENCES midia(id) ON DELETE CASCADE,
   conteudo  BLOB    NOT NULL
);

-- Chave primária composta: o banco impede compartilhar o mesmo evento duas vezes.
CREATE TABLE IF NOT EXISTS compartilhamento (
   evento_id        INTEGER NOT NULL REFERENCES evento(id) ON DELETE CASCADE,
   visualizador_id  INTEGER NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
   criado_em        TEXT    NOT NULL DEFAULT (datetime('now')),
   PRIMARY KEY (evento_id, visualizador_id)
);

CREATE INDEX IF NOT EXISTS idx_evento_autor ON evento(autor_id);
CREATE INDEX IF NOT EXISTS idx_midia_evento ON midia(evento_id);
CREATE INDEX IF NOT EXISTS idx_comp_visualizador ON compartilhamento(visualizador_id);
