# Resultado dos testes (execução de 01/12/2026: scripts/verificar-tudo.ps1 num clone limpo)

**Total: 336 testes, 0 falhas, 0 erros.**

| Suíte | Classe | Testes | Falhas | Erros | Tempo (s) |
|---|---|---|---|---|---|
| Unitário | `config.ConfiguracaoTest` | 5 | 0 | 0 | 0.6 |
| Unitário | `config.LogTest` | 1 | 0 | 0 | 0.3 |
| Unitário | `config.VersaoTest` | 1 | 0 | 0 | 0.0 |
| Unitário | `entity.MidiaTest` | 10 | 0 | 0 | 0.1 |
| Unitário | `repository.jdbc.UtilSqlTest` | 5 | 0 | 0 | 0.1 |
| Unitário | `security.ControleTentativasTest` | 4 | 0 | 0 | 0.0 |
| Unitário | `security.GeradorHashSenhaTest` | 7 | 0 | 0 | 0.2 |
| Unitário | `security.SessaoTest` | 5 | 0 | 0 | 2.5 |
| Unitário | `service.AutenticacaoServiceTest` | 9 | 0 | 0 | 0.2 |
| Unitário | `service.AutorizacaoServiceTest` | 51 | 0 | 0 | 0.6 |
| Unitário | `service.CompartilhamentoServiceTest` | 8 | 0 | 0 | 0.4 |
| Unitário | `service.EventoServiceTest` | 22 | 0 | 0 | 0.2 |
| Unitário | `service.GeradorMiniaturaTest` | 3 | 0 | 0 | 0.3 |
| Unitário | `service.MidiaServiceTest` | 15 | 0 | 0 | 1.0 |
| Unitário | `service.UsuarioServiceTest` | 23 | 0 | 0 | 0.2 |
| Unitário | `service.exportacao.ExportadorBinarioTest` | 10 | 0 | 0 | 0.1 |
| Unitário | `service.exportacao.ExportadorJsonTest` | 19 | 0 | 0 | 0.1 |
| Unitário | `view.componentes.ComponentesTest` | 10 | 0 | 0 | 1.5 |
| Integração | `caixapreta.CaixaPretaIT` | 42 | 0 | 0 | 14.8 |
| Integração | `config.ConexaoIT` | 9 | 0 | 0 | 0.5 |
| Integração | `config.DadosDemoIT` | 6 | 0 | 0 | 1.5 |
| Integração | `config.InicializadorBancoIT` | 5 | 0 | 0 | 0.2 |
| Integração | `controller.ControllersIT` | 7 | 0 | 0 | 1.9 |
| Integração | `repository.jdbc.JdbcCompartilhamentoRepositoryIT` | 5 | 0 | 0 | 0.4 |
| Integração | `repository.jdbc.JdbcEventoRepositoryIT` | 7 | 0 | 0 | 0.5 |
| Integração | `repository.jdbc.JdbcMidiaRepositoryIT` | 3 | 0 | 0 | 0.3 |
| Integração | `repository.jdbc.JdbcUsuarioRepositoryIT` | 13 | 0 | 0 | 0.7 |
| Integração | `seguranca.AcessoIndevidoIT` | 6 | 0 | 0 | 1.3 |
| Integração | `seguranca.InjecaoSqlIT` | 9 | 0 | 0 | 2.4 |
| Integração | `seguranca.MidiaSegurancaIT` | 3 | 0 | 0 | 0.7 |
| Integração | `seguranca.SenhaSegurancaIT` | 4 | 0 | 0 | 0.8 |
| Integração | `service.ExportacaoServiceIT` | 6 | 0 | 0 | 0.6 |
| E2E | `e2e.DetalhesEventoE2E` | 1 | 0 | 0 | 8.3 |
| E2E | `e2e.FluxoCompartilhamentoE2E` | 1 | 0 | 0 | 14.4 |
| E2E | `e2e.GestaoUsuariosE2E` | 1 | 0 | 0 | 6.6 |

Gerado a partir dos arquivos `TEST-*.xml` copiados para `surefire/`, `failsafe/` e `failsafe-e2e/` por `scripts/verificar-tudo`.
