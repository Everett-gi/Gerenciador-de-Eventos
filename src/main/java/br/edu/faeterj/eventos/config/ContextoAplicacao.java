package br.edu.faeterj.eventos.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.logging.Logger;

import br.edu.faeterj.eventos.controller.CompartilhamentoController;
import br.edu.faeterj.eventos.controller.EventoController;
import br.edu.faeterj.eventos.controller.ExportacaoController;
import br.edu.faeterj.eventos.controller.LoginController;
import br.edu.faeterj.eventos.controller.MidiaController;
import br.edu.faeterj.eventos.controller.UsuarioController;
import br.edu.faeterj.eventos.repository.CompartilhamentoRepository;
import br.edu.faeterj.eventos.repository.EventoRepository;
import br.edu.faeterj.eventos.repository.MidiaRepository;
import br.edu.faeterj.eventos.repository.UsuarioRepository;
import br.edu.faeterj.eventos.repository.jdbc.JdbcCompartilhamentoRepository;
import br.edu.faeterj.eventos.repository.jdbc.JdbcEventoRepository;
import br.edu.faeterj.eventos.repository.jdbc.JdbcMidiaRepository;
import br.edu.faeterj.eventos.repository.jdbc.JdbcUsuarioRepository;
import br.edu.faeterj.eventos.security.ControleTentativas;
import br.edu.faeterj.eventos.security.GeradorHashSenha;
import br.edu.faeterj.eventos.security.Sessao;
import br.edu.faeterj.eventos.service.AutenticacaoService;
import br.edu.faeterj.eventos.service.AutorizacaoService;
import br.edu.faeterj.eventos.service.CompartilhamentoService;
import br.edu.faeterj.eventos.service.EventoService;
import br.edu.faeterj.eventos.service.ExportacaoService;
import br.edu.faeterj.eventos.service.GeradorMiniatura;
import br.edu.faeterj.eventos.service.MidiaService;
import br.edu.faeterj.eventos.service.UsuarioService;

/**
 * Ponto único onde os objetos são criados e ligados (como o main do JogoVelha):
 * repositórios JDBC, services, controllers e a sessão. As telas recebem este
 * contexto e só usam os controllers.
 */
public class ContextoAplicacao
{
   private static final Logger LOG = Logger.getLogger(ContextoAplicacao.class.getName());

   private Configuracao configuracao;
   private Conexao conexao;
   private Sessao sessao;
   private ArquivosTemporarios temporarios;
   private GeradorHashSenha geradorHashSenha;

   private UsuarioRepository usuarioRepository;
   private EventoRepository eventoRepository;
   private MidiaRepository midiaRepository;
   private CompartilhamentoRepository compartilhamentoRepository;

   private AutorizacaoService autorizacaoService;
   private AutenticacaoService autenticacaoService;
   private UsuarioService usuarioService;
   private EventoService eventoService;
   private MidiaService midiaService;
   private CompartilhamentoService compartilhamentoService;
   private ExportacaoService exportacaoService;

   private LoginController loginController;
   private UsuarioController usuarioController;
   private EventoController eventoController;
   private MidiaController midiaController;
   private CompartilhamentoController compartilhamentoController;
   private ExportacaoController exportacaoController;

