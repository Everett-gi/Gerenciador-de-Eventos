# Requisitos do PDF e os testes que os provam

Cada exigência do enunciado (`trabalho_prj_gerenciador_eventos.pdf`, versão 1.0 de 11/11/2026), com o teste
automático que a verifica. Todos rodam em `mvn verify` (os `*E2E` em `mvn verify -Pe2e`). Atualizado em 01/12/2026,
última execução completa: 373 testes, 0 falhas (`docs/relatorios/testes/resultado-testes.md`).

## 2. Perfis e permissões

| PDF | Exigência | Testes |
|---|---|---|
| 2.1 | Admin cadastra, consulta, altera, exclui e desativa usuários | `GestaoUsuariosE2E` (pela interface), `ControllersIT#administradorGerenciaUsuariosPeloController`, `UsuarioServiceTest`, `RoteiroProfessorIT` |
| 2.1 | Lista e filtra usuários por nome, login e perfil | `JdbcUsuarioRepositoryIT#listarComFiltrosOrdenadoPorNome`, `RoteiroProfessorIT`, `InjecaoSqlIT` |
| 2.1 | Define perfis, redefine senhas, gerencia a situação das contas | `UsuarioServiceTest#redefinirSenhaDeOutro`, `#naoRemoveOUltimoAdministradorAtivo`, `GestaoUsuariosE2E`, `TrocaDePerfilIT` |
| 2.1 | Login único, senha protegida, perfil | `UsuarioServiceTest#loginDuplicadoRejeitado`, `JdbcUsuarioRepositoryIT#loginUnicoSemDiferenciarMaiusculas`, `SenhaSegurancaIT` |
| 2.1 | Admin não acessa o conteúdo dos eventos | `EventoServiceTest#administradorNaoVeEvento`, `AcessoIndevidoIT#administradorNaoAcessaConteudoDeEventos`, `MatrizAcessoIT` (intruso admin) |
| 2.2 | Autor faz o CRUD dos próprios eventos | `EventoServiceTest`, `ControllersIT`, `FluxoCompartilhamentoE2E`, `RoteiroProfessorIT` |
| 2.2 | Lista, ordena e filtra os eventos que criou | `JdbcEventoRepositoryIT#filtrosPorNomeDatasELocal`, `#listarDoAutorOrdenadoPorDataENome`, `FluxoCompartilhamentoE2E` (ordenação clicando no cabeçalho) |
| 2.2 | Inclui, consulta e remove imagens e vídeos | `MidiaServiceTest#soODonoAdicionaERemove`, `JdbcMidiaRepositoryIT`, `FluxoCompartilhamentoE2E` (imagem e vídeo pela tela), `RoteiroProfessorIT` |
| 2.2 | Compartilha com um ou mais visualizadores; consulta quem tem acesso e revoga | `CompartilhamentoServiceTest`, `ControllersIT#fluxoCompletoDeCompartilhamentoERevogacao`, `FluxoCompartilhamentoE2E` |
| 2.2 | Não altera nem exclui eventos de outro autor | `EventoServiceTest#autorNaoAlteraNemExcluiEventoDeOutroAutor`, `CaixaPretaIT`, `MatrizAcessoIT` (intruso autor2) |
| 2.3 | Visualizador lista e filtra só os eventos compartilhados com ele | `JdbcEventoRepositoryIT#listarCompartilhadosComFiltroPorAutor`, `DadosDemoIT#visu1RecebeTresEventosEVisu2NaoRecebeOPrincipal` |
| 2.3 | Abre o detalhamento, vê as imagens e reproduz os vídeos | `DetalhesEventoE2E`, `FluxoCompartilhamentoE2E`, `RoteiroProfessorIT` (conteúdo e reprodução conferidos por SHA-256) |
| 2.3 | Não cria, altera, exclui nem compartilha | `AutorizacaoServiceTest#matrizDePermissoes`, `CaixaPretaIT` |
| 2.4 | Matriz de permissões verificada na lógica, não só escondendo botões | `AutorizacaoServiceTest#matrizDePermissoes` (3 perfis × 8 operações), `AcessoIndevidoIT`, `MatrizAcessoIT` (56 chamadas diretas) |

## 3. Requisitos funcionais

