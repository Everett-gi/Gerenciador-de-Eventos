package br.edu.faeterj.eventos.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStream;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.FiltroUsuario;
import br.edu.faeterj.eventos.entity.Midia;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.TipoMidia;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.support.BancoTeste;

class DadosDemoIT
{
   @TempDir
   Path pasta;

   private ContextoAplicacao contexto;

   @BeforeEach
   void preparar()
   {
      contexto = BancoTeste.criarContexto(pasta);
   }

   @Test
   void cincoContasComSenhaEmHash()
   {
      List<Usuario> usuarios = contexto.getUsuarioRepository().listar(new FiltroUsuario());

      assertThat(usuarios).extracting(Usuario::getLogin)
         .containsExactlyInAnyOrder("admin", "autor1", "autor2", "visu1", "visu2");
      assertThat(usuarios).allSatisfy(usuario ->
      {
         String hash = contexto.getUsuarioRepository().buscarSenhaHash(usuario.getId()).orElseThrow();
         assertThat(hash).startsWith("pbkdf2$");
         assertThat(hash).doesNotContain(DadosDemo.SENHA_DEMO);
         assertThat(usuario.isAtivo()).isTrue();
      });
      assertThat(perfilDe(usuarios, "admin")).isEqualTo(Perfil.ADMINISTRADOR);
      assertThat(perfilDe(usuarios, "autor2")).isEqualTo(Perfil.AUTOR);
      assertThat(perfilDe(usuarios, "visu2")).isEqualTo(Perfil.VISUALIZADOR);
   }

   @Test
   void todasAsContasEntramComASenhaDeDemonstracao()
   {
      for (String login : new String[] { "admin", "autor1", "autor2", "visu1", "visu2" })
      {
         Usuario usuario = contexto.getLoginController().entrar(login, DadosDemo.SENHA_DEMO.toCharArray());
         assertThat(usuario.getLogin()).isEqualTo(login);
         contexto.getLoginController().sair();
      }
   }

   @Test
   void visu1RecebeTresEventosEVisu2NaoRecebeOPrincipal()
   {
      entrar("visu1");
      assertThat(nomes(contexto.getEventoController().listarCompartilhados(null, null, null, null, null)))
         .containsExactlyInAnyOrder(DadosDemo.EVENTO_PRINCIPAL, "Viagem a Paraty", "Aniversário da Júlia");
      contexto.getLoginController().sair();

      entrar("visu2");
      assertThat(nomes(contexto.getEventoController().listarCompartilhados(null, null, null, null, null)))
         .containsExactly("Viagem a Paraty")
         .doesNotContain(DadosDemo.EVENTO_PRINCIPAL);
   }

   @Test
   void eventoPrincipalTemDuasImagensEUmVideoIntegros() throws Exception
   {
      entrar("autor1");
      Evento principal = contexto.getEventoController().listarMeusEventos(DadosDemo.EVENTO_PRINCIPAL, null, null, null).get(0);

      List<Midia> midias = contexto.getMidiaController().listar(principal.getId());

      assertThat(midias).filteredOn(midia -> midia.getTipo() == TipoMidia.IMAGEM).hasSize(2);
      assertThat(midias).filteredOn(midia -> midia.getTipo() == TipoMidia.VIDEO).hasSize(1);
      Midia video = midias.stream().filter(midia -> midia.getTipo() == TipoMidia.VIDEO).findFirst().orElseThrow();
      assertThat(video.getSha256()).isEqualTo(sha256DoRecurso("/demo/formatura-video.mp4"));
      assertThat(sha256(contexto.getMidiaController().obterConteudo(video.getId()))).isEqualTo(video.getSha256());
   }

   @Test
   void segundaInicializacaoNaoDuplica()
   {
      contexto.inicializarBanco(false);

      assertThat(contexto.getUsuarioRepository().contar()).isEqualTo(5);
   }

   @Test
   void resetDemoRecriaOsDados()
   {
      entrar("autor1");
      contexto.getEventoController().criar("Evento extra", "01/01/2027", "Rio", null);
      contexto.getLoginController().sair();

      contexto.inicializarBanco(true);

      entrar("autor1");
      assertThat(nomes(contexto.getEventoController().listarMeusEventos(null, null, null, null))).doesNotContain("Evento extra");
   }

   private void entrar(String login)
   {
      contexto.getLoginController().entrar(login, DadosDemo.SENHA_DEMO.toCharArray());
   }

   private static Perfil perfilDe(List<Usuario> usuarios, String login)
   {
      return usuarios.stream().filter(usuario -> usuario.getLogin().equals(login)).findFirst().orElseThrow().getPerfil();
   }

   private static List<String> nomes(List<Evento> eventos)
   {
      return eventos.stream().map(Evento::getNome).toList();
   }

   private static String sha256DoRecurso(String caminho) throws Exception
   {
      try (InputStream entrada = DadosDemoIT.class.getResourceAsStream(caminho))
      {
         return sha256(entrada.readAllBytes());
      }
   }

   private static String sha256(byte dados[]) throws Exception
   {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(dados));
   }
}
