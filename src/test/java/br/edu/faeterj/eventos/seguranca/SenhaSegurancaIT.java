package br.edu.faeterj.eventos.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.config.DadosDemo;
import br.edu.faeterj.eventos.support.BancoTeste;

/**
 * SEG-01 (armazenamento de senhas): o que fica gravado no banco de verdade.
 */
class SenhaSegurancaIT
{
   @TempDir
   Path pasta;

   private ContextoAplicacao app;

   @BeforeEach
   void preparar()
   {
      app = BancoTeste.criarContexto(pasta);
   }

   @Test
   void todasAsSenhasSaoHashPbkdf2ComSaltProprio() throws Exception
   {
      List<String> hashes = new ArrayList<>();
      try (Connection c = app.getConexao().abrir(); Statement st = c.createStatement();
           ResultSet rs = st.executeQuery("SELECT login, senha_hash FROM usuario"))
      {
         while (rs.next())
            hashes.add(rs.getString("senha_hash"));
      }

      assertThat(hashes).hasSize(5);
      Set<String> salts = new HashSet<>();
      for (String hash : hashes)
      {
         assertThat(hash).startsWith("pbkdf2$" + BancoTeste.ITERACOES_TESTE + "$");
         assertThat(hash).doesNotContain(DadosDemo.SENHA_DEMO);
         salts.add(hash.split("\\$")[2]);
      }
      assertThat(salts).as("salt diferente para cada senha, mesmo com a mesma senha de demonstração").hasSize(5);
   }

   @Test
   void arquivoDoBancoNaoContemASenhaEmTexto() throws Exception
   {
      byte banco[] = Files.readAllBytes(app.getConfiguracao().getArquivoBanco());

      assertThat(new String(banco, java.nio.charset.StandardCharsets.ISO_8859_1)).doesNotContain(DadosDemo.SENHA_DEMO);
   }

   @Test
   void senhaNuncaVaiParaOLog()
   {
      List<String> mensagens = new ArrayList<>();
      Handler captura = new Handler()
      {
         @Override
         public void publish(LogRecord registro)
         {
            mensagens.add(String.valueOf(registro.getMessage()));
         }

         @Override
         public void flush()
         {
         }

         @Override
         public void close()
         {
         }
      };
      Logger raiz = Logger.getLogger("");
      raiz.addHandler(captura);
      try
      {
         app.getLoginController().entrar("autor1", DadosDemo.SENHA_DEMO.toCharArray());
         app.getLoginController().sair();
         assertThatThrownBy(() -> app.getLoginController().entrar("autor1", "SenhaErrada#99".toCharArray()));
      }
      finally
      {
         raiz.removeHandler(captura);
      }

      assertThat(mensagens).isNotEmpty();
      assertThat(String.join("\n", mensagens)).doesNotContain(DadosDemo.SENHA_DEMO).doesNotContain("SenhaErrada#99");
   }

   @Test
   void trocarASenhaGeraHashNovo() throws Exception
   {
      String antes = app.getUsuarioRepository().buscarSenhaHash(idDe("visu1")).orElseThrow();
      app.getLoginController().entrar("visu1", DadosDemo.SENHA_DEMO.toCharArray());
      app.getUsuarioController().alterarPropriaSenha(DadosDemo.SENHA_DEMO.toCharArray(), "NovaSenha#2026".toCharArray());

      String depois = app.getUsuarioRepository().buscarSenhaHash(idDe("visu1")).orElseThrow();
      assertThat(depois).isNotEqualTo(antes).startsWith("pbkdf2$");
   }

   private int idDe(String login)
   {
      return app.getUsuarioRepository().buscarPorLogin(login).orElseThrow().getId();
   }
}