| PDF | Exigência | Testes |
|---|---|---|
| 3.1 | Acesso por login e senha | `AutenticacaoServiceTest`, `CaixaPretaIT` (CB-01 a CB-04, CB-41, CB-42) |
| 3.1 | Depois do login, só as operações do perfil | `GestaoUsuariosE2E` (só a aba Usuários), `FluxoCompartilhamentoE2E` (só "Meus eventos" para o autor e "Eventos compartilhados" para o visualizador) |
| 3.1 | Qualquer usuário troca a própria senha, mas não o perfil | `UsuarioServiceTest#qualquerPerfilAlteraAPropriaSenha`, `#naoAlteraOProprioPerfil`, `#alterarPropriaSenhaExigeASenhaAtual` |
| 3.1 | Senha com hash e salt, nunca em texto puro | `GeradorHashSenhaTest`, `SenhaSegurancaIT#arquivoDoBancoNaoContemASenhaEmTexto` |
| 3.1 | Operações destrutivas pedem confirmação | `GestaoUsuariosE2E` (desativar, redefinir, excluir respondem "Sim"), `FluxoCompartilhamentoE2E` (revogar), `AppTest` (`--reset-demo`) |
| 3.1 | Login não pode ser cadastrado duas vezes | `UsuarioServiceTest#loginDuplicadoRejeitado`, `RoteiroProfessorIT` ("VISU3" recusado depois de "visu3") |
| 3.2 | Campos obrigatórios, texto não vazio, data válida, autor do usuário logado | `EventoServiceTest#camposObrigatoriosAposTrim`, `#datasInvalidasRejeitadas`, `#vinteENoveDeFevereiroEmAnoBissextoAceito`, `#criarUsaOAutorDaSessaoEAparaOsCampos` |
| 3.2 | O CRUD persiste; filtros por nome, data, local e autor | `JdbcEventoRepositoryIT`, `RoteiroProfessorIT` (reabrindo a aplicação), `InjecaoSqlIT` (filtros com `%`, `_`, `'`) |
| 3.3 | Várias imagens e vídeos no mesmo evento; miniaturas e imagem ampliada | `DadosDemoIT#eventoPrincipalTemDuasImagensEUmVideoIntegros`, `GeradorMiniaturaTest`, `MidiaServiceTest#pngRealAceitoComMiniaturaHashEMime` |
| 3.3 | Remover mídia por ação explícita | `MidiaServiceTest#soODonoAdicionaERemove`, `JdbcMidiaRepositoryIT` |
| 3.3 | Mídias acessíveis depois de fechar e reabrir | `RoteiroProfessorIT` (contexto novo sobre a mesma pasta; SHA-256 igual) |
| 3.3 | Formatos e limites documentados e respeitados | `MidiaServiceTest#imagemNoLimiteExatoAceitaEUmByteAMaisRejeitada`, `#videoNoLimiteExatoAceitoEUmByteAMaisRejeitado`, `MidiaSegurancaIT`, `FuzzMidiaTest` |
| 3.4 | Um autor por evento, vários visualizadores; um visualizador recebe de vários autores | `DadosDemoIT#visu1RecebeTresEventosEVisu2NaoRecebeOPrincipal` (visu1 recebe de autor1 e autor2) |
| 3.4 | Compartilhamento duplicado impedido | `CompartilhamentoServiceTest`, `JdbcCompartilhamentoRepositoryIT#compartilhamentoDuplicadoViolaChave` |
| 3.4 | Revogar tira o acesso na próxima consulta | `AcessoIndevidoIT#revogacaoValeNaConsultaSeguinteSemReiniciar`, `MatrizAcessoIT` (visu1 revogado), `RoteiroProfessorIT` |
| 3.4 | Não autorizados não obtêm dados nem mídias, mesmo chamando as funções diretamente | `MatrizAcessoIT`, `AcessoIndevidoIT` |
| 3.5 | Mesma instalação e mesma base, alternando o login | `RoteiroProfessorIT`, `ControllersIT#contaDesativadaPorOutraInstanciaPerdeOAcessoNaHora` |

## 4 e 5. Telas e requisitos técnicos

| PDF | Exigência | Evidência |
|---|---|---|
| 4 | Telas mínimas (11) | Os 3 testes E2E abrem login, usuários, cadastro de usuário, meus eventos, cadastro de evento, mídias, compartilhamento, eventos compartilhados, detalhes, minha conta e Sobre; capturas em `docs/imagens/telas/` |
| 5.1 | Mensagens de erro compreensíveis | `ComponentesTest#erroInesperadoNaoVazaDetalheTecnico`, `#erroDeNegocioMostraAPropriaMensagem` |
| 5.2 | Camadas separadas | `docs/arquitetura.md`; `MatrizAcessoIT` prova a autorização no service (chamada sem tela) |
| 5.3 | Conteúdo binário gravado no SQLite | `JdbcMidiaRepositoryIT#blobIntegroDeCincoMegabytes`, `RoteiroProfessorIT` |
| 5.4 | Exportação e importação em texto e binário, restaurando registros e tratando erros de leitura | `ExportadorJsonTest`, `ExportadorBinarioTest`, `ExportacaoServiceIT#erroEmQualquerEventoDesfazAImportacaoInteira`, `LimitesImportacaoTest`, `FuzzImportacaoTest`, `FuzzImportacaoIT`, `RoteiroProfessorIT#arquivosDeExemploDoPacoteSaoImportados` |
| 5.5 | Hash com salt, consultas parametrizadas, permissão na lógica, entradas e mídias validadas, nenhum segredo no repositório | `SenhaSegurancaIT`, `InjecaoSqlIT`, `MatrizAcessoIT`, `MidiaSegurancaIT`, `FuzzMidiaTest`, `scripts/seguranca/varrer-segredos.py` |

## 7, 9 e 11.2. Testes, núcleo mínimo e roteiro

| PDF | Exigência | Evidência |
|---|---|---|
| 7.1 | Unitários com JUnit | 234 em `*Test.java` (Surefire) |
| 7.2 | Integração com SQLite isolado da produção | 136 em `*IT.java`, cada um num banco temporário (`@TempDir`) |
| 7.3 | E2E pela interface | `FluxoCompartilhamentoE2E`, `GestaoUsuariosE2E`, `DetalhesEventoE2E` |
| 7.4 | Caixa-preta a partir dos requisitos | `CaixaPretaIT` (42 cenários, `docs/testes/caixa-preta.md`) |
| 7.5 | Cobertura interpretada | `docs/testes/cobertura.md` |
| 7.6 | Auditoria de segurança | `docs/seguranca/auditoria.md` |
| 9 | Núcleo mínimo (desktop Java, compila e executa, login, eventos, persistência, contas dos 3 perfis) | `RoteiroProfessorIT`, `DadosDemoIT#todasAsContasEntramComASenhaDeDemonstracao`, `docs/testes/roteiro-professor.md` |
| 11.2 | Roteiro de verificação do professor (10 passos) | `RoteiroProfessorIT` (pilha real, com reabertura) e os E2E (pela interface); execução num clone limpo em `docs/testes/roteiro-professor.md` |
