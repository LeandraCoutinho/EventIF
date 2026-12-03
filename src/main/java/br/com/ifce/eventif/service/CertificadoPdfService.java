package br.com.ifce.eventif.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.stereotype.Service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import br.com.ifce.eventif.dto.CertificadoView;
import br.com.ifce.eventif.dto.CertificadoView.AtividadeCertificadaView;

/** EX03: Geração de certificado oficial em PDF utilizando OpenPDF. */
@Service
public class CertificadoPdfService {

    private static final Color VERDE_IFCE = new Color(11, 70, 35);
    private static final Color VERDE_MEDIO = new Color(20, 108, 67);
    private static final Color FUNDO_SUAVE = new Color(244, 250, 246);
    private static final Color CINZA_TEXTO = new Color(55, 65, 81);
    private static final Color BORDA_SUAVE = new Color(210, 224, 215);

    private static final DateTimeFormatter DATA_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_EXTENSO = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"));
    private static final DateTimeFormatter HORA_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final CertificadoService certificadoService;

    public CertificadoPdfService(CertificadoService certificadoService) {
        this.certificadoService = certificadoService;
    }

    public byte[] gerarPdf(Long eventoId, String emailParticipante) {
        CertificadoView cert = certificadoService.gerarCertificado(eventoId, emailParticipante);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4.rotate(), 52, 52, 46, 42);
            PdfWriter writer = PdfWriter.getInstance(doc, out);
            doc.open();

            desenharMoldura(writer, doc.getPageSize());

