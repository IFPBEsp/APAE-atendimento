package br.org.apae.atendimento.services.storage;

import br.org.apae.atendimento.exceptions.invalid.AtendimentoInvalidException;
import org.apache.tika.Tika;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;

@Component
public class FileUploadPolicyValidator {

    private static final long MB = 1024L * 1024L;

    private static final Set<String> TIPOS_ATIVOS_BLOQUEADOS = Set.of(
            "text/html", "application/xhtml+xml", "image/svg+xml"
    );

    public enum ContextoUpload {
        FOTO_PACIENTE(Set.of("image/jpeg", "image/png"), 5 * MB, 2048),
        ANEXO(Set.of("application/pdf", "image/jpeg", "image/png"), 15 * MB, 4096),
        RELATORIO(Set.of("application/pdf", "image/jpeg", "image/png"), 20 * MB, 4096);

        private final Set<String> tiposPermitidos;
        private final long tamanhoMaximoBytes;
        private final int dimensaoMaxima;

        ContextoUpload(Set<String> tiposPermitidos, long tamanhoMaximoBytes, int dimensaoMaxima) {
            this.tiposPermitidos = tiposPermitidos;
            this.tamanhoMaximoBytes = tamanhoMaximoBytes;
            this.dimensaoMaxima = dimensaoMaxima;
        }
    }

    private final Tika tika = new Tika();

    public void validar(MultipartFile file, ContextoUpload contexto) {
        if (file == null || file.isEmpty()) {
            throw new AtendimentoInvalidException("O arquivo enviado está vazio.");
        }

        if (file.getSize() > contexto.tamanhoMaximoBytes) {
            throw new AtendimentoInvalidException(
                    "Arquivo excede o tamanho máximo de " + (contexto.tamanhoMaximoBytes / MB) + " MB.");
        }

        String mimeReal = detectarMimeReal(file);

        if (TIPOS_ATIVOS_BLOQUEADOS.contains(mimeReal)) {
            throw new AtendimentoInvalidException("Conteúdo ativo (HTML/SVG) não é permitido.");
        }

        if (!contexto.tiposPermitidos.contains(mimeReal)) {
            throw new AtendimentoInvalidException("Tipo de arquivo não permitido para este envio.");
        }

        String mimeDeclarado = normalizar(file.getContentType());
        if (mimeDeclarado == null || !mimeDeclarado.equals(mimeReal)) {
            throw new AtendimentoInvalidException("O tipo declarado do arquivo não corresponde ao seu conteúdo.");
        }

        if (mimeReal.startsWith("image/")) {
            validarDimensoes(file, contexto.dimensaoMaxima);
        }
    }

    private String detectarMimeReal(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return normalizar(tika.detect(in));
        } catch (IOException e) {
            throw new AtendimentoInvalidException("Não foi possível ler o arquivo enviado.");
        }
    }

    private void validarDimensoes(MultipartFile file, int maximo) {
        try (InputStream in = file.getInputStream();
             ImageInputStream iis = ImageIO.createImageInputStream(in)) {

            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                throw new AtendimentoInvalidException("Imagem inválida ou corrompida.");
            }

            ImageReader reader = readers.next();
            try {
                reader.setInput(iis, true, true);
                int largura = reader.getWidth(0);
                int altura = reader.getHeight(0);
                if (largura > maximo || altura > maximo) {
                    throw new AtendimentoInvalidException(
                            "Imagem excede as dimensões máximas de " + maximo + "x" + maximo + " px.");
                }
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw new AtendimentoInvalidException("Imagem inválida ou corrompida.");
        }
    }

    private String normalizar(String mime) {
        if (mime == null) return null;
        return mime.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
    }
}
