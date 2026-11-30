package br.edu.faeterj.eventos.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStream;
import java.util.Properties;

import org.junit.jupiter.api.Test;

class VersaoTest
{
   @Test
   void versaoFiltradaPeloMaven() throws Exception
   {
      Properties propriedades = new Properties();
      try (InputStream entrada = getClass().getResourceAsStream("/versao.properties"))
      {
         assertThat(entrada).as("recurso /versao.properties").isNotNull();
         propriedades.load(entrada);
      }

      assertThat(propriedades.getProperty("versao")).isEqualTo("1.0.0");
   }
}