            Font fInst = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, VERDE_MEDIO);
            Font fTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 24, VERDE_IFCE);
            Font fCorpo = FontFactory.getFont(FontFactory.HELVETICA, 12, CINZA_TEXTO);
            Font fNome = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, VERDE_IFCE);
            Font fDestaque = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, VERDE_IFCE);
            Font fHeadTabela = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, Color.WHITE);
            Font fCelula = FontFactory.getFont(FontFactory.HELVETICA, 9.5f, CINZA_TEXTO);
            Font fRodape = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(100, 116, 139));

            Paragraph inst = new Paragraph("INSTITUTO FEDERAL DE EDUCAÇÃO, CIÊNCIA E TECNOLOGIA DO CEARÁ — CAMPUS MARACANAÚ", fInst);
            inst.setAlignment(Element.ALIGN_CENTER);
            inst.setSpacingAfter(6);
            doc.add(inst);

            Paragraph titulo = new Paragraph("CERTIFICADO DE PARTICIPAÇÃO", fTitulo);
            titulo.setAlignment(Element.ALIGN_CENTER);
            titulo.setSpacingAfter(14);
            doc.add(titulo);

            Paragraph textoIntro = new Paragraph("Certificamos que", fCorpo);
            textoIntro.setAlignment(Element.ALIGN_CENTER);
            textoIntro.setSpacingAfter(4);
            doc.add(textoIntro);

            Paragraph nome = new Paragraph(cert.participanteNome().toUpperCase(Locale.forLanguageTag("pt-BR")), fNome);
            nome.setAlignment(Element.ALIGN_CENTER);
            nome.setSpacingAfter(8);
            doc.add(nome);

            String periodo = cert.dataInicio().equals(cert.dataFim())
                    ? "no dia " + cert.dataInicio().format(DATA_FMT)
                    : "no período de " + cert.dataInicio().format(DATA_FMT) + " a " + cert.dataFim().format(DATA_FMT);

            Paragraph corpo = new Paragraph();
            corpo.setAlignment(Element.ALIGN_CENTER);
            corpo.setLeading(18f);
            corpo.setSpacingAfter(16);
            corpo.add(new Phrase("participou do evento acadêmico ", fCorpo));
            corpo.add(new Phrase(cert.eventoTitulo(), fDestaque));
            corpo.add(new Phrase(" (" + cert.categoriaNome() + "), realizado " + periodo + ", em ", fCorpo));
            corpo.add(new Phrase(cert.eventoLocal(), fCorpo));
            corpo.add(new Phrase(", com carga horária total comprovada de ", fCorpo));
            corpo.add(new Phrase(cert.cargaHorariaTotal() + " hora(s)", fDestaque));
            corpo.add(new Phrase(".", fCorpo));
            doc.add(corpo);

            PdfPTable tabela = new PdfPTable(new float[]{4.5f, 1.5f, 2.5f, 1.8f, 1.2f});
            tabela.setWidthPercentage(100);
            tabela.setSpacingAfter(16);

            adicionarHeader(tabela, "Atividade", fHeadTabela, Element.ALIGN_LEFT);
            adicionarHeader(tabela, "Tipo", fHeadTabela, Element.ALIGN_LEFT);
            adicionarHeader(tabela, "Ministrante", fHeadTabela, Element.ALIGN_LEFT);
            adicionarHeader(tabela, "Data / Hora", fHeadTabela, Element.ALIGN_LEFT);
            adicionarHeader(tabela, "Carga (h)", fHeadTabela, Element.ALIGN_RIGHT);

            boolean alternar = false;
            for (AtividadeCertificadaView atv : cert.atividades()) {
                Color bg = alternar ? FUNDO_SUAVE : Color.WHITE;
                adicionarCelula(tabela, atv.titulo(), fCelula, bg, Element.ALIGN_LEFT);
                adicionarCelula(tabela, atv.tipo().getDescricao(), fCelula, bg, Element.ALIGN_LEFT);
                adicionarCelula(tabela, atv.ministrante(), fCelula, bg, Element.ALIGN_LEFT);
                adicionarCelula(tabela, atv.inicio().format(HORA_FMT), fCelula, bg, Element.ALIGN_LEFT);
                adicionarCelula(tabela, atv.cargaHoraria() + "h", fCelula, bg, Element.ALIGN_RIGHT);
                alternar = !alternar;
            }
            doc.add(tabela);

            Paragraph localData = new Paragraph(
                    "Maracanaú/CE, " + cert.dataEmissao().format(DATA_EXTENSO) + ".",
                    fCorpo);
            localData.setAlignment(Element.ALIGN_CENTER);
            localData.setSpacingAfter(18);
            doc.add(localData);

            PdfPTable assinatura = new PdfPTable(2);
            assinatura.setWidthPercentage(92);

            PdfPCell cOrg = new PdfPCell();
            cOrg.setBorder(Rectangle.NO_BORDER);
            cOrg.setHorizontalAlignment(Element.ALIGN_CENTER);
            Paragraph pOrg = new Paragraph(cert.organizadorNome() + "\nCoordenação do Evento — IFCE Campus Maracanaú", fRodape);
            pOrg.setAlignment(Element.ALIGN_CENTER);
            cOrg.addElement(pOrg);
            assinatura.addCell(cOrg);

            PdfPCell cCod = new PdfPCell();
            cCod.setBorder(Rectangle.NO_BORDER);
            cCod.setHorizontalAlignment(Element.ALIGN_CENTER);
            Paragraph pCod = new Paragraph("Código de verificação: " + cert.codigoVerificacao()
                    + "\nSistema EventIF — Tópicos em Java para a Web", fRodape);
            pCod.setAlignment(Element.ALIGN_CENTER);
            cCod.addElement(pCod);
            assinatura.addCell(cCod);

            doc.add(assinatura);
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Não foi possível gerar o certificado em PDF.", e);
        }
    }

    private static void desenharMoldura(PdfWriter writer, Rectangle pageSize) {
        PdfContentByte canvas = writer.getDirectContentUnder();
        canvas.saveState();
        canvas.setColorStroke(VERDE_IFCE);
        canvas.setLineWidth(2.2f);
        canvas.rectangle(20, 20, pageSize.getWidth() - 40, pageSize.getHeight() - 40);
        canvas.stroke();

        canvas.setColorStroke(BORDA_SUAVE);
        canvas.setLineWidth(0.9f);
        canvas.rectangle(26, 26, pageSize.getWidth() - 52, pageSize.getHeight() - 52);
        canvas.stroke();
        canvas.restoreState();
    }

    private static void adicionarHeader(PdfPTable tabela, String texto, Font fonte, int alinhamento) {
        PdfPCell cell = new PdfPCell(new Phrase(texto, fonte));
        cell.setBackgroundColor(VERDE_MEDIO);
        cell.setHorizontalAlignment(alinhamento);
        cell.setPadding(6);
        cell.setBorderColor(VERDE_MEDIO);
        tabela.addCell(cell);
    }

    private static void adicionarCelula(PdfPTable tabela, String texto, Font fonte, Color bg, int alinhamento) {
        PdfPCell cell = new PdfPCell(new Phrase(texto, fonte));
        cell.setBackgroundColor(bg);
        cell.setHorizontalAlignment(alinhamento);
        cell.setPadding(6);
        cell.setBorderColor(BORDA_SUAVE);
        tabela.addCell(cell);
    }
}
