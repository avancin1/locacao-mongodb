# Uso de inteligência artificial

Este arquivo registra como o grupo utilizou inteligência artificial (IA) no desenvolvimento da C3.

## Onde a IA foi utilizada

### 1. Instalação e uso do MongoDB

Utilizamos a IA para entender como baixar, instalar e iniciar o MongoDB. Ela nos ajudou com os passos de instalação, que estão descritos no `README.md` (instalação pelo pacote oficial ou por Docker), e com a configuração da conexão no arquivo `.env`.

### 2. Migração dos dados do PostgreSQL para o MongoDB

Utilizamos a IA para entender como migrar os dados do banco relacional da C2 (PostgreSQL) para o MongoDB. Isso resultou no script `scripts/MigrarPostgresParaMongo.java`, que lê as tabelas `clientes`, `veiculos` e `locacoes` e insere um documento no MongoDB para cada registro.

## Revisão do trabalho

Na revisão final, foi utilizado o seguinte prompt:

> Corrija esse trabalho conforme o edital pede.

Essa revisão foi limitada à documentação (`TESTES.md`, `USO_IA.md` e `README.md`) e à conferência do código, sem mudar o funcionamento do sistema.