   public ContextoAplicacao(Configuracao configuracao)
   {
      this.configuracao = configuracao;
      this.conexao = new Conexao(configuracao.getArquivoBanco());
      this.temporarios = new ArquivosTemporarios(configuracao.getDiretorioTemporario());
      this.geradorHashSenha = new GeradorHashSenha(configuracao.getIteracoesPbkdf2());

      this.usuarioRepository = new JdbcUsuarioRepository(conexao);
      this.sessao = new Sessao(usuarioRepository);
      this.eventoRepository = new JdbcEventoRepository(conexao);
      this.midiaRepository = new JdbcMidiaRepository(conexao);
      this.compartilhamentoRepository = new JdbcCompartilhamentoRepository(conexao);

      this.autorizacaoService = new AutorizacaoService(compartilhamentoRepository);
      this.autenticacaoService = new AutenticacaoService(usuarioRepository, geradorHashSenha,
         new ControleTentativas(Clock.systemUTC()));
      this.usuarioService = new UsuarioService(usuarioRepository, eventoRepository, compartilhamentoRepository,
         geradorHashSenha, autorizacaoService, conexao);
      this.eventoService = new EventoService(eventoRepository, autorizacaoService);
      this.midiaService = new MidiaService(midiaRepository, eventoRepository, autorizacaoService, new GeradorMiniatura(), temporarios);
      this.compartilhamentoService = new CompartilhamentoService(compartilhamentoRepository, eventoRepository,
         usuarioRepository, autorizacaoService, conexao);
      this.exportacaoService = new ExportacaoService(eventoRepository, midiaRepository, compartilhamentoRepository,
         usuarioRepository, eventoService, midiaService, autorizacaoService, conexao);

      this.loginController = new LoginController(autenticacaoService, sessao);
      this.usuarioController = new UsuarioController(usuarioService, sessao);
      this.eventoController = new EventoController(eventoService, sessao);
      this.midiaController = new MidiaController(midiaService, sessao);
      this.compartilhamentoController = new CompartilhamentoController(compartilhamentoService, sessao);
      this.exportacaoController = new ExportacaoController(exportacaoService, sessao);
   }

   /**
    * Cria as pastas e as tabelas; se o banco estiver vazio, carrega os dados de
    * demonstração. Com recriarDemo (opção --reset-demo), apaga o banco antes.
    */
   public void inicializarBanco(boolean recriarDemo)
   {
      configuracao.criarDiretorios();
      if (recriarDemo)
         apagarBanco();

      InicializadorBanco inicializador = new InicializadorBanco(conexao);
      inicializador.inicializar();
      if (inicializador.bancoVazio())
      {
         LOG.info("Banco vazio: carregando os dados de demonstração.");
         new DadosDemo(this).carregar();
      }
   }

   private void apagarBanco()
   {
      sessao.encerrar();
      Path banco = configuracao.getArquivoBanco();
      String sufixos[] = { "", "-journal", "-wal", "-shm" };
      try
      {
         for (String sufixo : sufixos)
            Files.deleteIfExists(banco.resolveSibling(banco.getFileName() + sufixo));
      }
      catch (IOException e)
      {
         throw new UncheckedIOException("Não foi possível apagar o banco atual para recriar os dados de demonstração.", e);
      }
   }

   public Configuracao getConfiguracao()
   {
      return configuracao;
   }

   public Conexao getConexao()
   {
      return conexao;
   }

   public Sessao getSessao()
   {
      return sessao;
   }

   public ArquivosTemporarios getTemporarios()
   {
      return temporarios;
   }

   public GeradorHashSenha getGeradorHashSenha()
   {
      return geradorHashSenha;
   }

   public UsuarioRepository getUsuarioRepository()
   {
      return usuarioRepository;
   }

   public EventoRepository getEventoRepository()
   {
      return eventoRepository;
   }

   public MidiaRepository getMidiaRepository()
   {
      return midiaRepository;
   }

   public CompartilhamentoRepository getCompartilhamentoRepository()
   {
      return compartilhamentoRepository;
   }

   public AutorizacaoService getAutorizacaoService()
   {
      return autorizacaoService;
   }

   public UsuarioService getUsuarioService()
   {
      return usuarioService;
   }

   public EventoService getEventoService()
   {
      return eventoService;
   }

   public MidiaService getMidiaService()
   {
      return midiaService;
   }

   public CompartilhamentoService getCompartilhamentoService()
   {
      return compartilhamentoService;
   }

   public ExportacaoService getExportacaoService()
   {
      return exportacaoService;
   }

   public LoginController getLoginController()
   {
      return loginController;
   }

   public UsuarioController getUsuarioController()
   {
      return usuarioController;
   }

   public EventoController getEventoController()
   {
      return eventoController;
   }

   public MidiaController getMidiaController()
   {
      return midiaController;
   }

   public CompartilhamentoController getCompartilhamentoController()
   {
      return compartilhamentoController;
   }

   public ExportacaoController getExportacaoController()
   {
      return exportacaoController;
   }
}
