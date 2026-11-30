package br.edu.faeterj.eventos.view.componentes;

import java.awt.Color;

import javax.swing.Icon;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignD;
import org.kordamp.ikonli.materialdesign2.MaterialDesignE;
import org.kordamp.ikonli.materialdesign2.MaterialDesignF;
import org.kordamp.ikonli.materialdesign2.MaterialDesignI;
import org.kordamp.ikonli.materialdesign2.MaterialDesignK;
import org.kordamp.ikonli.materialdesign2.MaterialDesignL;
import org.kordamp.ikonli.materialdesign2.MaterialDesignM;
import org.kordamp.ikonli.materialdesign2.MaterialDesignP;
import org.kordamp.ikonli.materialdesign2.MaterialDesignR;
import org.kordamp.ikonli.materialdesign2.MaterialDesignS;
import org.kordamp.ikonli.materialdesign2.MaterialDesignT;
import org.kordamp.ikonli.materialdesign2.MaterialDesignV;
import org.kordamp.ikonli.swing.FontIcon;

/**
 * Ícones dos botões: fonte Material Design Icons via Ikonli (licença Apache 2.0,
 * ver docs/licencas.md). Por serem vetoriais, ficam nítidos em qualquer escala de tela.
 */
public final class Icones
{
   public static final int TAMANHO_PADRAO = 16;

   public static final Ikon NOVO = MaterialDesignP.PLUS;
   public static final Ikon EDITAR = MaterialDesignP.PENCIL_OUTLINE;
   public static final Ikon EXCLUIR = MaterialDesignD.DELETE_OUTLINE;
   public static final Ikon SALVAR = MaterialDesignC.CONTENT_SAVE_OUTLINE;
   public static final Ikon CANCELAR = MaterialDesignC.CLOSE;
   public static final Ikon BUSCAR = MaterialDesignM.MAGNIFY;
   public static final Ikon LIMPAR = MaterialDesignF.FILTER_REMOVE_OUTLINE;
   public static final Ikon MIDIAS = MaterialDesignI.IMAGE_MULTIPLE_OUTLINE;
   public static final Ikon COMPARTILHAR = MaterialDesignS.SHARE_VARIANT_OUTLINE;
   public static final Ikon DETALHES = MaterialDesignE.EYE_OUTLINE;
   public static final Ikon REPRODUZIR = MaterialDesignP.PLAY_CIRCLE_OUTLINE;
   public static final Ikon EXPORTAR = MaterialDesignD.DATABASE_EXPORT_OUTLINE;
   public static final Ikon IMPORTAR = MaterialDesignD.DATABASE_IMPORT_OUTLINE;
   public static final Ikon SAIR = MaterialDesignL.LOGOUT;
   public static final Ikon ENTRAR = MaterialDesignL.LOGIN;
   public static final Ikon CONTA = MaterialDesignA.ACCOUNT_COG_OUTLINE;
   public static final Ikon SOBRE = MaterialDesignI.INFORMATION_OUTLINE;
   public static final Ikon SENHA = MaterialDesignK.KEY_VARIANT;
   public static final Ikon REDEFINIR_SENHA = MaterialDesignL.LOCK_RESET;
   public static final Ikon NOVO_USUARIO = MaterialDesignA.ACCOUNT_PLUS_OUTLINE;
   public static final Ikon ATIVAR = MaterialDesignA.ACCOUNT_CHECK_OUTLINE;
   public static final Ikon DESATIVAR = MaterialDesignA.ACCOUNT_CANCEL_OUTLINE;
   public static final Ikon EXCLUIR_USUARIO = MaterialDesignA.ACCOUNT_REMOVE_OUTLINE;
   public static final Ikon USUARIOS = MaterialDesignA.ACCOUNT_MULTIPLE_OUTLINE;
   public static final Ikon EVENTOS = MaterialDesignC.CALENDAR_MULTIPLE;
   public static final Ikon EVENTOS_RECEBIDOS = MaterialDesignC.CALENDAR_STAR;
   public static final Ikon DATA = MaterialDesignC.CALENDAR_OUTLINE;
   public static final Ikon LOCAL = MaterialDesignM.MAP_MARKER_OUTLINE;
   public static final Ikon DESCRICAO = MaterialDesignT.TEXT_BOX_OUTLINE;
   public static final Ikon ADICIONAR_MIDIA = MaterialDesignI.IMAGE_PLUS;
   public static final Ikon IMAGEM = MaterialDesignI.IMAGE_OUTLINE;
   public static final Ikon VIDEO = MaterialDesignV.VIDEO_OUTLINE;
   public static final Ikon REVOGAR = MaterialDesignL.LINK_VARIANT_OFF;
   public static final Ikon ATUALIZAR = MaterialDesignR.REFRESH;
   public static final Ikon USUARIO = MaterialDesignA.ACCOUNT_CIRCLE_OUTLINE;
   public static final Ikon ADMINISTRADOR = MaterialDesignS.SHIELD_ACCOUNT_OUTLINE;
   public static final Ikon AMPLIAR = MaterialDesignA.ARROW_EXPAND_ALL;

   private Icones()
   {
   }

   public static Icon criar(Ikon ikon)
   {
      return criar(ikon, TAMANHO_PADRAO, Tema.COR_TEXTO);
   }

   public static Icon criar(Ikon ikon, int tamanho, Color cor)
   {
      return FontIcon.of(ikon, tamanho, cor);
   }
}
