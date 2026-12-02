# Testes do sistema de locação de veículos

Os testes abaixo servem para conferir se o sistema atende às funcionalidades solicitadas no edital da C3.

## Ambiente previsto

Java 17, Maven, Eclipse e MongoDB. Utilizar um banco de testes separado dos dados reais.

## Roteiro de testes

| Teste | O que fazer | Resultado esperado | Resultado |
|---|---|---|---|
| Inicialização | Abrir o sistema e conferir as três coleções | Exibir o nome do sistema, integrantes e quantidade de documentos | aprovado |
| Cadastro | Inserir um cliente, um veículo e uma locação vinculada a eles | Documentos gravados e opção de continuar ou voltar ao menu | aprovado |
| Validação | Tentar cadastrar um cliente com CPF repetido, um veículo com placa repetida e uma locação com cliente ou veículo inexistente | Impedir cadastro inválido | aprovado |
| Atualização | Selecionar um documento de cada coleção pelo ID e alterar seus dados | Exibir o documento atualizado e perguntar se deseja continuar | Aprovado |
| Cancelamento | Selecionar um documento para remoção e responder não à confirmação | Manter o documento | Aprovado |
| Integridade | Tentar remover cliente ou veículo com locação vinculada e recusar a remoção em cascata | Preservar os documentos vinculados | Aprovado |
| Remoção | Confirmar a exclusão de uma locação de teste e depois de seus registros sem vínculos | Remover os documentos e oferecer opção de continuar | Aprovado |
| Sumarização | Consultar locações por modelo de veículo | Exibir os totais, duração média e soma dos valores, usando $group | Aprovado |
| Junção | Consultar locações detalhadas | Exibir os dados relacionados de clientes e veículos, usando $lookup | Aprovado |
| Menus | Entrar e sair dos submenus e encerrar o programa | Retornar ao menu principal quando solicitado e encerrar na opção sair | Aprovado |
| Persistência | Fechar e abrir novamente o sistema | Manter os dados gravados no MongoDB | Aprovado |

## Registro dos resultados

Preencher a coluna **Resultado** de cada teste com *aprovado* ou *reprovado* depois de executá-lo no ambiente do grupo (☐ = ainda não executado). Anotar abaixo eventuais erros encontrados e como foram corrigidos. O edital também orienta que os integrantes e pessoas de fora do grupo testem o sistema.

### Erros encontrados

(nenhum registrado até agora)
